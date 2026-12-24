package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.block.client.TimeAccessPortScreen;

/** Opt-in server/client verification, using the disposable world and no packaged test classes. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimeCubeCapacityClientSmoke {
    private static final BlockPos ORIGIN=new BlockPos(0,180,0);
    private static boolean started,done,respawnRequested;
    private static int stage,frames;
    private static long stageStart,worldReadyAt;
    private static CompletableFuture<Void> work;
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private static void server(java.util.function.Consumer<ServerPlayer> action) {
        work=new CompletableFuture<>();
        var mc=Minecraft.getInstance();
        var uuid=mc.player.getUUID();
        mc.getSingleplayerServer().execute(()->{
            try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));work.complete(null);}
            catch(Throwable error){work.completeExceptionally(error);}
        });
    }
    private static void fillUnits(ServerPlayer player,Block block) {
        var center=TimeCoreAssembly.center(ORIGIN);
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)
            if(Math.abs(x)+Math.abs(y)+Math.abs(z)>1)player.serverLevel().setBlock(center.offset(x,y,z),block.defaultBlockState(),2);
    }
    private static void mixedUnits(ServerPlayer player,int memories,int parallels) {
        fillUnits(player,Blocks.AIR);
        BlockPos[] positions={new BlockPos(-1,-1,-1),new BlockPos(1,-1,-1),new BlockPos(-1,0,1),
                new BlockPos(1,0,1),new BlockPos(1,1,1),new BlockPos(-1,1,1),new BlockPos(-1,1,-1)};
        var center=TimeCoreAssembly.center(ORIGIN);
        for(int i=0;i<memories+parallels;i++)player.serverLevel().setBlock(center.offset(positions[i]),
                (i<memories?TimeUnitRegistration.MEMORY:TimeUnitRegistration.PARALLEL).block().get().defaultBlockState(),2);
    }
    private static void assertCapacity(AccessPortBlockEntity port,int core,int memories,int parallels,long bytes,int threads) {
        var capacity=port.cubeCapacity();
        check(capacity.available(),"Capacity unexpectedly disabled for core "+core);
        check(capacity.coreIndex()==core,"Wrong actual core");
        check(capacity.memoryUnits()==memories&&capacity.parallelUnits()==parallels,"Wrong unit counts: "+capacity);
        check(capacity.memoryBytes()==bytes,"Wrong memory: "+capacity.memoryBytes()+" expected "+bytes);
        check(capacity.parallelism()==threads,"Wrong parallelism: "+capacity.parallelism()+" expected "+threads);
    }
    private static void prepareAndCheck(ServerPlayer player) {
        var level=player.serverLevel();
        player.closeContainer();player.setGameMode(GameType.CREATIVE);player.setNoGravity(true);
        player.getAbilities().flying=true;player.getAbilities().mayfly=true;player.onUpdateAbilities();
        player.teleportTo(.5,182,.5);
        for(var cell:RecursiveTimeEntropyBlueprint.cells())level.getChunkAt(ORIGIN.offset(cell.offset()));
        level.setBlock(ORIGIN,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),2);
        for(var cell:RecursiveTimeEntropyBlueprint.cells())level.setBlock(ORIGIN.offset(cell.offset()),cell.block().defaultBlockState(),2);
        var port=(AccessPortBlockEntity)level.getBlockEntity(ORIGIN);
        check(port.refreshShellState(),"Test shell incomplete");
        var center=TimeCoreAssembly.center(ORIGIN);
        for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++){
            var block=TimeCubeAssembly.enclosureBlock(x,y,z);
            if(block!=null)level.setBlock(center.offset(x,y,z),block.defaultBlockState(),2);
        }
        for(var direction:Direction.values())level.setBlock(center.relative(direction),TimeUnitRegistration.ENTROPY_REDUCTION.block().get().defaultBlockState(),2);
        mixedUnits(player,2,1);
        level.setBlock(center.offset(4,0,0),TimeUnitRegistration.MEMORY.block().get().defaultBlockState(),2);
        level.setBlock(center.offset(0,4,0),TimeUnitRegistration.PARALLEL.block().get().defaultBlockState(),2);
        level.setBlock(center.offset(-1,-1,0),TimeUnitRegistration.MEMORY.block().get().defaultBlockState(),2);
        for(int radius:new int[]{2,3}){
            var pos=center.offset(radius,radius,radius);var block=TimeCubeAssembly.enclosureBlock(radius,radius,radius);
            level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
            check(!port.cubeCapacity().available(),"Incomplete outer layer still provides capacity");
            level.setBlock(pos,block.defaultBlockState(),2);
        }
        // Fixed expected values catch incorrect base units, multiplier order and 32-bit overflow.
        long[] memory={17_179_869_184L,68_719_476_736L,137_438_953_472L};
        int[] parallel={1024,4096,8192};
        for(int core=0;core<3;core++) {
            level.setBlock(center,TimeCoreAssembly.CORES.get(core).block().get().defaultBlockState(),2);
            assertCapacity(port,core,2,1,memory[core],parallel[core]);
        }
        fillUnits(player,TimeUnitRegistration.MEMORY.block().get());
        assertCapacity(port,2,20,0,1_374_389_534_720L,0);
        fillUnits(player,TimeUnitRegistration.PARALLEL.block().get());
        assertCapacity(port,2,0,20,0,163840);
        fillUnits(player,Blocks.AIR);
        assertCapacity(port,2,0,0,0,0);
        mixedUnits(player,2,3);
        level.setBlock(center,Blocks.AIR.defaultBlockState(),2);
        check(!port.cubeCapacity().available()&&port.cubeCapacity().memoryBytes()==0,"Missing core still contributes");
        level.setBlock(center,TimeCoreRegistration.EULER.block().get().defaultBlockState(),2);
        check(port.cubeCapacity().available()&&port.cubeCapacity().parallelism()==Long.MAX_VALUE&&port.cubeCapacity().memoryBytes()==Long.MAX_VALUE,"Euler fixed capacity");
        level.setBlock(center,TimeCoreRegistration.STABILITY.block().get().defaultBlockState(),2);
        level.setBlock(center.above(),TimeUnitRegistration.MEMORY.block().get().defaultBlockState(),2);
        check(!port.cubeCapacity().available()&&port.cubeCapacity().memoryUnits()==2,"Missing entropy face accepted or counted as memory");
        level.setBlock(center.above(),TimeUnitRegistration.ENTROPY_REDUCTION.block().get().defaultBlockState(),2);
        var damaged=RecursiveTimeEntropyBlueprint.cells().getFirst();
        level.setBlock(ORIGIN.offset(damaged.offset()),Blocks.AIR.defaultBlockState(),2);
        check(!port.refreshShellState()&&!port.cubeCapacity().available(),"Damaged shell still provides capacity");
        level.setBlock(ORIGIN.offset(damaged.offset()),damaged.block().defaultBlockState(),2);
        check(port.refreshShellState(),"Shell repair failed");
        assertCapacity(port,0,2,3,17_179_869_184L,3072);
        player.setShiftKeyDown(false);player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
                new BlockHitResult(ORIGIN.getCenter(),Direction.UP,ORIGIN,false));
        check(player.containerMenu instanceof TimeAccessPortMenu,"Port menu did not open");
        var menu=(TimeAccessPortMenu)player.containerMenu;
        check(menu.clickMenuButton(player,1),"Core preview arrow refused");
        check(menu.selectedCore()==1&&menu.coreMultiplier()==4&&menu.memoryCapacityBytes()==17_179_869_184L,"Preview selection changed actual multiplier");
        menu.broadcastChanges();
    }
    private static void capture(Minecraft mc,String name)throws Exception {
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),5,mc.getWindow().getScreenHeight()-5);
        mc.getToasts().clear();
        try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name));}
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception {
        if(done||!Boolean.getBoolean("ae2ts.timeCubeCapacitySmoke"))return;
        var mc=Minecraft.getInstance();
        mc.options.pauseOnLostFocus=false;
        if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;mc.createWorldOpenFlows().openWorld("ArrayJeiSmoke",mc::stop);}
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
        try {
            if(worldReadyAt==0)worldReadyAt=System.nanoTime();
            if(stage==0 && mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen && !respawnRequested) {
                respawnRequested=true;mc.player.respawn();mc.setScreen(null);frames=0;return;
            }
            if(stage==0 && mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);
            check(stage!=0||System.nanoTime()-worldReadyAt<20_000_000_000L,"World-entry screen did not close; "+clientState(mc));
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;stageStart=System.nanoTime();}
            if(stageStart!=0)check(System.nanoTime()-stageStart<30_000_000_000L,"Timed out at client stage "+stage+"; "+clientState(mc));
            if(++frames<20)return;
            if(stage==0){
                // Wait until world-entry screens finish before opening the test menu.
                if(mc.screen!=null||!mc.player.isAlive())return;
                System.out.println("CAPACITY CLIENT READY: "+clientState(mc));
                stage=1;server(TimeCubeCapacityClientSmoke::prepareAndCheck);return;
            }
            if(!(mc.screen instanceof TimeAccessPortScreen screen))return;
            var menu=(TimeAccessPortMenu)mc.player.containerMenu;
            if(stage==1) {
                if(menu.memoryUnits()!=2||menu.parallelUnits()!=3||menu.selectedCore()!=1)return;
                check(menu.capacityAvailable()&&menu.coreMultiplier()==4&&menu.memoryCapacityBytes()==17_179_869_184L&&menu.parallelism()==3072,"Initial client capacity differs from server");
                capture(mc,"cube-capacity-stable.png");
                check(screen.mouseClicked((screen.width-TimeAccessPortMenu.WIDTH)/2+70,(screen.height-TimeAccessPortMenu.HEIGHT)/2+96,0),"Client preview arrow did not click");
                stage=2;frames=0;stageStart=System.nanoTime();
            } else if(stage==2) {
                if(menu.selectedCore()!=2)return;
                check(menu.coreMultiplier()==4&&menu.parallelism()==3072,"Client preview changed provided capacity");
                stage=3;
                server(player->{
                    var center=TimeCoreAssembly.center(ORIGIN);
                    player.serverLevel().setBlock(center,TimeCoreRegistration.COMPUTATION.block().get().defaultBlockState(),2);
                    mixedUnits(player,1,4);
                    ((TimeAccessPortMenu)player.containerMenu).broadcastChanges();
                });
            } else if(stage==3) {
                if(menu.recognizedCore()!=1||menu.memoryUnits()!=1||menu.parallelUnits()!=4)return;
                check(menu.capacityAvailable()&&menu.coreMultiplier()==16&&menu.memoryCapacityBytes()==34_359_738_368L&&menu.parallelism()==16384,"Live client capacity update incorrect");
                capture(mc,"cube-capacity-computation.png");
                stage=4;
                server(player->{
                    player.serverLevel().setBlock(TimeCoreAssembly.center(ORIGIN),TimeCoreRegistration.REVERSAL.block().get().defaultBlockState(),2);
                    fillUnits(player,TimeUnitRegistration.PARALLEL.block().get());
                    ((TimeAccessPortMenu)player.containerMenu).broadcastChanges();
                });
            } else if(stage==4) {
                if(menu.recognizedCore()!=2||menu.parallelUnits()!=20)return;
                check(menu.parallelism()==163840&&menu.memoryCapacityBytes()==0,"Large parallel count was truncated during synchronization");
                stage=5;
                server(player->{fillUnits(player,TimeUnitRegistration.MEMORY.block().get());((TimeAccessPortMenu)player.containerMenu).broadcastChanges();});
            } else if(stage==5) {
                if(menu.memoryUnits()!=20)return;
                check(menu.memoryCapacityBytes()==1_374_389_534_720L&&menu.parallelism()==0,"Large memory count was truncated during synchronization");
                capture(mc,"cube-capacity-640g.png");
                Files.writeString(Path.of("cube-capacity-result.txt"),"PASSED: actual 20-cell cube statistics; stability/computation/reversal multipliers 4/16/32; 2G per unit=2*1024^3 bytes; 1280G without overflow; 163840 parallelism; outside cells/chiral ignored; zero units means zero capacity; missing core/entropy/shell or either new enclosure disables capacity; 98/218 layers excluded from statistics; Euler undefined; preview arrows do not alter actual stats; actual menu opening and live server-to-client memory/parallelism synchronization; screenshots.");
                done=true;mc.stop();
            }
        }catch(Throwable error){
            capture(mc,"cube-capacity-failure.png");
            error.printStackTrace();Files.writeString(Path.of("cube-capacity-result.txt"),"FAILED: "+error);done=true;mc.stop();
        }
    }
    private static String clientState(Minecraft mc) {
        String state="screen="+(mc.screen==null?"none":mc.screen.getClass().getSimpleName())+"; pos="+mc.player.position()
                +"; menu="+mc.player.containerMenu.getClass().getSimpleName();
        if(mc.player.containerMenu instanceof TimeAccessPortMenu menu)state+="; selected="+menu.selectedCore()+"; core="+menu.recognizedCore()
                +"; memory="+menu.memoryUnits()+"; parallel="+menu.parallelUnits()+"; available="+menu.capacityAvailable();
        return state;
    }
}
