package org.ae2ts.ae2ts;
import appeng.api.config.*;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.api.networking.security.IActionSource;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.memory.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public class RecipeMemoryGameTests {
 static final class Host extends net.minecraft.world.level.block.entity.BlockEntity implements appeng.api.storage.ISubMenuHost,appeng.api.networking.security.IActionHost {
  final appeng.parts.reporting.CraftingTerminalPart terminal;final appeng.menu.AEBaseMenu menu;
  Host(appeng.parts.reporting.CraftingTerminalPart terminal,appeng.menu.AEBaseMenu menu){super(appeng.core.definitions.AEBlockEntities.INTERFACE.get(),terminal.getBlockEntity().getBlockPos(),AEBlocks.INTERFACE.block().defaultBlockState());this.terminal=terminal;this.menu=menu;setLevel(terminal.getBlockEntity().getLevel());}
  public appeng.api.networking.IGridNode getActionableNode(){return terminal.getGridNode();}
  public ItemStack getMainMenuIcon(){return AEParts.CRAFTING_TERMINAL.stack();}
  public void returnToMainMenu(net.minecraft.world.entity.player.Player p,appeng.menu.ISubMenu sub){p.containerMenu=menu;}
 }
 @GameTest(template="empty",timeoutTicks=240)
 public static void nativeTerminalChain(GameTestHelper h){
  var l=h.getLevel();var pos=h.absolutePos(new BlockPos(3,3,3));
  appeng.api.parts.PartHelper.setPart(l,pos,null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
  var terminal=appeng.api.parts.PartHelper.setPart(l,pos,Direction.SOUTH,null,AEParts.CRAFTING_TERMINAL.get());
  l.setBlock(pos.above(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
  var stock=new KeyCounter();stock.add(AEItemKey.of(Items.OAK_LOG),2);
  h.runAfterDelay(8,()->{
   var grid=terminal.getGridNode().getGrid();
   grid.getStorageService().addGlobalStorageProvider((mounts)->mounts.mount(new MEStorage(){
    public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("memory test storage");}
    public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stock.add(k,n);return n;}
    public long extract(AEKey k,long n,Actionable a,IActionSource s){long take=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,take);return take;}
    public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
   }));
   grid.getStorageService().invalidateCache();System.out.println("MEMORY NETWORK LOG="+grid.getStorageService().getInventory().extract(AEItemKey.of(Items.OAK_LOG),2,Actionable.SIMULATE,IActionSource.empty()));var player=GameTestPlayers.create(h);player.setPos(pos.getCenter().add(0,0,2));
   RecipeMemory.toggle(player,ResourceLocation.parse("minecraft:oak_planks"));RecipeMemory.toggle(player,ResourceLocation.parse("minecraft:stick"));
   h.assertTrue(RecipeMemory.recipes(player).size()==2,"Two real server recipes remembered");
   var menu=new appeng.menu.me.items.CraftingTermMenu(7,player.getInventory(),terminal);player.containerMenu=menu;menu.broadcastChanges();System.out.println("MEMORY POWER="+menu.getEnergySource().extractAEPower(10,Actionable.SIMULATE,PowerMultiplier.CONFIG)+" cached="+grid.getStorageService().getCachedInventory().get(AEItemKey.of(Items.OAK_LOG))+" node="+menu.getGridNode()+" connected="+menu.getLinkStatus().connected());
   var host=new Host(terminal,menu);
   var amount=new appeng.menu.me.crafting.CraftAmountMenu(8,player.getInventory(),host);
   try{var method=amount.getClass().getDeclaredMethod("setWhatToCraft",AEKey.class,int.class);method.setAccessible(true);method.invoke(amount,AEItemKey.of(Items.STICK),8);}catch(Exception e){throw new RuntimeException(e);}
   player.containerMenu=amount;
   h.assertTrue(MemoryCrafting.start(player,amount,8),"Remembered order bypasses CPU");
   System.out.println("MEMORY TEST menu valid="+menu.isValidMenu()+" still="+menu.stillValid(player)+" disconnected="+player.hasDisconnected()+" active="+grid.getNodes().iterator().next().isActive()+" supported="+MemoryCrafting.supported(menu));
   h.runAfterDelay(70,()->{
    System.out.println("MEMORY TEST STOCK "+stock+" menu="+player.containerMenu+" matrix="+java.util.stream.IntStream.range(0,9).mapToObj(i->menu.getCraftingMatrix().getStackInSlot(i).toString()).toList()+" carried="+menu.getCarried());
    h.assertTrue(stock.get(AEItemKey.of(Items.STICK))==8,"Native chain crafts eight sticks");
    h.assertTrue(stock.get(AEItemKey.of(Items.OAK_LOG))==1,"Exactly one log consumed");
    h.assertTrue(player.containerMenu==menu,"Returned to crafting terminal");h.assertTrue(menu.getCraftingMatrix().isEmpty(),"Finished chain clears matrix");
    RecipeMemory.toggle(player,ResourceLocation.parse("minecraft:stick"));h.assertTrue(RecipeMemory.recipes(player).size()==1,"Unremember removes route");
    h.assertFalse(MemoryCrafting.supported(new appeng.menu.me.common.MEStorageMenu(appeng.menu.me.common.MEStorageMenu.TYPE,10,player.getInventory(),terminal)),"Storage-only terminal excluded");
    RecipeMemory.toggle(player,ResourceLocation.parse("minecraft:cake"));stock.add(AEItemKey.of(Items.MILK_BUCKET),3);stock.add(AEItemKey.of(Items.SUGAR),2);stock.add(AEItemKey.of(Items.EGG),1);stock.add(AEItemKey.of(Items.WHEAT),3);grid.getStorageService().invalidateCache();
    try{var method=amount.getClass().getDeclaredMethod("setWhatToCraft",AEKey.class,int.class);method.setAccessible(true);method.invoke(amount,AEItemKey.of(Items.CAKE),1);}catch(Exception e){throw new RuntimeException(e);}
    player.containerMenu=amount;MemoryCrafting.start(player,amount,1);
    h.runAfterDelay(20,()->{
     h.assertTrue(stock.get(AEItemKey.of(Items.CAKE))==1,"Native container recipe crafted");
     long buckets=stock.get(AEItemKey.of(Items.BUCKET));for(var stack:menu.getCraftingMatrix())if(stack.is(Items.BUCKET))buckets+=stack.getCount();for(var stack:player.getInventory().items)if(stack.is(Items.BUCKET))buckets+=stack.getCount();h.assertTrue(buckets==3,"All milk buckets returned");h.assertTrue(menu.getCraftingMatrix().isEmpty(),"Container recipe leaves empty matrix");
     player.containerMenu=amount;MemoryCrafting.start(player,amount,1);
     h.runAfterDelay(20,()->{
      h.assertTrue(stock.get(AEItemKey.of(Items.CAKE))==1,"Missing materials produce no extra result");
      RecipeMemory.toggle(player,ResourceLocation.parse("minecraft:stick"));
      var sticks=AEItemKey.of(Items.STICK);
      var planks=AEItemKey.of(Items.OAK_PLANKS);
      var logs=AEItemKey.of(Items.OAK_LOG);
      stock.add(planks,128);
      stock.add(logs,31); // One log remains from the first order.
      grid.getStorageService().invalidateCache();
      try{var method=amount.getClass().getDeclaredMethod("setWhatToCraft",AEKey.class,int.class);method.setAccessible(true);method.invoke(amount,sticks,512);}catch(Exception e){throw new RuntimeException(e);}
      player.containerMenu=amount;
      h.assertTrue(MemoryCrafting.start(player,amount,512),"Start order spanning multiple ticks");
      long before=stock.get(sticks);
      MemoryCrafting.tick(null);
      h.assertTrue(stock.get(sticks)-before==256 && stock.get(planks)==0 && stock.get(logs)==32,
          "First tick executes exactly 64 stick recipes using stocked planks");
      h.assertTrue(menu.getCraftingMatrix().isEmpty(),"Full batch clears matrix");
      MemoryCrafting.tick(null);
      h.assertTrue(stock.get(sticks)-before==256+168 && stock.get(planks)==4 && stock.get(logs)==10,
          "Second tick shares 64 executions between 22 plank and 42 stick recipes");
      MemoryCrafting.tick(null);
      h.assertTrue(stock.get(sticks)-before==512 && stock.get(planks)==0 && stock.get(logs)==0,
          "Final partial batch completes the order with exact material consumption");
      h.assertTrue(menu.getCraftingMatrix().isEmpty(),"Completed chain clears matrix");
      h.succeed();
     });
    });
   });
  });
 }
}
