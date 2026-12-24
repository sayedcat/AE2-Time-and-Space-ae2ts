package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.me.helpers.PlayerSource;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.amount.TimePlan;

import java.nio.file.*;
import java.util.concurrent.*;

/** Exercises the real saved network with the user's current complete addon set. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimeArraySubmissionClientSmoke {
    private static boolean started,done;
    private static int stage,frames,order;
    private static long deadline,ready;
    private static CompletableFuture<Void> work;
    private static Future<ICraftingPlan> plan;
    private static AccessPortBlockEntity port;
    private static appeng.blockentity.misc.InterfaceBlockEntity host;
    private static TimeArrayCraftingCpu task;
    private static final KeyCounter stock=new KeyCounter();
    private static final StringBuilder report=new StringBuilder();
    private static final AEItemKey OAK=AEItemKey.of(Items.OAK_PLANKS);
    private static AEItemKey essence(){return AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mysticalagriculture:supremium_block")));}
    private static AEItemKey target(){return order<2?OAK:essence();}
    private static int amount(){return order==0?1000:order==1?3000:10;}
    private static long before;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static void log(String message){report.append(message).append('\n');org.slf4j.LoggerFactory.getLogger("AE2TS/SubmissionTest").info(message);}
    private static void server(java.util.function.Consumer<ServerPlayer> action){
        var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});
    }
    private static String state(){
        var pool=port.craftingCpu();var node=port.mainNode().getNode();
        return "port="+port.getBlockPos()+" formed="+port.cubeAnimationFormed()+" ready="+port.networkReadyForCpu()+" nodeOnline="+node.isOnline()+" powered="+node.isPowered()+" channels="+node.meetsChannelRequirements()+" connections="+node.getConnections().size()+" capacity="+port.cubeCapacity()+" poolActive="+pool.active()+" cpus="+node.getGrid().getCraftingService().getCpus().size()+" children="+pool.tasks().size();
    }
    private static void setup(ServerPlayer p){
        p.closeContainer();p.setInvulnerable(true);
        var level=p.serverLevel();var at=p.blockPosition();
        for(int x=(at.getX()>>4)-6;x<=(at.getX()>>4)+6;x++)for(int z=(at.getZ()>>4)-6;z<=(at.getZ()>>4)+6;z++)level.getChunk(x,z);
        double distance=Double.MAX_VALUE;
        for(int x=(at.getX()>>4)-6;x<=(at.getX()>>4)+6;x++)for(int z=(at.getZ()>>4)-6;z<=(at.getZ()>>4)+6;z++)
            for(var be:level.getChunk(x,z).getBlockEntities().values())if(be instanceof AccessPortBlockEntity found&&found.getBlockState().is(AccessPortRegistration.TIME_CUBE.block().get())&&at.distSqr(found.getBlockPos())<distance){port=found;distance=at.distSqr(found.getBlockPos());}
        check(port!=null,"No saved array near player "+at);
        var origin=port.getBlockPos();
        for(int x=(origin.getX()>>4)-4;x<=(origin.getX()>>4)+4;x++)for(int z=(origin.getZ()>>4)-4;z<=(origin.getZ()>>4)+4;z++)level.setChunkForced(x,z,true);
        p.teleportTo(origin.getX()+.5,origin.getY()+2,origin.getZ()-2.5);
        var hostAt=origin.north(4).above();level.setBlock(hostAt,AEBlocks.INTERFACE.block().defaultBlockState(),3);host=(appeng.blockentity.misc.InterfaceBlockEntity)level.getBlockEntity(hostAt);
        ready=level.getGameTime()+200;
    }
    private static void prepare(ServerPlayer p){
        port.refreshCubeAnimation();port.craftingCpu().refresh();log(state());
        check(port.craftingCpu().active(),"Actual array must be active");
        if(host.getMainNode().getGrid()!=port.mainNode().getGrid())appeng.api.networking.GridHelper.createConnection(host.getMainNode().getNode(),port.mainNode().getNode());
        var service=port.mainNode().getGrid().getCraftingService();
        check(!service.getCraftingFor(OAK).isEmpty(),"Saved oak plank pattern missing");
        for(var child:port.craftingCpu().tasks()){child.cluster.cancelJob();child.cluster.craftingLogic.storeItems();}port.craftingCpu().refresh();
        stock.add(AEItemKey.of(Items.OAK_LOG),20000);
        stock.add(AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mysticalagriculture:inferium_essence"))),230400);
        stock.add(AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mysticalagriculture:master_infusion_crystal"))),1);
        port.mainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
            public Component getDescription(){return Component.literal("Submission regression stock in save copy");}
            public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stock.add(k,n);return n;}
            public long extract(AEKey k,long n,Actionable a,IActionSource s){long taken=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,taken);return taken;}
            public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
        }));ready=p.level().getGameTime()+20;
    }
    private static void calculate(ServerPlayer p){
        var service=port.mainNode().getGrid().getCraftingService();var src=new PlayerSource(p,host);
        before=port.mainNode().getGrid().getStorageService().getInventory().extract(target(),Long.MAX_VALUE,Actionable.SIMULATE,src);
        plan=service.beginCraftingCalculation(p.level(),()->src,target(),amount(),CalculationStrategy.REPORT_MISSING_ITEMS);
    }
    private static void submit(ServerPlayer p){
        try{
            var result=plan.get();log("PLAN order="+order+" output="+result.finalOutput()+" type="+result.getClass().getName()+" simulation="+result.simulation()+" bytes="+result.bytes());
            check(result instanceof TimePlan,"Saved network did not use time planning");check(!result.simulation(),"Missing actual ingredients "+result.missingItems());
            var service=port.mainNode().getGrid().getCraftingService();var pool=port.craftingCpu();
            var accepted=service.submitJob(result,null,order==1?pool.cluster:null,true,new PlayerSource(p,host));
            log("SUBMIT order="+order+" result="+accepted.errorCode()+" "+state());
            check(accepted.successful(),"Saved network submission rejected "+accepted.errorCode());
            task=pool.tasks().getLast();log("CHILD active="+task.active()+" clusterActive="+task.cluster.isActive()+" memory="+task.memory()+" registered="+service.getCpus().contains(task.cluster));
            ready=p.level().getGameTime()+600;
        }catch(InterruptedException|ExecutionException t){throw new IllegalStateException(t);}
    }
    private static void completed(ServerPlayer p){
        check(!task.cluster.isBusy(),"Order did not complete within 600 ticks");
        var after=port.mainNode().getGrid().getStorageService().getInventory().extract(target(),Long.MAX_VALUE,Actionable.SIMULATE,new PlayerSource(p,host));
        check(after-before==amount(),"Output accounting "+after+" - "+before+" != "+amount());log("COMPLETE order="+order+" outputDelta="+(after-before));
        order++;
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.arraySubmissionSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(!started&&mc.getOverlay()==null&&(mc.screen!=null||mc.level==null)){started=true;deadline=System.nanoTime()+360_000_000_000L;mc.createWorldOpenFlows().openWorld("ArraySubmissionSmoke",mc::stop);}
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
        try{
            check(System.nanoTime()<deadline,"Timeout stage="+stage);
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<10)return;
            if(stage==0){if(mc.screen!=null)return;stage=1;server(TimeArraySubmissionClientSmoke::setup);return;}
            if(mc.level.getGameTime()<ready&&!(stage==5&&task!=null&&!task.cluster.isBusy()))return;
            switch(stage){
                case 1->{stage=2;server(TimeArraySubmissionClientSmoke::prepare);}
                case 2->{stage=3;server(TimeArraySubmissionClientSmoke::calculate);}
                case 3->{if(!plan.isDone())return;stage=5;server(TimeArraySubmissionClientSmoke::submit);}
                case 5->{stage=6;server(TimeArraySubmissionClientSmoke::completed);}
                case 6->{if(order<3){stage=2;ready=0;}else{log("PASSED actual save normal automatic and selected CPU submission; oak 1000 + 3000; nested essence 10; exact output accounting.");Files.writeString(Path.of("array-submission-result.txt"),report);done=true;mc.stop();}}
            }
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("array-submission-result.txt"),"FAILED stage="+stage+" "+t+"\n"+report);done=true;mc.stop();}
    }
}
