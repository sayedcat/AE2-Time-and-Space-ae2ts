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
      stock.add(planks,642);
      grid.getStorageService().invalidateCache();
      long before=stock.get(sticks);
      start(h,player,amount,sticks,1284);
      MemoryCrafting.tick(null);
      h.assertTrue(stock.get(sticks)-before==1280 && stock.get(planks)==2 && stock.get(logs)==1,
          "20 batches of 64 sticks consume exactly 640 planks");
      h.assertTrue(menu.getCraftingMatrix().isEmpty(),"Full tick clears matrix");
      MemoryCrafting.tick(null);
      h.assertTrue(stock.get(sticks)-before==1284 && stock.get(planks)==0,"One last recipe makes four sticks");
      stock.add(logs,87);
      grid.getStorageService().invalidateCache();
      before=stock.get(sticks);
      start(h,player,amount,sticks,704);
      MemoryCrafting.tick(null);
      h.assertTrue(stock.get(sticks)-before==640 && stock.get(planks)==0 && stock.get(logs)==8,
          "Ten intermediate batches and ten finished batches share the tick");
      MemoryCrafting.tick(null);
      h.assertTrue(stock.get(sticks)-before==704 && stock.get(planks)==0 && stock.get(logs)==0,
          "Completed chain conserves materials");
      var tables=AEItemKey.of(Items.CRAFTING_TABLE);
      RecipeMemory.toggle(player,ResourceLocation.parse("minecraft:crafting_table"));
      stock.add(planks,284);
      grid.getStorageService().invalidateCache();
      start(h,player,amount,tables,70);
      MemoryCrafting.tick(null);
      h.assertTrue(stock.get(tables)==70 && stock.get(planks)==4,"64 + 6 single-output crafts, four spare planks");
      h.assertTrue(menu.getCraftingMatrix().isEmpty() && menu.getCarried().isEmpty(),"No stranded inputs or outputs");
      stock.add(planks,5116);
      grid.getStorageService().invalidateCache();
      start(h,player,amount,tables,1281);
      MemoryCrafting.tick(null);
      h.assertTrue(stock.get(tables)==1350 && stock.get(planks)==0,"1280 single-output crafts in one tick");
      MemoryCrafting.tick(null);
      h.assertTrue(stock.get(tables)==1350 && stock.get(planks)==0,"Short order cannot invent missing ingredients");
      // Inventory-only crafting can fill a full batch too. Slots marked locked by AE are excluded.
      for(int i=0;i<4;i++)player.getInventory().setItem(i,planks.toStack(64));
      start(h,player,amount,tables,64);
      MemoryCrafting.tick(null);
      h.assertTrue(stock.get(tables)==1414 && player.getInventory().countItem(Items.OAK_PLANKS)==0,
          "Use real backpack ingredients without stranding partial stacks");
      stock.add(planks,4);
      start(h,player,amount,tables,1);
      menu.setCarried(new ItemStack(Items.DIAMOND));
      MemoryCrafting.tick(null);
      h.assertTrue(stock.get(tables)==1414 && stock.get(planks)==4 && menu.getCarried().is(Items.DIAMOND),
          "An occupied cursor stops the job before any extraction");
      menu.setCarried(ItemStack.EMPTY);
      start(h,player,amount,tables,1);
      player.containerMenu=player.inventoryMenu;
      MemoryCrafting.tick(null);
      h.assertTrue(stock.get(tables)==1414 && stock.get(planks)==4,"Closing the terminal cancels the job");
      player.containerMenu=menu;
      if(net.neoforged.fml.ModList.get().isLoaded("sophisticatedstorage")){
       try {checkBarrel(h,player,amount,menu,stock);}catch(ReflectiveOperationException e){throw new RuntimeException(e);}
      }
      h.succeed();
     });
    });
   });
  });
 }
 private static void start(GameTestHelper h,net.minecraft.server.level.ServerPlayer player,
                           appeng.menu.me.crafting.CraftAmountMenu amount,AEItemKey key,int count) {
  try{
   var method=amount.getClass().getDeclaredMethod("setWhatToCraft",AEKey.class,int.class);
   method.setAccessible(true);
   method.invoke(amount,key,count);
  }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
  player.containerMenu=amount;
  h.assertTrue(MemoryCrafting.start(player,amount,count),"Start memory order for "+key);
 }

 // Optional integration. Run against the installed recipe and component implementation.
 private static ItemStack barrel(String id,String wood) throws ReflectiveOperationException {
  var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("sophisticatedstorage:"+id));
  var stack=new ItemStack(item);
  if(wood!=null){
   var type=net.minecraft.world.level.block.state.properties.WoodType.class;
   Class.forName("net.p3pp3rf1y.sophisticatedstorage.item.WoodStorageBlockItem")
      .getMethod("setWoodType",ItemStack.class,type).invoke(null,stack,type.getField(wood).get(null));
  }
  return stack;
 }

 private static void checkBarrel(GameTestHelper h,net.minecraft.server.level.ServerPlayer player,
      appeng.menu.me.crafting.CraftAmountMenu amount,appeng.menu.me.items.CraftingTermMenu menu,
      KeyCounter stock) throws ReflectiveOperationException {
  var id=ResourceLocation.parse("sophisticatedstorage:iron_barrel");
  var oak=barrel("barrel","OAK");
  var spruce=barrel("barrel","SPRUCE");
  var result=barrel("iron_barrel","OAK");
  var other=barrel("iron_barrel","SPRUCE");
  var plain=AEItemKey.of(barrel("iron_barrel",null));
  var key=AEItemKey.of(result);
  var iron=AEItemKey.of(Items.IRON_INGOT);
  var samples=NonNullList.withSize(9,iron.toStack());
  samples.set(4,oak);
  var legacy=new net.minecraft.nbt.ListTag();
  legacy.add(net.minecraft.nbt.StringTag.valueOf(id.toString()));
  legacy.add(net.minecraft.nbt.StringTag.valueOf("minecraft:stick"));
  player.getPersistentData().put(RecipeMemory.TAG,legacy);
  h.assertTrue(RecipeMemory.recipes(player).containsKey(plain),"Legacy recipe readable");
  RecipeMemory.toggle(player,id,other,samples);
  h.assertTrue(!RecipeMemory.recipes(player).containsKey(AEItemKey.of(other)),"Reject forged result");
  RecipeMemory.toggle(player,id,result,samples);
  var routes=RecipeMemory.recipes(player);
  h.assertTrue(routes.containsKey(key)&&!routes.containsKey(plain)&&routes.containsKey(AEItemKey.of(Items.STICK)),
     "Oak selection replaces generic memory and migrates unrelated ids");
  h.assertTrue(ItemStack.matches(routes.get(key).patternInputs()[4],oak),"Exact oak input persisted");
  var route=routes.get(key);
  var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(
      appeng.api.crafting.PatternDetailsHelper.encodeCraftingPattern(route.holder(),route.patternInputs(),
          route.output().copy(),false,false),player.level());
  h.assertTrue(pattern!=null && key.equals(pattern.getPrimaryOutput().what()) &&
      java.util.Arrays.stream(pattern.getInputs()).flatMap(i->java.util.Arrays.stream(i.getPossibleInputs()))
          .anyMatch(i->AEItemKey.of(oak).equals(i.what())),"Assistance pattern keeps the selected barrel variant");
  samples.set(4,spruce);
  RecipeMemory.toggle(player,id,other,samples);
  h.assertTrue(RecipeMemory.recipes(player).size()==3,"Two variants with the same recipe id");
  RecipeMemory.toggle(player,id,other,samples);
  h.assertTrue(RecipeMemory.recipes(player).containsKey(key)&&RecipeMemory.recipes(player).size()==2,
      "Removing spruce keeps oak");
  stock.add(AEItemKey.of(spruce),128);
  stock.add(AEItemKey.of(oak),3);
  stock.add(iron,32);
  menu.getGridNode().getGrid().getStorageService().invalidateCache();
  start(h,player,amount,key,3);
  MemoryCrafting.tick(null);
  h.assertTrue(stock.get(key)==3 && stock.get(plain)==0 && stock.get(iron)==8 && stock.get(AEItemKey.of(oak))==0,
      "Three oak barrels and 24 iron give three oak iron barrels");
  start(h,player,amount,key,1);
  MemoryCrafting.tick(null);
  h.assertTrue(stock.get(key)==3 && stock.get(iron)==8 && stock.get(AEItemKey.of(spruce))==128
      && stock.get(AEItemKey.of(other))==0 && menu.getCraftingMatrix().isEmpty(),"No spruce substitution or loss");
  System.out.println("MEMORY VARIANTS PASS oak and spruce iron barrels");
 }
}
