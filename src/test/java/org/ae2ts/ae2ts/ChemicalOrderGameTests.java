package org.ae2ts.ae2ts;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.menu.me.crafting.*;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.util.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public class ChemicalOrderGameTests {
 @GameTest(template="empty",timeoutTicks=240) public static void realChemicalExactOrderCompletes(GameTestHelper h){
 h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,AEBlocks.INTERFACE.block());h.setBlock(3,1,1,AEBlocks.CRAFTING_STORAGE_64K.block());
 h.runAtTickTime(80,()->{
 var host=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));var block=(appeng.blockentity.crafting.CraftingBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));var grid=host.getActionableNode().getGrid();var cpu=block.getCluster();h.assertTrue(cpu!=null,"CPU formed");
 AEKey chemical;try{chemical=(AEKey)Class.forName("me.ramidzkh.mekae2.ae2.MekanismKey").getMethod("of",mekanism.api.chemical.ChemicalStack.class).invoke(null,new mekanism.api.chemical.ChemicalStack(mekanism.common.registries.MekanismChemicals.REDSTONE.get(),10));}catch(Exception e){throw new RuntimeException(e);}
 var row=new ExactStatusEntry(0,chemical,ExactCount.ZERO,ExactCount.of(5760),ExactCount.of(778240));
 h.assertTrue(row.format(row.active,AmountFormat.FULL).equals(chemical.formatAmount(5760,AmountFormat.FULL))&&row.format(row.pending,AmountFormat.FULL).equals(chemical.formatAmount(778240,AmountFormat.FULL)),"Chemical monitor uses native bucket units");
 var stock=new KeyCounter();stock.add(AEItemKey.of(Items.REDSTONE),2);
 grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){public Component getDescription(){return Component.literal("test");}public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stock.add(k,n);return n;}public long extract(AEKey k,long n,Actionable a,IActionSource s){long v=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,v);return v;}public void getAvailableStacks(KeyCounter out){out.addAll(stock);}}));
 var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.REDSTONE),1)),List.of(new GenericStack(chemical,10)));var pattern=PatternDetailsHelper.decodePattern(encoded,h.getLevel());h.assertTrue(pattern!=null&&pattern.getOutputs().getFirst().what().equals(chemical),"Chemical pattern decoded");
 grid.getCraftingService().addGlobalCraftingProvider(new appeng.api.networking.crafting.ICraftingProvider(){public List<IPatternDetails> getAvailablePatterns(){return List.of(pattern);}public boolean isBusy(){return false;}public boolean pushPattern(IPatternDetails p,KeyCounter[] in){h.runAfterDelay(2,()->grid.getStorageService().getInventory().insert(chemical,10,Actionable.MODULATE,IActionSource.empty()));return true;}});
 h.runAfterDelay(5,()->{var player=GameTestPlayers.create(h);player.teleportTo(host.getBlockPos().getX()+.5,host.getBlockPos().getY(),host.getBlockPos().getZ()+.5);CraftAmountMenu.open(player,MenuLocators.forBlockEntity(host),chemical,10);var notices=new ArrayList<appeng.core.network.clientbound.CraftingJobStatusPacket>();
 player.connection.getConnection().channel().pipeline().addLast(new io.netty.channel.ChannelOutboundHandlerAdapter(){@Override public void write(io.netty.channel.ChannelHandlerContext ctx,Object msg,io.netty.channel.ChannelPromise promise)throws Exception{if(msg instanceof net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket packet&&packet.payload() instanceof appeng.core.network.clientbound.CraftingJobStatusPacket status)notices.add(status);super.write(ctx,msg,promise);}});
 var menu=(CraftAmountMenu)player.containerMenu;menu.confirm(20,false,false);var confirm=(CraftConfirmMenu)player.containerMenu;((ExactOrderConfirmation)confirm).ae2ts$planExact(chemical,ExactCount.of(20),"20");waitPlan(h,confirm,()->{confirm.broadcastChanges();h.assertTrue(!confirm.getPlan().isSimulation(),"Chemical exact plan has enough ingredients");confirm.startJob();h.assertTrue(cpu.isBusy(),"Chemical order accepted by CPU");
 h.assertTrue(notices.stream().anyMatch(n->n.status()==appeng.core.network.clientbound.CraftingJobStatusPacket.Status.STARTED&&n.requestedAmount()==20&&n.remainingAmount()==20),"Started notification carries real chemical amount");h.runAfterDelay(30,()->{h.assertTrue(!cpu.isBusy()&&stock.get(chemical)==20&&stock.get(AEItemKey.of(Items.REDSTONE))==0,"Chemical order completes exact conservation");h.assertTrue(notices.stream().anyMatch(n->n.status()==appeng.core.network.clientbound.CraftingJobStatusPacket.Status.FINISHED&&n.requestedAmount()==20&&n.remainingAmount()==0),"Finished notification carries actual amount and zero remainder");h.succeed();});});});
 });}
 static void waitPlan(GameTestHelper h,CraftConfirmMenu m,Runnable done){m.broadcastChanges();if(m.getPlan() instanceof ExactPlanSummary)done.run();else{h.assertTrue(m.isValidMenu(),"Plan valid");h.runAfterDelay(1,()->waitPlan(h,m,done));}}
}
