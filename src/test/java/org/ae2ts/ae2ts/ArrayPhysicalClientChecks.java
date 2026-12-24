package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.blockentity.crafting.*;
import appeng.core.definitions.AEBlocks;
import appeng.crafting.CraftingPlan;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.provider.*;

/** Isolated real client: remote assembler input, output and animation packets. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class ArrayPhysicalClientChecks {
 private static final BlockPos O=new BlockPos(0,180,0),M=O.west(5);
 private static final AEItemKey LOG=AEItemKey.of(Items.OAK_LOG),PLANK=AEItemKey.of(Items.OAK_PLANKS);
 private static final KeyCounter stored=new KeyCounter();
 private static final StringBuilder report=new StringBuilder();
 private static CompletableFuture<Void> work;private static boolean started,done,normalAnimation,instantAnimation;
 private static long deadline,next;private static int stage;private static IPatternDetails pattern;private static CraftingCPUCluster cpu;
 private static void check(boolean b,String s){if(!b)throw new AssertionError(s);report.append("PASS ").append(s).append('\n');}
 private static void server(java.util.function.Consumer<ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
 private static AccessPortBlockEntity port(ServerPlayer p){return (AccessPortBlockEntity)p.level().getBlockEntity(O);}
 private static void setup(ServerPlayer p){
  var l=p.serverLevel();p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.connection.teleport(-4.5,181,4.5,180,10);
  for(var c:RecursiveTimeEntropyBlueprint.cells())l.getChunkAt(O.offset(c.offset()));
  l.setBlock(O,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),2);
  for(var c:RecursiveTimeEntropyBlueprint.cells())l.setBlock(O.offset(c.offset()),c.block().defaultBlockState(),2);
  var center=TimeCoreAssembly.center(O);
  for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++){
   var block=TimeCubeAssembly.enclosureBlock(x,y,z);
   if(block==null)block=x==0&&y==0&&z==0?TimeCoreRegistration.EULER.block().get():Math.abs(x)+Math.abs(y)+Math.abs(z)==1?TimeUnitRegistration.ENTROPY_REDUCTION.block().get():TimeUnitRegistration.MEMORY.block().get();
   l.setBlock(center.offset(x,y,z),block.defaultBlockState(),2);
  }
  for(int i=0;i<4;i++)l.setBlock(TimeCubeUnitControl.cells(O).get(i),AeUnitRegistration.INSTANT_EXECUTION.block().get().defaultBlockState(),2);
  l.setBlock(O.east(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
  l.setBlock(O.west(),ConjugatePatternProviderRegistration.BLOCK.get().defaultBlockState(),3);
  l.setBlock(M,AEBlocks.MOLECULAR_ASSEMBLER.block().defaultBlockState(),3);port(p).refreshCubeAnimation();
 }
 private static void configure(ServerPlayer p){
  var l=p.serverLevel();var provider=(PatternProviderBlockEntity)l.getBlockEntity(O.west());var assembler=(MolecularAssemblerBlockEntity)l.getBlockEntity(M);
  appeng.api.networking.GridHelper.createConnection(provider.getActionableNode(),assembler.getActionableNode());
  var logic=(ConjugatePatternProviderLogic)provider.getLogic();logic.getMachineMarker().setItemDirect(0,new ItemStack(AEBlocks.MOLECULAR_ASSEMBLER.block()));logic.setNetworkBridge(true);
  var stacks=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));stacks.set(0,new ItemStack(Items.OAK_LOG));var input=CraftingInput.ofPositioned(3,3,stacks).input();var recipe=l.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,l).orElseThrow();
  var encoded=PatternDetailsHelper.encodeCraftingPattern(recipe,stacks.toArray(ItemStack[]::new),new ItemStack(Items.OAK_PLANKS,4),false,false);logic.getPatternInv().setItemDirect(0,encoded);logic.updatePatterns();pattern=PatternDetailsHelper.decodePattern(encoded,l);
  stored.set(LOG,1000);port(p).mainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
   public Component getDescription(){return Component.literal("Physical client test storage");}
   public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
   public long extract(AEKey k,long n,Actionable a,IActionSource s){long take=Math.min(n,stored.get(k));if(a==Actionable.MODULATE)stored.remove(k,take);return take;}
   public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stored.add(k,n);return n;}
  }));
 }
 private static void submit(ServerPlayer p,boolean exact){
  var port=port(p);port.refreshCubeAnimation();port.craftingCpu().refresh();var grid=port.mainNode().getGrid();
  if(exact){var plan=ExactCraftingPlanner.plan(grid,IActionSource.empty(),p.level(),PLANK,ExactCount.of(160));check(ExactCpuJob.submit(port.craftingCpu().cluster,grid,plan,IActionSource.empty()).successful(),"Exact remote job admitted");}
  else{var used=new KeyCounter();used.set(LOG,40);var plan=new CraftingPlan(new GenericStack(PLANK,160),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,40L));check(port.craftingCpu().cluster.submitJob(grid,plan,IActionSource.empty(),null).successful(),"Native remote job admitted");}
  cpu=port.craftingCpu().tasks().getLast().cluster;
  if(exact){((ImmediateExecutionBridge)cpu.craftingLogic).ae2ts$requestImmediateExecution();ImmediateExecution.start(cpu.craftingLogic,List.of(PLANK));}
  cpu.craftingLogic.tickCraftingLogic(grid.getEnergyService(),(appeng.me.service.CraftingService)grid.getCraftingService());
  check(((MolecularAssemblerBlockEntity)p.level().getBlockEntity(M)).getInternalInventory().getStackInSlot(0).is(Items.OAK_LOG),"Actual remote assembler grid contains dispatched log, exact="+exact);
 }
 private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
 private static void processor(ServerPlayer p){
  var port=port(p);var grid=port.mainNode().getGrid();var provider=(PatternProviderBlockEntity)p.level().getBlockEntity(O.west());
  var output=AEItemKey.of(appeng.core.definitions.AEItems.ENGINEERING_PROCESSOR);var used=new KeyCounter();
  for(var item:List.of(appeng.core.definitions.AEItems.ENGINEERING_PROCESSOR_PRINT.asItem(),appeng.core.definitions.AEItems.SILICON_PRINT.asItem(),Items.REDSTONE))used.set(AEItemKey.of(item),128);
  var encoded=PatternDetailsHelper.encodeProcessingPattern(used.keySet().stream().map(k->new GenericStack(k,128)).toList(),List.of(new GenericStack(output,128)));
  provider.getLogic().getPatternInv().setItemDirect(0,encoded);provider.getLogic().updatePatterns();stored.addAll(used);
  var details=PatternDetailsHelper.decodePattern(encoded,p.level());port.craftingCpu().refresh();
  var plan=new CraftingPlan(new GenericStack(output,128),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(details,1L));
  check(port.craftingCpu().cluster.submitJob(grid,plan,IActionSource.empty(),null).successful(),"Vanilla processor batch admitted");cpu=port.craftingCpu().tasks().getLast().cluster;
  cpu.craftingLogic.tickCraftingLogic(grid.getEnergyService(),(appeng.me.service.CraftingService)grid.getCraftingService());
  var machine=(appeng.blockentity.misc.InscriberBlockEntity)p.level().getBlockEntity(O.west(2));
  check(machine.getInternalInventory().getStackInSlot(2).getCount()==64&&provider.getLogic().isBusy(),"Vanilla inscriber receives 64 while remaining batch stays in provider");
  for(int i=0;i<110;i++)machine.tickingRequest(machine.getActionableNode(),1);
  check(machine.getInternalInventory().getStackInSlot(3).getCount()==1,"Real inscriber has already produced one processor before instant click");
  ((ImmediateExecutionBridge)cpu.craftingLogic).ae2ts$requestImmediateExecution();ImmediateExecution.start(cpu.craftingLogic,List.of(output));ImmediateExecution.tick(cpu.craftingLogic);
 }
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.arrayPhysicalChecks"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("PhysicalCheck",mc::stop);return;}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
   if(stage==3||stage==5){var b=mc.level.getBlockEntity(M);if(b instanceof MolecularAssemblerBlockEntity a&&a.getAnimationStatus()!=null){
    if(stage==3&&!normalAnimation){normalAnimation=true;check(a.getAnimationStatus().getIs().is(Items.OAK_PLANKS),"Normal remote crafting receives native plank animation packet");capture("normal-assembler-animation");}
    if(stage==5&&!instantAnimation){instantAnimation=true;check(a.getAnimationStatus().getIs().is(Items.OAK_PLANKS),"Exact instant remote crafting receives native plank animation packet");capture("instant-assembler-animation");}
   }}
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+(stage==3?35_000_000_000L:stage==5?15_000_000_000L:4_000_000_000L);}
   if(System.nanoTime()<next)return;
   if(stage==0){mc.setScreen(null);server(ArrayPhysicalClientChecks::setup);stage=1;return;}
   if(stage==1){server(ArrayPhysicalClientChecks::configure);stage=2;return;}
   if(stage==2){server(p->submit(p,false));stage=3;return;}
   if(stage==3){check(normalAnimation,"Normal animation observed on real client");server(p->{check(!cpu.isBusy()&&stored.get(PLANK)==160&&stored.get(LOG)==960,"Normal remote outputs returned with conserved inputs");});stage=4;return;}
   if(stage==4){server(p->submit(p,true));stage=5;return;}
   if(stage==5){check(instantAnimation,"Instant animation observed on real client");server(p->{check(!cpu.isBusy()&&stored.get(PLANK)==320&&stored.get(LOG)==920,"Exact instant remote outputs returned with conserved inputs");});stage=6;return;}
   if(stage==6){server(p->{p.serverLevel().setBlock(O.west(),AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(),3);p.serverLevel().setBlock(O.west(2),AEBlocks.INSCRIBER.block().defaultBlockState(),3);});stage=7;return;}
   if(stage==7){server(ArrayPhysicalClientChecks::processor);stage=8;return;}
   if(stage==8){server(p->{
    check(!cpu.isBusy()&&stored.get(AEItemKey.of(appeng.core.definitions.AEItems.ENGINEERING_PROCESSOR))==128,"Running vanilla processor batch instant completes exactly 128");
    var machine=(appeng.blockentity.misc.InscriberBlockEntity)p.level().getBlockEntity(O.west(2));var provider=(PatternProviderBlockEntity)p.level().getBlockEntity(O.west());
    check(machine.getInternalInventory().isEmpty()&&!provider.getLogic().isBusy(),"No stranded processor ingredients, output or provider overflow");
    check(stored.get(PLANK)==320&&stored.get(LOG)==920,"Processor execution preserves previous assembler products");
   });stage=9;return;}
   if(stage==9){done=true;finish();}
  }catch(Throwable t){t.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(t).append('\n');done=true;finish();}
 }
 private static void finish()throws Exception{Files.writeString(Path.of("array-physical-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
