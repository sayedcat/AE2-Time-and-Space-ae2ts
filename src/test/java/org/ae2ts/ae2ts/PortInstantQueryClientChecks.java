package org.ae2ts.ae2ts;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.block.client.TimeAccessPortScreen;
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class PortInstantQueryClientChecks {
    private static final BlockPos O=new BlockPos(0,180,0);
    private static int stage,frames;private static boolean opened,done;private static long changed,deadline;
    private static CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);report.append("PASS ").append(message).append('\n');}
    private static void configure(net.minecraft.server.level.ServerLevel level,int core,int count){
        level.setBlock(TimeCoreAssembly.center(O),TimeCoreAssembly.CORES.get(core).block().get().defaultBlockState(),2);
        var cells=TimeCubeUnitControl.cells(O);
        for(int i=0;i<cells.size();i++)level.setBlock(cells.get(i),(i<count?AeUnitRegistration.INSTANT_EXECUTION.block().get():TimeUnitRegistration.MEMORY.block().get()).defaultBlockState(),2);
        ((AccessPortBlockEntity)level.getBlockEntity(O)).refreshCubeAnimation();
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        var mc=Minecraft.getInstance();if(done||!Boolean.getBoolean("ae2ts.portInstantQueryChecks")||mc.getOverlay()!=null)return;
        try{
            mc.options.pauseOnLostFocus=false;
            if(!opened){opened=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
            if(System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(mc.player==null||mc.level==null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;changed=System.nanoTime();}
            if(++frames<30||System.nanoTime()-changed<1_000_000_000L)return;
            if(stage==0){mc.setScreen(null);server(p->{
                p.closeContainer();p.setNoGravity(true);p.setInvulnerable(true);p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.teleportTo(.5,181,.5);
                var level=p.serverLevel();
                for(var c:RecursiveTimeEntropyBlueprint.cells())level.getChunkAt(O.offset(c.offset()));
                level.setBlock(O,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),2);
                for(var c:RecursiveTimeEntropyBlueprint.cells())level.setBlock(O.offset(c.offset()),c.block().defaultBlockState(),2);
                var center=TimeCoreAssembly.center(O);
                for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++){
                    var b=TimeCubeAssembly.enclosureBlock(x,y,z);if(b==null)b=Math.abs(x)+Math.abs(y)+Math.abs(z)==1?TimeUnitRegistration.ENTROPY_REDUCTION.block().get():Blocks.AIR;
                    level.setBlock(center.offset(x,y,z),b.defaultBlockState(),2);
                }
                level.setBlock(O.east(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);configure(level,3,4);
                p.openMenu((AccessPortBlockEntity)level.getBlockEntity(O),buf->buf.writeBlockPos(O));
            });stage=1;return;}
            if(!(mc.screen instanceof TimeAccessPortScreen screen))return;
            var menu=(TimeAccessPortMenu)mc.player.containerMenu;
            if(stage==1){
                check(menu.instantUnits()==4&&menu.instantStatus()==5,"Real client receives 4/4 and ready from server");
                int left=(screen.width-TimeAccessPortMenu.WIDTH)/2,top=(screen.height-TimeAccessPortMenu.HEIGHT)/2;
                check(screen.mouseClicked(left+160,top+25,0)&&screen.coreInfoOpen(),"Core information opens with real click");stage=2;frames=0;return;
            }
            if(stage==2){capture("port-instant-query-ready.png");server(p->configure(p.serverLevel(),3,3));stage=3;return;}
            if(stage==3){check(menu.instantUnits()==3&&menu.instantStatus()==0,"Removing unit updates open menu to 3/4 without reopening");capture("port-instant-query-three.png");server(p->configure(p.serverLevel(),3,5));stage=4;return;}
            if(stage==4){check(menu.instantUnits()==5&&menu.instantStatus()==2,"Excess units remain visible despite invalid structure");server(p->configure(p.serverLevel(),0,4));stage=5;return;}
            if(stage==5){check(menu.instantUnits()==4&&menu.instantStatus()==1,"Unsupported actual core is reported");server(p->{configure(p.serverLevel(),3,4);p.serverLevel().setBlock(TimeCoreAssembly.center(O).east(),Blocks.AIR.defaultBlockState(),2);((AccessPortBlockEntity)p.serverLevel().getBlockEntity(O)).refreshCubeAnimation();});stage=6;return;}
            if(stage==6){check(menu.instantUnits()==4&&menu.instantStatus()==3,"Incomplete head does not claim ready");server(p->{p.serverLevel().setBlock(TimeCoreAssembly.center(O).east(),TimeUnitRegistration.ENTROPY_REDUCTION.block().get().defaultBlockState(),2);p.serverLevel().removeBlock(O.east(),false);((AccessPortBlockEntity)p.serverLevel().getBlockEntity(O)).refreshCubeAnimation();});stage=7;return;}
            if(stage==7){check(menu.instantUnits()==4&&menu.instantStatus()==4,"Offline array reports installed units but no active instant execution");done=true;finish();}
        }catch(Throwable error){error.printStackTrace();report.append("FAILED ").append(error).append('\n');done=true;finish();}
    }
    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable error){work.completeExceptionally(error);}});}
    private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var img=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){img.writeToFile(Path.of(name));}}
    private static void finish()throws Exception{Files.writeString(Path.of("port-instant-query-results.txt"),report.toString());Minecraft.getInstance().stop();}
}
