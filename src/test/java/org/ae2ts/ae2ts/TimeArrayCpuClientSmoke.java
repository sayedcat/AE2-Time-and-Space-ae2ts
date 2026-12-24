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
public final class TimeArrayCpuClientSmoke {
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
        switch(testStage){
        case 1 -> {
            check(port.deviceOnline(),"Port not online");service=(CraftingService)port.mainNode().getGrid().getCraftingService();
            var cpus=service.getCpus();check(cpus.size()==1,"Expected one CPU: "+cpus.size());cpu=(CraftingCPUCluster)cpus.iterator().next();
            check(cpu.getAvailableStorage()==8L*(1L<<30),"Memory not 8 GiB");check(cpu.getCoProcessors()+1==1024,"Parallel not exactly 1024");
            for(int i=0;i<3;i++){capacities(p,i,2,3);check(cpu.getAvailableStorage()==4L*(1L<<30)*TimeCubeCapacity.multiplier(i),"Core memory multiplier");check(cpu.getCoProcessors()+1==3*256*TimeCubeCapacity.multiplier(i),"Core parallel multiplier");}
            capacities(p,3,2,3);check(service.getCpus().contains(cpu)&&cpu.getAvailableStorage()==Long.MAX_VALUE&&port.craftingCpu().parallelism()==Long.MAX_VALUE,"Euler fixed capacity");
            capacities(p,0,0,1);check(service.getCpus().isEmpty(),"Zero-memory CPU selected");
            capacities(p,0,1,0);check(service.getCpus().isEmpty(),"Zero-parallel CPU selected");
            capacities(p,0,1,1);check(service.getCpus().contains(cpu),"CPU not restored");
            var blank=new net.minecraft.world.item.ItemStack(Items.PAPER);
            pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,1)),List.of(new GenericStack(GOLD,1))),level);
            stored.add(IRON,2000);
            MEStorage storage=new MEStorage(){
                public Component getDescription(){return Component.literal("Array CPU test inventory");}
                public long insert(AEKey k,long n,Actionable a,IActionSource src){if(a==Actionable.MODULATE)stored.add(k,n);return n;}
                public long extract(AEKey k,long n,Actionable a,IActionSource src){long taken=Math.min(n,stored.get(k));if(a==Actionable.MODULATE)stored.remove(k,taken);return taken;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
            };
            port.mainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(storage));
            provider=new ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return List.of(pattern);}
                public boolean isBusy(){return false;}
                public boolean pushPattern(IPatternDetails d,KeyCounter[] inputs){
                    pushed++;
                    outputs.merge(level.getGameTime()+1,1,Integer::sum);return true;
                }
            };service.addGlobalCraftingProvider(provider);
            ready=level.getGameTime()+10;
        }
        case 2 -> {
            var result=service.submitJob(plan(1500),null,null,false,IActionSource.empty());check(result.successful(),"Real auto-selection rejected job "+result.errorCode());
            check(cpu.isBusy(),"Job not running");
            var cell=TimeCubeUnitControl.cells(O).getLast();level.removeBlock(cell,false);port.refreshCubeAnimation();
            check(!cpu.isActive()&&service.getCpus().isEmpty(),"Damaged array still active");
            ready=level.getGameTime()+20;
        }
        case 3 -> {
            check(pushed==0&&cpu.isBusy(),"Damaged array dispatched or lost job");
            capacities(p,0,1,1);
            cpu.craftingLogic.tickCraftingLogic(port.mainNode().getGrid().getEnergyService(),service);
            check(pushed==1024,"Native parallel budget expected1024 got"+pushed);
            ready=level.getGameTime()+30;
        }
        case 4 -> {
            check(pushed==1500&&!cpu.isBusy(),"Craft did not finish: pushed="+pushed+", busy="+cpu.isBusy()+", output="+stored.get(GOLD));check(stored.get(IRON)==500&&stored.get(GOLD)==1500,"Input/output mismatch");
            var result=service.submitJob(plan(4),null,cpu,false,IActionSource.empty());check(result.successful(),"Second job rejected");
            cpu.craftingLogic.setJobSuspended(true);job=cpu.craftingLogic.getLastLink().getCraftingID();
            saved=port.saveWithoutMetadata(p.registryAccess());
            // Recreate the block entity without breaking its block, as chunk reload does.
            level.removeBlockEntity(O);
            var reloaded=new AccessPortBlockEntity(O,level.getBlockState(O));reloaded.loadWithComponents(saved,p.registryAccess());level.setBlockEntity(reloaded);
            ready=level.getGameTime()+200;
        }
        case 5 -> {
            var cpus=port.mainNode().getGrid().getCraftingService().getCpus();check(cpus.size()==1,"Reload duplicated/lost CPU");cpu=(CraftingCPUCluster)cpus.iterator().next();service=(CraftingService)port.mainNode().getGrid().getCraftingService();
            check(cpu.isBusy()&&cpu.craftingLogic.isJobSuspended(),"Reload lost suspended task");check(job.equals(cpu.craftingLogic.getLastLink().getCraftingID()),"Reload changed job identity");
            check(cpu.craftingLogic.getInventory().list.get(IRON)==4,"Reload lost reserved input");
            var grid=port.mainNode().getGrid();grid.postEvent(new appeng.api.networking.events.GridCraftingCpuChange(port.mainNode().getNode()));
            ready=level.getGameTime()+10;
        }
        case 6 -> {
            check(service.getCpus().size()==1&&service.getCpus().contains(cpu),"List rebuild lost/duplicated CPU");
            cpu.craftingLogic.setJobSuspended(false);ready=level.getGameTime()+30;
        }
        case 7 -> {
            check(!cpu.isBusy()&&stored.get(GOLD)==1504,"Reloaded job failed to resume");
            var result=service.submitJob(plan(3),null,cpu,false,IActionSource.empty());check(result.successful(),"Cancellation setup failed");cpu.craftingLogic.setJobSuspended(true);
            level.setBlock(O.east(),Blocks.AIR.defaultBlockState(),3);ready=level.getGameTime()+200;
        }
        case 8 -> {
            check(service.getCpus().isEmpty()&&!cpu.isActive()&&cpu.isBusy(),"Disconnected job not paused");
            level.setBlock(O.east(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);ready=level.getGameTime()+200;
        }
        case 9 -> {
            check(service.getCpus().contains(cpu),"Reconnect lost CPU");
            cpu.cancelJob();cpu.craftingLogic.storeItems();check(!cpu.isBusy()&&stored.get(IRON)==496,"Cancellation failed to return reservations");
            check(port.getUpdateTag(p.registryAccess()).getAllKeys().stream().noneMatch(k->k.equals("ArrayCraftingCpu")),"Job leaked into rendering packet");
            // Break the controller with a reserved job: input must return before detaching.
            check(service.submitJob(plan(2),null,cpu,false,IActionSource.empty()).successful(),"Break setup failed");cpu.craftingLogic.setJobSuspended(true);
            level.removeBlock(O,false);check(stored.get(IRON)==496,"Controller break lost reserved ingredients");check(service.getCpus().isEmpty(),"Broken controller left ghost CPU");
        }
        default -> throw new AssertionError("Unexpected stage");
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.timeArrayCpuSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        // Dev runs can start with no title-screen instance after a previous
        // client task; level==null is the reliable pre-world state.
        if(!started&&mc.getOverlay()==null&&(mc.screen!=null||mc.level==null)){started=true;deadline=System.nanoTime()+360_000_000_000L;mc.createWorldOpenFlows().openWorld("ArrayJeiSmoke",mc::stop);}
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
        try{
            check(System.nanoTime()<deadline,"Timeout stage "+stage);
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<20)return;
            if(stage==0){if(mc.screen!=null)return;stage=1;server(TimeArrayCpuClientSmoke::setup);return;}
            if(mc.level.getGameTime()<ready)return;
            if(stage>=10){Files.writeString(Path.of("array-cpu-result.txt"),"PASSED: one native AE CPU; all defined core multipliers; long GiB capacity; exact 1024 native scheduling budget; real automatically selected 1500-item craft with material/output accounting; zero-memory/zero-parallel rejection and Euler fixed capacity; damage pause and repair; block entity recreation preserves suspended job, UUID and reserved materials; grid CPU rebuild; disconnect/reconnect; cancellation refunds; controller break refunds; no ghost CPU or job data in client render packet.");done=true;mc.stop();return;}
            testStage=stage;server(TimeArrayCpuClientSmoke::test);stage++;
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("array-cpu-result.txt"),"FAILED stage "+stage+": "+t);done=true;mc.stop();}
    }
}
