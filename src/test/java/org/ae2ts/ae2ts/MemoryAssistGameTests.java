package org.ae2ts.ae2ts;
import Item.ModItem;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import appeng.api.stacks.*;
import appeng.api.crafting.*;
import appeng.api.config.*;
import appeng.api.networking.security.IActionSource;
import appeng.core.definitions.*;
import appeng.core.network.clientbound.CraftConfirmPlanPacket;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.memory.*;
import org.ae2ts.ae2ts.crafting.amount.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public class MemoryAssistGameTests {
 @GameTest(template="empty",timeoutTicks=120)
 public static void encodedOrderUsesPrivateMemoryOnly(GameTestHelper h){
  var l=h.getLevel();var pos=h.absolutePos(new BlockPos(3,3,3));
  appeng.api.parts.PartHelper.setPart(l,pos,null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
  var terminal=appeng.api.parts.PartHelper.setPart(l,pos,Direction.SOUTH,null,AEParts.CRAFTING_TERMINAL.get());l.setBlock(pos.above(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
  l.setBlock(pos.above(2),org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration.BLOCK.get().defaultBlockState(),3);
  h.runAfterDelay(30,()->{
   var grid=terminal.getGridNode().getGrid();var stock=new KeyCounter();stock.add(AEItemKey.of(Items.OAK_LOG),1);
   grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("assist");}public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stock.add(k,n);return n;}public long extract(AEKey k,long n,Actionable a,IActionSource s){long got=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,got);return got;}public void getAvailableStacks(KeyCounter out){out.addAll(stock);}}));
   var player=GameTestPlayers.create(h);player.setPos(pos.getCenter().add(0,0,2));
   RecipeMemory.toggle(player,ResourceLocation.parse("minecraft:oak_planks"));RecipeMemory.toggle(player,ResourceLocation.parse("minecraft:stick"));
   var time=org.ae2ts.ae2ts.substance.TimeKey.INSTANCE;
   var cell=new org.ae2ts.ae2ts.storage.TimeStorageCellInventory(ModItem.TIME_STORAGE_CELL_1K.toStack(),null);
   cell.insert(time,32000,Actionable.MODULATE,IActionSource.empty());
   grid.getStorageService().addGlobalStorageProvider(m->m.mount(cell));
   var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.OAK_PLANKS),2),new GenericStack(time,32000)),List.of(new GenericStack(AEItemKey.of(Items.STICK),4))),l);
   grid.getCraftingService().addGlobalCraftingProvider(new appeng.api.networking.crafting.ICraftingProvider(){public List<IPatternDetails> getAvailablePatterns(){return List.of(pattern);}public boolean pushPattern(IPatternDetails p,KeyCounter[] in){return false;}public boolean isBusy(){return false;}});
   RecipeMemory.prune(player,grid.getCraftingService());h.assertTrue(RecipeMemory.recipes(player).size()==1&&!RecipeMemory.recipes(player).containsKey(AEItemKey.of(Items.STICK)),"Encoded output removes all matching memory routes");
   h.assertTrue(grid.getCraftingService().getCraftingFor(AEItemKey.of(Items.OAK_PLANKS)).isEmpty(),"Memory never becomes a network pattern");
   var menu=new appeng.menu.me.items.CraftingTermMenu(7,player.getInventory(),terminal);player.containerMenu=menu;menu.broadcastChanges();MemoryOrderAssist.capture(player);
   try{var query=appeng.menu.me.common.MEStorageMenu.class.getDeclaredMethod("getCraftablesFromGrid");query.setAccessible(true);var visible=(java.util.Set<?>)query.invoke(menu);h.assertTrue(visible.contains(AEItemKey.of(Items.OAK_PLANKS))&&visible.contains(AEItemKey.of(Items.STICK)),"Terminal shows both remembered and encoded crafting entries");}catch(ReflectiveOperationException e){throw new RuntimeException(e);}
   var confirm=new appeng.menu.me.crafting.CraftConfirmMenu(8,player.getInventory(),terminal);player.containerMenu=confirm;
   var missing=new KeyCounter();missing.add(AEItemKey.of(Items.OAK_PLANKS),2);
   var nativePlan=new appeng.crafting.CraftingPlan(new GenericStack(AEItemKey.of(Items.STICK),4),100,true,false,new KeyCounter(),new KeyCounter(),missing,Map.of(pattern,1L));
   // Exercise AE's actual confirmation broadcast. A second packet used to replace the time screen.
   var packets = new ArrayList<CraftConfirmPlanPacket>();
   player.connection.getConnection().channel().pipeline().addLast(new io.netty.channel.ChannelOutboundHandlerAdapter() {
    @Override public void write(io.netty.channel.ChannelHandlerContext ctx, Object msg, io.netty.channel.ChannelPromise promise) throws Exception {
     if (msg instanceof ClientboundCustomPayloadPacket packet && packet.payload() instanceof CraftConfirmPlanPacket plan) packets.add(plan);
     super.write(ctx, msg, promise);
    }
   });
   var target = AEItemKey.of(Items.STICK);
   var intermediate = AEItemKey.of(Items.OAK_PLANKS);
   var simulation = new ExactCraftingPlan(target, ExactCount.of(4), ExactCount.of(100),
       Map.of(), Map.of(intermediate, ExactCount.of(2)), Map.of(), Map.of(pattern, ExactCount.ONE), Map.of(), false);
   h.assertTrue(TimePlanning.available(grid),"Online CPU for time planner assistance");
   confirm.setJob(CompletableFuture.completedFuture(new TimePlan(nativePlan, simulation)));
   confirm.broadcastChanges();
   confirm.broadcastChanges();
   h.assertTrue(packets.size() == 1, "Only one confirmation packet per time plan, got " + packets.size());
   h.assertTrue(TimePlanningMenu.active(confirm) && packets.getFirst().plan() == confirm.getPlan(), "Assistance keeps the time planner active");
   var prepared=MemoryOrderAssist.prepared(confirm);h.assertTrue(prepared!=null&&!prepared.plan().simulation(),"Encoded target plans through remembered intermediate");h.assertTrue(prepared.requirements().get(AEItemKey.of(Items.OAK_PLANKS))==4,"Memory recipe keeps native output batch");
   h.assertTrue(prepared.plan().used().get(time).asLong().orElseThrow()==32000&&cell.amountMilliBuckets().longValueExact()==32000,"Assisted planning sees TimeKey without consuming it");
   var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),l.registryAccess());
   try {
    packets.getFirst().write(buffer);
    var decoded = (ExactPlanSummary) CraftConfirmPlanPacket.decode(buffer).plan();
    h.assertTrue(decoded.timePlanning() && !decoded.isSimulation() && target.equals(decoded.target()) && "4".equals(decoded.expression()),
        "Client packet keeps the time screen, target and amount");
    h.assertTrue(decoded.cycles().recipes().size() == 2, "Graph includes the encoded recipe and memory step");
    h.assertTrue(decoded.getEntries().stream().filter(row -> ((ExactPlanSummary.Entry)row).memoryCrafting)
        .map(row -> row.getWhat()).toList().equals(List.of(intermediate)), "Only the remembered intermediate is marked");
   } finally { buffer.release(); }
   l.removeBlock(pos.above(2),false);
   h.assertTrue(!TimePlanning.available(grid),"Removed CPU cannot enable planning for the next order");
   confirm.setJob(CompletableFuture.completedFuture(nativePlan));
   confirm.broadcastChanges();
   h.assertTrue(packets.size() == 2 && !TimePlanningMenu.active(confirm) && !confirm.getPlan().isSimulation()
       && MemoryOrderAssist.prepared(confirm) != null, "Ordinary confirmations keep their own screen and assistance");
   var complete = new appeng.crafting.CraftingPlan(new GenericStack(target,4),100,false,false,new KeyCounter(),new KeyCounter(),new KeyCounter(),Map.of(pattern,1L));
   confirm.setJob(CompletableFuture.completedFuture(complete));
   h.assertTrue(MemoryOrderAssist.prepared(confirm) == null, "Replanning immediately drops old assistance");
   confirm.broadcastChanges();
   h.assertTrue(packets.size() == 3 && !(confirm.getPlan() instanceof ExactPlanSummary)
       && MemoryOrderAssist.prepared(confirm) == null, "Complete native plans require no memory");
   var unencoded=new appeng.crafting.CraftingPlan(new GenericStack(AEItemKey.of(Items.OAK_PLANKS),4),0,true,false,new KeyCounter(),new KeyCounter(),missing,Map.of());
   var other=new appeng.menu.me.crafting.CraftConfirmMenu(9,player.getInventory(),terminal);
   player.containerMenu=other;
   other.setJob(CompletableFuture.completedFuture(unencoded));
   other.broadcastChanges();
   h.assertTrue(other.getPlan().isSimulation() && MemoryOrderAssist.prepared(other)==null,"Unencoded final item cannot use memory to become encoded");
   packets.clear();
   ((ExactOrderConfirmation) other).ae2ts$planExact(target,ExactCount.of(4),"2*2");
   waitForExact(h,other,()->{
   h.assertTrue(packets.size()==1 && packets.getFirst().plan()==other.getPlan()
       && other.getPlan() instanceof ExactPlanSummary exact && "4".equals(exact.expression())
       && ((ExactOrderConfirmation)other).ae2ts$currentExactPlan()==null
       && !exact.timePlanning() && !exact.isSimulation() && MemoryOrderAssist.prepared(other)!=null,
       "Orders without AE2TS CPUs use native quantities and private memory assistance");
   player.containerMenu=menu;final boolean[] done={false};MemoryCrafting.assist(player,menu,prepared.requirements(),()->done[0]=true);
   h.runAfterDelay(5,()->{
    h.assertTrue(done[0]&&stock.get(AEItemKey.of(Items.OAK_PLANKS))==4&&stock.get(AEItemKey.of(Items.OAK_LOG))==0,"Intermediate crafted with real materials");
    h.assertTrue(menu.getCraftingMatrix().isEmpty(),"Assistance leaves empty matrix");
    var pickups = new ArrayList<Long>();
    player.connection.getConnection().channel().pipeline().addLast(new io.netty.channel.ChannelOutboundHandlerAdapter() {
     @Override public void write(io.netty.channel.ChannelHandlerContext ctx, Object msg, io.netty.channel.ChannelPromise promise) throws Exception {
      if (msg instanceof net.minecraft.network.protocol.game.ClientboundSoundPacket packet
          && packet.getSound().value() == net.minecraft.sounds.SoundEvents.ITEM_PICKUP
          && packet.getSource() == net.minecraft.sounds.SoundSource.PLAYERS) pickups.add(l.getGameTime());
      super.write(ctx, msg, promise);
     }
    });
    var logs = AEItemKey.of(Items.OAK_LOG);
    var planks = AEItemKey.of(Items.OAK_PLANKS);
    stock.add(logs, 321);
    grid.getStorageService().invalidateCache();
    done[0] = false;
    MemoryCrafting.assist(player, menu, Map.of(planks, 1284L), () -> done[0] = true);
    h.runAfterDelay(6, () -> {
     h.assertTrue(done[0] && stock.get(logs) == 0 && stock.get(planks) == 1288, "1280 + 4 planks across two ticks");
     h.assertTrue(pickups.size() == 2 && pickups.get(1) == pickups.get(0) + 1,
         "One pickup for each 20/1 batch tick and none after completion: " + pickups);
     MemoryCrafting.assist(player, menu, Map.of(planks, 4L), () -> h.fail("Missing logs must not complete"));
     h.runAfterDelay(3, () -> {
      h.assertTrue(pickups.size() == 2 && stock.get(planks) == 1288, "Missing materials produce no pickup");
      h.succeed();
     });
    });
   });
   });
  });
 }
 private static void waitForExact(GameTestHelper h, appeng.menu.me.crafting.CraftConfirmMenu menu, Runnable done) {
  menu.broadcastChanges();
  h.assertTrue(menu.isValidMenu(),"Exact confirmation stays valid");
  if(menu.getPlan()!=null)done.run();
  else h.runAfterDelay(1,()->waitForExact(h,menu,done));
 }
}
