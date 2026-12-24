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
public final class TimeArrayMatrixClientSmoke {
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
    private static void test(ServerPlayer p){
        var port=port(p);var level=p.serverLevel();var pool=port.craftingCpu();
        var storage=port.mainNode().getGrid().getStorageService().getInventory();var src=new appeng.me.helpers.MachineSource(port);
        switch(testStage){
        case 1 -> {
            check(port.deviceOnline(),"Actual array offline");service=(CraftingService)port.mainNode().getGrid().getCraftingService();
            var a=find("prudentium_essence");master=a;var b=find("tertium_essence");var c=find("imperium_essence");var d=find("supremium_essence");
            for(var pattern:List.of(a,b,c,d)){
                check(TimeArrayReusableCrafting.route(pattern,service),"Actual matrix provider route rejected "+pattern);
                check(java.util.stream.StreamSupport.stream(service.getProviders(pattern).spliterator(),false).anyMatch(v->v.getClass().getName().contains("matrix")),"Not actual integrated matrix provider");
            }
            var used=new KeyCounter();used.add(key("inferium_essence"),65536);used.add(key("master_infusion_crystal"),1);
            outputBefore=storage.extract(key("supremium_essence"),Long.MAX_VALUE,Actionable.SIMULATE,src);
            var plan=new CraftingPlan(new GenericStack(key("supremium_essence"),256),1024,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(a,16384L,b,4096L,c,1024L,d,256L));
            check(service.submitJob(plan,null,pool.cluster,false,src).successful(),"Actual matrix nested submit failed");
            var child=pool.tasks().getLast();start=level.getGameTime();
            operations=child.cluster.craftingLogic.executeCrafting(100000,service,port.mainNode().getGrid().getEnergyService(),level);
            check(operations>1000,"Matrix still serial: "+operations);
            ready=level.getGameTime()+80;
        }
        case 2 -> {
            pool.refresh();check(pool.tasks().isEmpty(),"Actual matrix nested chain did not complete in80 ticks");
            long after=storage.extract(key("supremium_essence"),Long.MAX_VALUE,Actionable.SIMULATE,src);
            check(after-outputBefore==256,"Actual matrix final output mismatch "+(after-outputBefore));
            check(storage.extract(key("master_infusion_crystal"),Long.MAX_VALUE,Actionable.SIMULATE,src)==1,"Matrix catalyst lost/duplicated");
            // Destroy only the copied world's real matrix and verify the shortcut cannot bypass a broken machine.
            var core=new BlockPos(10,-53,25);level.removeBlock(core,false);ready=level.getGameTime()+40;
        }
        case 3 -> {check(!TimeArrayReusableCrafting.route(master,service),"Broken matrix still usable");}
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.timeArrayMatrixSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+360_000_000_000L;mc.createWorldOpenFlows().openWorld("ArrayMatrixSmoke",mc::stop);}
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
        try{
            check(System.nanoTime()<deadline,"Timeout stage "+stage);
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<20)return;
            if(stage==0){if(mc.screen!=null)return;stage=1;server(TimeArrayMatrixClientSmoke::setup);return;}
            if(mc.level.getGameTime()<ready)return;
            if(stage>=4){Files.writeString(Path.of("array-matrix-result.txt"),"PASSED: read-only cloned actual player world; actual EAEP integrated matrix providers accepted; nested65536 inferium to256 supremium using one master crystal completed within80ticks; first call operations="+operations+"; final products and catalyst conserved; destroyed matrix cannot route.");done=true;mc.stop();return;}
            testStage=stage;server(TimeArrayMatrixClientSmoke::test);stage++;
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("array-matrix-result.txt"),"FAILED stage "+stage+": "+t);done=true;mc.stop();}
    }
}
