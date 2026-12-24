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
import appeng.me.service.CraftingService;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.crafting.amount.*;
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimeArrayThroughputClientSmoke {
    private static final BlockPos O=new BlockPos(-55,-59,-12);
    private static boolean started,done;
    private static int stage,frames,testStage;
    private static long deadline,ready;
    private static CompletableFuture<Void> work;
    private static CraftingService service;
    private static IPatternDetails master,normal;
    private static java.util.concurrent.Future<? extends ICraftingPlan> calculated;
    private static final KeyCounter stored=new KeyCounter();
    private static AEItemKey key(String id){return AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mysticalagriculture:"+id)));}
    private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    private static AccessPortBlockEntity port(ServerPlayer p){return (AccessPortBlockEntity)p.level().getBlockEntity(O);}
    private static void server(java.util.function.Consumer<ServerPlayer> action){
        var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});
    }
    private static long start,outputBefore;
    private static int operations;
    private static IPatternDetails find(String out){
        var patterns=service.getCraftingFor(key(out));
        if(patterns.isEmpty())throw new AssertionError("No patterns for "+out);
        var pattern=patterns.iterator().next();
        check(pattern instanceof appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern,"Actual pattern wrapper: "+pattern.getClass().getName());return pattern;
    }
    private static void setup(ServerPlayer p){
        p.closeContainer();p.setInvulnerable(true);p.setNoGravity(true);p.teleportTo(-54.5,-57,-11.5);
        for(int x=-6;x<=2;x++)for(int z=-3;z<=3;z++)p.serverLevel().setChunkForced(x,z,true);
        p.serverLevel().getChunkAt(O);ready=p.level().getGameTime()+200;
    }
    private static final KeyCounter drawn=new KeyCounter();
    private static TimeArrayCraftingCpu task;
    private static long wall,completed=-1,previous,previousTick;
    private static final StringBuilder report=new StringBuilder();
    @SubscribeEvent public static void sample(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){
        if(!Boolean.getBoolean("ae2ts.timeArrayThroughputSmoke")||task==null||completed>=0)return;
        long now=event.getServer().overworld().getGameTime();
        var job=((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)task.cluster.craftingLogic).ae2ts$getJob();
        long left=0;if(job!=null)for(var v:((org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)job).ae2ts$getTasks().values())left+=((org.ae2ts.ae2ts.mixin.CraftingTaskProgressAccessor)v).ae2ts$getValue();
        var exact=ExactCpuJob.get(task.cluster);if(exact!=null){left=0;for(var n:exact.tasks.values())left+=n.asLong().orElseThrow();}
        if(now-start<12||now%20==0||left!=previous)report.append("tick=").append(now-start).append(" tasksLeft=").append(left).append(" delta=").append(previous-left).append(" budget=").append(task.operationBudget()).append('\n');
        if(previous>left&&previousTick>0&&now-start<15)check(now-previousTick<=3,"Extra native idle tick: "+(now-previousTick));
        if(previous>left)previousTick=now;
        previous=left;
        if(!task.cluster.isBusy()){
            completed=now;report.append("COMPLETE ticks=").append(now-start).append(" wallMs=").append((System.nanoTime()-wall)/1000000).append('\n');
        }
    }
    private static void test(ServerPlayer p){
        var port=port(p);var level=p.serverLevel();var pool=port.craftingCpu();
        var storage=port.mainNode().getGrid().getStorageService().getInventory();var src=new appeng.me.helpers.MachineSource(port);
        switch(testStage){
        case 1 -> {
            check(port.deviceOnline(),"Actual array offline");service=(CraftingService)port.mainNode().getGrid().getCraftingService();
            for(var child:pool.tasks())child.cluster.cancelJob();pool.refresh();
            for(String id:List.of("prudentium_essence","tertium_essence","imperium_essence","supremium_essence","supremium_block"))storage.extract(key(id),Long.MAX_VALUE,Actionable.MODULATE,src);
            storage.insert(key("inferium_essence"),230400,Actionable.MODULATE,src);
            if(storage.extract(key("master_infusion_crystal"),1,Actionable.SIMULATE,src)==0)storage.insert(key("master_infusion_crystal"),1,Actionable.MODULATE,src);
            calculated=service.beginCraftingCalculation(level,new ICraftingSimulationRequester(){
                public IActionSource getActionSource(){return src;}
                public appeng.api.networking.IGridNode getGridNode(){return port.mainNode().getNode();}
            },key("supremium_block"),100,CalculationStrategy.REPORT_MISSING_ITEMS);
            ready=level.getGameTime()+40;
        }
        case 2 -> {
            try{
                check(calculated.isDone(),"Planner not done");var plan=calculated.get();
                report.append("parallelism=").append(pool.parallelism()).append(" planSimulation=").append(plan.simulation()).append(" tasks=").append(plan.patternTimes()).append('\n');
                check(!plan.simulation(),"Missing materials: "+plan.missingItems());
                outputBefore=storage.extract(key("supremium_block"),Long.MAX_VALUE,Actionable.SIMULATE,src);
                check(service.submitJob(plan,null,pool.cluster,false,src).successful(),"Real planner submit failed");
                task=pool.tasks().getLast();start=level.getGameTime();wall=System.nanoTime();ready=start+600;
            }catch(Exception e){throw new IllegalStateException(e);}
        }
        case 3 -> {
            check(completed>=0,"Still running after600ticks: "+report);
            check(completed-start<=24,"Nested chain wasted parallel windows: "+(completed-start));
            long after=storage.extract(key("supremium_block"),Long.MAX_VALUE,Actionable.SIMULATE,src);
            check(after-outputBefore==100,"Final output mismatch "+(after-outputBefore));
            check(storage.extract(key("master_infusion_crystal"),Long.MAX_VALUE,Actionable.SIMULATE,src)==1,"Catalyst conservation failed");
            report.append("PASSED 100 blocks from real planner, all products and one crystal conserved.\n");
        }
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.timeArrayThroughputSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+360_000_000_000L;mc.createWorldOpenFlows().openWorld("ArrayThroughputVerifiedSmoke",mc::stop);}
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
        try{
            check(System.nanoTime()<deadline,"Timeout stage "+stage);
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<20)return;
            if(stage==0){if(mc.screen!=null)return;stage=1;server(TimeArrayThroughputClientSmoke::setup);return;}
            if(mc.level.getGameTime()<ready && !((stage==3||stage==6)&&completed>=0))return;
            if(stage>=4){Files.writeString(Path.of("array-throughput-result.txt"),report.toString());done=true;mc.stop();return;}
            testStage=stage;server(TimeArrayThroughputClientSmoke::test);stage++;
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("array-throughput-result.txt"),"FAILED stage "+stage+": "+t+"\n"+report);done=true;mc.stop();}
    }
}
