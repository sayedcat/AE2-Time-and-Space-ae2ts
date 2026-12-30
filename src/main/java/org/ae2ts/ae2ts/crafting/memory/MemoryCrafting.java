package org.ae2ts.ae2ts.crafting.memory;
import org.ae2ts.ae2ts.crafting.amount.PlannerDebug;

import java.util.*;
import appeng.helpers.ICraftingGridMenu;
import appeng.menu.AEBaseMenu;
import appeng.menu.me.crafting.CraftAmountMenu;
import appeng.menu.slot.CraftingTermSlot;
import appeng.api.stacks.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.core.NonNullList;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid="ae2ts")
public final class MemoryCrafting {
 private static final int CRAFTS_PER_PLAYER_PER_TICK = 64;
 public static boolean supported(Object value){return value instanceof appeng.menu.me.items.CraftingTermMenu menu&&menu.getCraftingMatrix().size()==9&&menu.slots.stream().anyMatch(s->s instanceof CraftingTermSlot&&s.isActive());}
 private record Job(AEBaseMenu menu,AEItemKey output,long remaining,Map<AEItemKey,RecipeHolder<CraftingRecipe>> recipes){}
 private static final Map<ServerPlayer,Job> JOBS=new WeakHashMap<>();
 private static final Map<ServerPlayer,java.util.ArrayDeque<Map.Entry<AEItemKey,Long>>> ASSIST=new WeakHashMap<>();
 private static final Map<ServerPlayer,Runnable> COMPLETION=new WeakHashMap<>();
 public static void assist(ServerPlayer player,AEBaseMenu menu,Map<AEItemKey,Long> needs,Runnable done){
  var queue=new java.util.ArrayDeque<Map.Entry<AEItemKey,Long>>();var grid=(ICraftingGridMenu)menu;
  needs.forEach((key,n)->{long have=grid.getGridNode().getGrid().getStorageService().getInventory().extract(key,Long.MAX_VALUE,appeng.api.config.Actionable.SIMULATE,menu.getActionSource());if(n>0)queue.add(Map.entry(key,Math.addExact(have,n)));});
  if(queue.isEmpty()){done.run();return;}ASSIST.put(player,queue);COMPLETION.put(player,done);nextAssist(player,menu);
 }
 private static void nextAssist(ServerPlayer p,AEBaseMenu menu){var queue=ASSIST.get(p);if(queue==null||queue.isEmpty()){ASSIST.remove(p);var done=COMPLETION.remove(p);if(done!=null)done.run();return;}var next=queue.removeFirst();clear(p,menu);var grid=(ICraftingGridMenu)menu;long have=grid.getGridNode().getGrid().getStorageService().getInventory().extract(next.getKey(),Long.MAX_VALUE,appeng.api.config.Actionable.SIMULATE,menu.getActionSource());if(have>=next.getValue()){nextAssist(p,menu);return;}JOBS.put(p,new Job(menu,next.getKey(),next.getValue()-have,RecipeMemory.recipes(p)));}
 private record Pending(AEItemKey key,net.minecraft.resources.ResourceLocation recipe,long ready){}
 private static final Map<ServerPlayer,Pending> PENDING=new WeakHashMap<>();
 private static final Map<ServerPlayer,Long> WAIT=new WeakHashMap<>();
 private static final class Moving extends RuntimeException {}
 @SubscribeEvent public static void login(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof ServerPlayer p)MemoryNetwork.send(p);}
 @SubscribeEvent public static void clonePlayer(net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone e){var original=e.getOriginal().getPersistentData();if(original.contains(RecipeMemory.TAG))e.getEntity().getPersistentData().put(RecipeMemory.TAG,original.get(RecipeMemory.TAG).copy());}
 public static boolean start(ServerPlayer player,CraftAmountMenu amount,long requested){
  if(amount.getWhatToCraft()==null||!(amount.getWhatToCraft().what() instanceof AEItemKey key))return false;
  if(!(amount.getTarget() instanceof appeng.api.networking.security.IActionHost host)||host.getActionableNode()==null)return false;
  var service=host.getActionableNode().getGrid().getCraftingService();
  RecipeMemory.prune(player,service);
  if(!service.getCraftingFor(key).isEmpty())return false;
  var recipes=RecipeMemory.recipes(player);if(!recipes.containsKey(key))return false;
  amount.getHost().returnToMainMenu(player,amount);
  if(!(player.containerMenu instanceof AEBaseMenu menu)||!supported(menu)){player.sendSystemMessage(net.minecraft.network.chat.Component.literal("记忆合成需要带3×3合成网格的终端"));return true;}
  if(requested<=0||!menu.getCarried().isEmpty()){player.sendSystemMessage(net.minecraft.network.chat.Component.literal("请先清空鼠标手持物品"));return true;}
  clear(player,menu);PENDING.remove(player);WAIT.remove(player);JOBS.put(player,new Job(menu,key,requested,recipes));return true;
 }
 @SubscribeEvent public static void tick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){
  for(var player:List.copyOf(JOBS.keySet())){
   var job=JOBS.get(player);if(job==null)continue;
   if(player.hasDisconnected()||player.containerMenu!=job.menu||!job.menu.isValidMenu()||!job.menu.stillValid(player)||!job.menu.getCarried().isEmpty()){PlannerDebug.assistanceStopped(player,null);ASSIST.remove(player);COMPLETION.remove(player);PENDING.remove(player);WAIT.remove(player);clear(player,job.menu);JOBS.remove(player);continue;}
   boolean crafted = false;
   try{
    long remaining=job.remaining;
    // Count native recipe executions, including dependency recipes, against one budget.
    for(int crafts=0;crafts<CRAFTS_PER_PLAYER_PER_TICK&&remaining>0;crafts++){
     if(!PENDING.containsKey(player))try{if(craft(player,job,job.output,new HashSet<>(),0,new int[]{256})<=0)throw new IllegalStateException("缺少材料或记忆路径循环");}catch(Moving prepared){}
     var pending=PENDING.get(player);if(pending==null)throw new IllegalStateException("无法准备记忆配方");
     int made=finish(player,job,pending.key,pending.recipe);if(made<=0)throw new IllegalStateException("原生合成未产出");
     crafted = true;
     PENDING.remove(player);clear(player,job.menu);
     if(pending.key.equals(job.output))remaining=Math.max(0,remaining-made);
    }
    job.menu.broadcastChanges();
    if(remaining==0){JOBS.remove(player);nextAssist(player,job.menu);}
    else JOBS.put(player,new Job(job.menu,job.output,remaining,job.recipes));
   }catch(Moving moving){job.menu.broadcastChanges();}catch(RuntimeException failure){PlannerDebug.assistanceStopped(player,failure);ASSIST.remove(player);COMPLETION.remove(player);PENDING.remove(player);clear(player,job.menu);JOBS.remove(player);org.slf4j.LoggerFactory.getLogger("ae2ts.recipe_memory").warn("Memory crafting stopped: {}",failure.toString());player.sendSystemMessage(net.minecraft.network.chat.Component.literal("记忆合成已停止："+failure.getMessage()));}
   finally{
    MemoryNetwork.flushMotion(player);
    // One vanilla pickup per productive player tick, including the final partial batch.
    if (crafted && !player.hasDisconnected()) {
     var random = java.util.concurrent.ThreadLocalRandom.current();
     player.playNotifySound(SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .2F,
         (random.nextFloat() - random.nextFloat()) * 1.4F + 2.0F);
    }
   }
  }
 }
 private static int craft(ServerPlayer player,Job job,AEItemKey key,Set<AEItemKey> path,int depth,int[] operations){
  if(depth>=32||operations[0]--<=0||!path.add(key))return 0;
  try{
   var holder=job.recipes.get(key);if(holder==null)return 0;
   var grid=(ICraftingGridMenu)job.menu;var matrix=grid.getCraftingMatrix();
   if(grid.getGridNode()!=null&&!grid.getGridNode().getGrid().getCraftingService().getCraftingFor(key).isEmpty()){RecipeMemory.prune(player,grid.getGridNode().getGrid().getCraftingService());throw new IllegalStateException("此中间件已有真实样板，请重新规划订单");}
   var ingredients=appeng.util.CraftingRecipeUtil.ensure3by3CraftingMatrix(holder.value());
   int budget=64;
   while(budget-->0){
    if(grid.getGridNode()==null||!grid.getGridNode().isActive()||!grid.getLinkStatus().connected())throw new IllegalStateException("终端连接不可用");
    var before=java.util.stream.IntStream.range(0,9).mapToObj(i->matrix.getStackInSlot(i).copy()).toList();
    var backpack=player.getInventory().items.stream().map(ItemStack::copy).toList();
    new appeng.core.network.serverbound.FillCraftingGridFromRecipePacket(holder.id(),NonNullList.withSize(9,ItemStack.EMPTY),false).handleOnServer(player);
    // Some terminal integrations cache recipe-transfer candidates until the next
    // menu broadcast. Resolve missing slots against live, powered storage too.
    var live=grid.getGridNode().getGrid().getStorageService().getInventory();
    var filter=appeng.items.storage.ViewCellItem.createItemFilter(grid.getViewCells());
    for(int s=0;s<9;s++)if(matrix.getStackInSlot(s).isEmpty()&&!ingredients.get(s).isEmpty()){
     for(var entry:live.getAvailableStacks())if(entry.getKey() instanceof AEItemKey candidate&&(filter==null||filter.matchesFilter(candidate,appeng.api.config.IncludeExclude.WHITELIST))&&ingredients.get(s).test(candidate.toStack())){
      if(appeng.api.storage.StorageHelper.poweredExtraction(grid.getEnergySource(),live,candidate,1,grid.getActionSource())==1){matrix.setItemDirect(s,candidate.toStack());break;}
     }
    }
    job.menu.slotsChanged(matrix.toContainer());
    boolean ready=true;
    for(int slot=0;slot<9;slot++)if(!ingredients.get(slot).isEmpty()&&!ingredients.get(slot).test(matrix.getStackInSlot(slot))){
     ready=false;AEItemKey child=null;
     for(var candidate:job.recipes.keySet())if(ingredients.get(slot).test(candidate.toStack())){child=candidate;break;}
     if(child==null)throw new IllegalStateException("缺少原料："+java.util.Arrays.toString(ingredients.get(slot).getItems())+" / "+holder.id());if(craft(player,job,child,path,depth+1,operations)<=0)return 0;
     break;
    }
    if(!ready)continue;
    var actual=player.level().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,CraftingInput.of(3,3,java.util.stream.IntStream.range(0,9).mapToObj(s->matrix.getStackInSlot(s).copy()).toList()),player.level()).orElse(null);
    if(actual==null||!actual.id().equals(holder.id()))throw new IllegalStateException("合成网格未匹配记忆配方："+holder.id());
    for(int s=0;s<9;s++)if(!matrix.getStackInSlot(s).isEmpty()&&!ItemStack.matches(before.get(s),matrix.getStackInSlot(s))){
     int source=-1;for(int i=0;i<backpack.size();i++)if(ItemStack.isSameItemSameComponents(backpack.get(i),matrix.getStackInSlot(s))&&player.getInventory().getItem(i).getCount()<backpack.get(i).getCount()){source=i;break;}
     MemoryNetwork.motion(player,job.menu,matrix.getStackInSlot(s),source,s);
    }
    PENDING.put(player,new Pending(key,holder.id(),player.serverLevel().getGameTime()+8));throw new Moving();
   }
   return 0;
  }finally{path.remove(key);}
 }
 private static int finish(ServerPlayer player,Job job,AEItemKey key,net.minecraft.resources.ResourceLocation recipe){
    var grid=(ICraftingGridMenu)job.menu;var matrix=grid.getCraftingMatrix();
    if(grid.getGridNode()==null||!grid.getGridNode().isActive()||!grid.getLinkStatus().connected())throw new IllegalStateException("终端连接不可用");
    var actual=player.level().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,CraftingInput.of(3,3,java.util.stream.IntStream.range(0,9).mapToObj(s->matrix.getStackInSlot(s).copy()).toList()),player.level()).orElse(null);
    if(actual==null||!actual.id().equals(recipe))throw new IllegalStateException("合成网格已改变");
    for(var slot:job.menu.slots)if(slot instanceof CraftingTermSlot output&&output.isActive()&&output.isSlotEnabled()&&ItemStack.isSameItemSameComponents(output.getItem(),key.toStack())){
     output.doClick(appeng.helpers.InventoryAction.CRAFT_ITEM,player);
     var result=job.menu.getCarried();if(result.isEmpty()||!key.matches(result))return 0;int count=result.getCount();
     // Native crafting owns ingredient use, recipe hooks and remaining containers.
     var storage=grid.getGridNode().getGrid().getStorageService().getInventory();
     long inserted=appeng.api.storage.StorageHelper.poweredInsert(grid.getEnergySource(),storage,key,count,grid.getActionSource());
     if(inserted>0)MemoryNetwork.motion(player,job.menu,result.copyWithCount((int)inserted),-2,-1);
     job.menu.setCarried(result.copyWithCount((int)(count-inserted)));
     if(inserted<count){var rest=job.menu.getCarried();if(!player.getInventory().add(rest))player.drop(rest.copy(),false);job.menu.setCarried(ItemStack.EMPTY);}
     return count;
    }
    throw new IllegalStateException("产物发生改变");
 }
 private static void clear(ServerPlayer player,AEBaseMenu menu){
  if(!(menu instanceof ICraftingGridMenu grid))return;var matrix=grid.getCraftingMatrix();
  for(int i=0;i<matrix.size();i++){
   var stack=matrix.getStackInSlot(i).copy();if(stack.isEmpty())continue;
   long inserted=0;var node=grid.getGridNode();
   if(node!=null&&node.isActive()&&grid.getLinkStatus().connected())inserted=appeng.api.storage.StorageHelper.poweredInsert(grid.getEnergySource(),node.getGrid().getStorageService().getInventory(),AEItemKey.of(stack),stack.getCount(),grid.getActionSource());
   matrix.setItemDirect(i,stack.copyWithCount((int)(stack.getCount()-inserted)));
   if(inserted>0)MemoryNetwork.motion(player,menu,stack.copyWithCount((int)inserted),-3-i,-1);
   var rest=matrix.getStackInSlot(i);if(!rest.isEmpty()){if(!player.getInventory().add(rest))player.drop(rest.copy(),false);matrix.setItemDirect(i,ItemStack.EMPTY);}
  }
  menu.slotsChanged(matrix.toContainer());menu.broadcastChanges();
 }
}
