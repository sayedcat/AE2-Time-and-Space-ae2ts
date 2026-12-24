package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.crafting.CraftingPlan;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.me.service.CraftingService;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimeArraySplitClientSmoke {
    private static final BlockPos O=new BlockPos(0,180,0);
    private static boolean started,done;
    private static int stage,frames,pushed,testStage;
    private static long deadline,ready;
    private static CompletableFuture<Void> work;
    private static CraftingCPUCluster cpu;
    private static CraftingService service;
    private static IPatternDetails pattern;
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT),GOLD=AEItemKey.of(Items.GOLD_INGOT);
    private static final KeyCounter stored=new KeyCounter();
    private static CompoundTag saved;
    private static java.util.UUID job;
    private static long freeBefore;
    private static java.util.Set<java.util.UUID> ids;
    private static net.minecraft.core.BlockPos damaged;
    private static int pushedBefore;
    private static ICraftingProvider provider;
    private static final Map<Long,Integer> outputs=new TreeMap<>();
    @SubscribeEvent public static void outputs(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){
        if(service==null||done)return;
        long now=event.getServer().overworld().getGameTime();
        for(var entry:new ArrayList<>(outputs.entrySet()))if(entry.getKey()<=now){
            long accepted=cpu.getGrid().getStorageService().getInventory().insert(GOLD,entry.getValue(),Actionable.MODULATE,IActionSource.empty());
            check(accepted==entry.getValue(),"CPU rejected crafted outputs "+accepted+"/"+entry.getValue());outputs.remove(entry.getKey());
        }
    }
    private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    private static AccessPortBlockEntity port(ServerPlayer p){return (AccessPortBlockEntity)p.level().getBlockEntity(O);}
    private static void server(java.util.function.Consumer<ServerPlayer> action){
        var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});
    }
    private static void capacities(ServerPlayer p,int core,int mem,int parallel){
        var level=p.serverLevel();level.setBlock(TimeCoreAssembly.center(O),TimeCoreAssembly.CORES.get(core).block().get().defaultBlockState(),2);
        var cells=TimeCubeUnitControl.cells(O);
        for(int i=0;i<20;i++)level.setBlock(cells.get(i),(i<mem?TimeUnitRegistration.MEMORY:i<mem+parallel?TimeUnitRegistration.PARALLEL:TimeUnitRegistration.MEMORY).block().get().defaultBlockState(),2);
        var port=port(p);port.refreshCubeAnimation();port.craftingCpu().refresh();
    }
    private static CraftingPlan plan(long n){
        var used=new KeyCounter();used.add(IRON,n);
        return new CraftingPlan(new GenericStack(GOLD,n),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,n));
    }
    private static void setup(ServerPlayer p){
        var level=p.serverLevel();p.closeContainer();p.setInvulnerable(true);p.setNoGravity(true);p.teleportTo(.5,182,-3.5);
        level.removeBlock(O.east(),false);level.removeBlock(O,false);
        for(var c:RecursiveTimeEntropyBlueprint.cells())level.getChunkAt(O.offset(c.offset()));
        level.setBlock(O,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),2);
        for(var c:RecursiveTimeEntropyBlueprint.cells())level.setBlock(O.offset(c.offset()),c.block().defaultBlockState(),2);
        var center=TimeCoreAssembly.center(O);
        for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++){
            var block=TimeCubeAssembly.enclosureBlock(x,y,z);
            if(block==null)block=Math.abs(x)+Math.abs(y)+Math.abs(z)==1?TimeUnitRegistration.ENTROPY_REDUCTION.block().get():Blocks.AIR;
            level.setBlock(center.offset(x,y,z),block.defaultBlockState(),2);
        }
        capacities(p,0,1,1);
        level.setBlock(O.east(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        ready=level.getGameTime()+200;
    }
    private static void test(ServerPlayer p){
        var port=port(p);var level=p.serverLevel();
        var pool=port.craftingCpu();
        switch(testStage){
        case 1 -> {
            check(port.deviceOnline(),"Port not online");service=(CraftingService)port.mainNode().getGrid().getCraftingService();
            check(service.getCpus().size()==1,"Empty pool must expose one capacity entry");cpu=pool.cluster;
            check(cpu.getAvailableStorage()==8L*(1L<<30)&&cpu.getCoProcessors()+1==1024,"Wrong pool capacity");
            pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,1)),List.of(new GenericStack(GOLD,1))),level);
            stored.add(IRON,100000);
            MEStorage storage=new MEStorage(){
                public Component getDescription(){return Component.literal("Array split inventory");}
                public long insert(AEKey k,long n,Actionable a,IActionSource src){if(a==Actionable.MODULATE)stored.add(k,n);return n;}
                public long extract(AEKey k,long n,Actionable a,IActionSource src){long taken=Math.min(n,stored.get(k));if(a==Actionable.MODULATE)stored.remove(k,taken);return taken;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
            };
            port.mainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(storage));
            provider=new ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return List.of(pattern);}
                public boolean isBusy(){return false;}
                public boolean pushPattern(IPatternDetails d,KeyCounter[] inputs){pushed++;outputs.merge(level.getGameTime()+1,1,Integer::sum);return true;}
            };service.addGlobalCraftingProvider(provider);ready=level.getGameTime()+10;
        }
        case 2 -> {
            freeBefore=pool.freeMemory();
            // More than the usual fixed CPU slot counts, still with no extra blocks.
            for(int i=0;i<65;i++){
                var result=service.submitJob(plan(1),null,null,false,IActionSource.empty());check(result.successful(),"Dynamic submission "+i+" rejected "+result.errorCode());
                pool.tasks().getLast().cluster.craftingLogic.setJobSuspended(true);
            }
            check(pool.tasks().size()==65&&service.getCpus().size()==66,"No 65 independent tasks plus entry");
            check(pool.freeMemory()==freeBefore-65*64,"Task memory duplicated or not reserved");
            long left=pool.freeMemory();long iron=stored.get(IRON);
            var oversized=new CraftingPlan(new GenericStack(GOLD,1),left+1,false,false,new KeyCounter(),new KeyCounter(),new KeyCounter(),Map.of());
            check(!service.submitJob(oversized,null,null,false,IActionSource.empty()).successful(),"Over-reservation accepted");
            check(pool.tasks().size()==65&&stored.get(IRON)==iron,"Failed submit leaked task or materials");
            var first=pool.tasks().getFirst();first.cluster.cancelJob();first.cluster.craftingLogic.storeItems();pool.refresh();
            check(pool.tasks().size()==64&&pool.freeMemory()==freeBefore-64*64,"Cancel failed to reclaim exact reservation");
            for(var child:pool.tasks()){child.cluster.cancelJob();child.cluster.craftingLogic.storeItems();}pool.refresh();
            check(pool.freeMemory()==freeBefore&&stored.get(IRON)==100000,"Cancellation material total mismatch");
            // Two large real jobs share, rather than duplicate, the original 1024-operation window.
            for(int i=0;i<2;i++){check(service.submitJob(plan(1500),null,null,false,IActionSource.empty()).successful(),"Parallel job rejected");pool.tasks().getLast().cluster.craftingLogic.setJobSuspended(true);}
            damaged=TimeCubeUnitControl.cells(O).getLast();level.removeBlock(damaged,false);port.refreshCubeAnimation();ready=level.getGameTime()+20;
        }
        case 3 -> {
            check(pushed==0&&service.getCpus().isEmpty(),"Damaged split pool executed");capacities(p,0,1,1);
            for(var child:pool.tasks())child.cluster.craftingLogic.setJobSuspended(false);
            for(var child:pool.tasks())child.cluster.craftingLogic.tickCraftingLogic(port.mainNode().getGrid().getEnergyService(),service);
            check(pushed==1024,"Split multiplied/lost total budget "+pushed);
            for(var child:pool.tasks())check(child.cluster.craftingLogic.getInventory().list.get(IRON)==988,"Unfair division: each should dispatch512");
            ready=level.getGameTime()+60;
        }
        case 4 -> {
            pool.refresh();check(pushed==3000&&pool.tasks().isEmpty(),"Concurrent jobs failed to finish/drain");
            check(stored.get(IRON)==97000&&stored.get(GOLD)==3000,"Concurrent material accounting mismatch");check(pool.freeMemory()==freeBefore,"Finish did not restore memory");
            for(int i=0;i<3;i++){check(service.submitJob(plan(2+i),null,cpu,false,IActionSource.empty()).successful(),"Save test submit failed");pool.tasks().getLast().cluster.craftingLogic.setJobSuspended(true);}
            ids=new HashSet<>();for(var child:pool.tasks())ids.add(child.cluster.craftingLogic.getLastLink().getCraftingID());
            saved=port.saveWithoutMetadata(p.registryAccess());level.removeBlockEntity(O);
            var replacement=new AccessPortBlockEntity(O,level.getBlockState(O));replacement.loadWithComponents(saved,p.registryAccess());level.setBlockEntity(replacement);ready=level.getGameTime()+200;
        }
        case 5 -> {
            cpu=pool.cluster;service=(CraftingService)port.mainNode().getGrid().getCraftingService();
            check(pool.tasks().size()==3&&service.getCpus().size()==4,"Reload lost or duplicated tasks");
            var restored=new HashSet<java.util.UUID>();long reserved=0;
            for(var child:pool.tasks()){check(child.cluster.craftingLogic.isJobSuspended(),"Reload lost pause");restored.add(child.cluster.craftingLogic.getLastLink().getCraftingID());reserved+=child.cluster.craftingLogic.getInventory().list.get(IRON);}
            check(restored.equals(ids)&&reserved==9,"Reload changed IDs or lost ingredients");check(pool.freeMemory()==freeBefore-192,"Reload lost reservations");
            port.mainNode().getGrid().postEvent(new appeng.api.networking.events.GridCraftingCpuChange(port.mainNode().getNode()));ready=level.getGameTime()+10;
        }
        case 6 -> {
            check(service.getCpus().size()==4,"List rebuild lost/duplicated tasks");level.removeBlock(O.east(),false);ready=level.getGameTime()+200;
        }
        case 7 -> {
            check(service.getCpus().isEmpty()&&pool.tasks().size()==3,"Disconnect lost task or left selectable CPU");level.setBlock(O.east(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);ready=level.getGameTime()+200;
        }
        case 8 -> {
            check(service.getCpus().size()==4,"Reconnect failed");
            // Existing exact-count orders must enter the same pool and reserve their actual bytes.
            var exact=new org.ae2ts.ae2ts.crafting.amount.ExactCraftingPlan(GOLD,org.ae2ts.ae2ts.crafting.amount.ExactCount.of(5),org.ae2ts.ae2ts.crafting.amount.ExactCount.of(128),Map.of(IRON,org.ae2ts.ae2ts.crafting.amount.ExactCount.of(5)),Map.of(),Map.of(),Map.of(pattern,org.ae2ts.ae2ts.crafting.amount.ExactCount.of(5)),Map.of(),false);
            var result=org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.submit(cpu,port.mainNode().getGrid(),exact,IActionSource.empty());check(result.successful(),"Exact split job failed");
            check(pool.tasks().size()==4&&pool.freeMemory()==freeBefore-320,"Exact reservation not in shared pool");
            for(var child:pool.tasks())child.cluster.craftingLogic.setJobSuspended(false);ready=level.getGameTime()+40;
        }
        case 9 -> {
            pool.refresh();check(pool.tasks().isEmpty()&&stored.get(GOLD)==3014&&stored.get(IRON)==96986,"Restored/exact jobs did not finish correctly");
            check(pool.freeMemory()==freeBefore,"Memory not reclaimed");
            // Failed extraction must not allocate a child or reserve its storage.
            var used=new KeyCounter();used.add(AEItemKey.of(Items.DIAMOND),1);
            var missing=new CraftingPlan(new GenericStack(GOLD,1),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of());
            check(!service.submitJob(missing,null,null,false,IActionSource.empty()).successful()&&pool.tasks().isEmpty()&&pool.freeMemory()==freeBefore,"Missing ingredient leaked reservation");
            for(int i=0;i<2;i++){check(service.submitJob(plan(2),null,null,false,IActionSource.empty()).successful(),"Break test setup");pool.tasks().getLast().cluster.craftingLogic.setJobSuspended(true);}
            level.removeBlock(O,false);check(stored.get(IRON)==96986&&service.getCpus().isEmpty(),"Breaking pool lost materials or left ghost CPUs");
        }
        default -> throw new AssertionError("Unexpected stage");
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.timeArraySplitSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(!started&&mc.getOverlay()==null&&(mc.screen!=null||mc.level==null)){started=true;deadline=System.nanoTime()+360_000_000_000L;mc.createWorldOpenFlows().openWorld("ArrayJeiSmoke",mc::stop);}
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
        try{
            check(System.nanoTime()<deadline,"Timeout stage "+stage);
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<20)return;
            if(stage==0){if(mc.screen!=null)return;stage=1;server(TimeArraySplitClientSmoke::setup);return;}
            if(mc.level.getGameTime()<ready)return;
            if(stage>=10){Files.writeString(Path.of("array-split-result.txt"),"PASSED: 65 concurrent independent dynamically allocated tasks plus remaining-capacity entry; exact shared memory reservations and rejection; cancellation reclaim; two real1500-copy tasks share1024 operations equally; all3000 outputs accounted; damage pause and repair; reload preserves3 task IDs, pause and reserved materials; CPU list rebuild; disconnect/reconnect; exact-order shared128byte reservation and completion; failed ingredient rollback; port removal refunds all tasks without ghost CPUs.");done=true;mc.stop();return;}
            testStage=stage;server(TimeArraySplitClientSmoke::test);stage++;
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("array-split-result.txt"),"FAILED stage "+stage+": "+t);done=true;mc.stop();}
    }
}
