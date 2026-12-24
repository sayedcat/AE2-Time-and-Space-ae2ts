package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;
import org.ae2ts.ae2ts.lens.*;

/** Independent copied world; actual render and network synchronization, no user save access. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class LensClientChecks {
    private static final BlockPos O=new BlockPos(32,190,32);
    private static final StringBuilder report=new StringBuilder();
    private static CompletableFuture<Void> work;
    private static boolean started,done,inFrame;private static int stage;private static long deadline,next;
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);report.append("PASS ").append(s).append('\n');}
    private static void server(java.util.function.Consumer<ServerPlayer> action){
        var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});
    }
    private static void lens(ServerPlayer p,BlockPos pos,Direction.Axis axis){
        var l=p.serverLevel();var d=Direction.get(Direction.AxisDirection.POSITIVE,axis);
        l.setBlock(pos.relative(d),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        
        l.setBlock(pos,LensRegistration.LENS.get().defaultBlockState().setValue(GravitationalLensBlock.AXIS,axis).setValue(GravitationalLensBlock.MOUNTED,true),3);
    }
    private static LensBlockEntity client(BlockPos pos){return (LensBlockEntity)Minecraft.getInstance().level.getBlockEntity(pos);}
    private static void setup(ServerPlayer p){
        var l=p.serverLevel();p.setGameMode(GameType.CREATIVE);p.setNoGravity(true);p.closeContainer();
        for(int x=27;x<=39;x++)for(int z=27;z<=39;z++)for(int y=174;y<=195;y++)l.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);
        // Back wall and a dark floor make emitted light and the converging rays visible.
        for(int x=27;x<=39;x++)for(int y=175;y<=194;y++)l.setBlock(new BlockPos(x,y,30),Blocks.GRAY_CONCRETE.defaultBlockState(),2);
        for(int x=27;x<=39;x++)for(int z=30;z<=39;z++)l.setBlock(new BlockPos(x,175,z),Blocks.SMOOTH_STONE.defaultBlockState(),2);
        l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,l.getServer());l.setDayTime(6000);l.setWeatherParameters(6000,0,false,false);
        for(int y=-14;y<=2;y++)for(int x=0;x<=1;x++)l.setBlock(O.offset(x,y,0),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        lens(p,O,Direction.Axis.X);lens(p,O.below(8),Direction.Axis.X);
        Vec3 eye=new Vec3(39.5,187.8,44.5),aim=Vec3.atCenterOf(O.below(4));var delta=aim.subtract(eye);
        float yaw=(float)Math.toDegrees(Math.atan2(-delta.x,delta.z)),pitch=(float)-Math.toDegrees(Math.atan2(delta.y,Math.sqrt(delta.x*delta.x+delta.z*delta.z)));
        p.connection.teleport(eye.x,eye.y-p.getEyeHeight(),eye.z,yaw,pitch);
    }
    private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||inFrame||!Boolean.getBoolean("ae2ts.lensChecks"))return;inFrame=true;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("LensCheck",mc::stop);return;}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Client timeout at stage "+stage);
            if(stage==8&&mc.getOverlay()==null&&System.nanoTime()>=next){stage=9;next=System.nanoTime()+8_000_000_000L;mc.createWorldOpenFlows().openWorld("LensCheck",mc::stop);return;}
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+4_000_000_000L;}
            if(System.nanoTime()<next)return;
            if(stage==0){mc.setScreen(null);mc.options.hideGui=true;server(LensClientChecks::setup);stage=1;return;}
            if(stage==1){
                check(client(O)!=null&&client(O).brightness()==15,"Actual client receives root brightness 15");
                check(client(O).length()==8&&client(O).relay(),"Client receives eight-block focus at relay");
                check(client(O.below(8)).brightness()==7&&client(O.below(8)).length()==6,"Client relay retains seven and reaches one without restoring brightness");
                check(mc.level.getBrightness(LightLayer.BLOCK,O.below(3))>=12,"Client light engine receives actual world light");
                check(client(O).getBlockState().getValue(GravitationalLensBlock.MOUNTED),"Actual client renders adjacent two-post mount");
                check(mc.level.getBlockState(O.east()).is(ShimmeringSupportRegistration.BLOCK.get()),"Adjacent partner post remains present");
                check(mc.getBlockRenderer().getBlockModel(mc.level.getBlockState(O)).getQuads(null,null,mc.level.random).size()>0,"Placed horizontal model is baked");
                capture("lens-day-relay");server(p->p.serverLevel().setBlock(O.below(4),Blocks.STONE.defaultBlockState(),3));stage=2;return;
            }
            if(stage==2){
                check(client(O).length()==3,"Visible beam ends before actual obstruction");
                check(client(O.below(8)).brightness()==0,"Client downstream lens switches off after obstruction");
                capture("lens-blocked");server(p->p.serverLevel().removeBlock(O.below(4),false));stage=3;return;
            }
            if(stage==3){check(client(O.below(8)).brightness()==7,"Relay resumes after obstruction removed");server(p->p.serverLevel().setDayTime(18000));stage=4;return;}
            if(stage==4){
                check(client(O).brightness()==0&&client(O.below(8)).brightness()==0,"Night synchronizes both lenses off");
                check(mc.level.getBrightness(LightLayer.BLOCK,O.below(3))==0,"Real block illumination disappears at night");capture("lens-night");
                server(p->{p.serverLevel().setDayTime(6000);p.serverLevel().removeBlock(O.east(),false);});stage=5;return;
            }
            if(stage==5){
                check(mc.level.getBlockState(O).is(ShimmeringSupportRegistration.BLOCK.get()),"Removing partner unmounts lens but preserves original post");
                check(client(O.below(8)).brightness()==15,"Uncovered lower lens can now receive direct sunlight");
                server(p->p.serverLevel().setBlock(O.below(8),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3));stage=6;return;
            }
            if(stage==6){
                check(mc.level.getBrightness(LightLayer.BLOCK,O.below(9))==0,"Removing final lens leaves no real light");
                for(int i=1;i<=18;i++)check(!mc.level.getBlockState(O.below(i)).is(LensRegistration.LIGHT.get()),"No orphan light cells at depth "+i);
                capture("lens-removed");server(p->{lens(p,O,Direction.Axis.X);lens(p,O.below(8),Direction.Axis.X);});stage=7;return;
            }
            if(stage==7){
                check(client(O.below(8)).brightness()==7,"Restored lenses active before actual world reload");
                stage=8;next=System.nanoTime()+3_000_000_000L;
                mc.level.disconnect();mc.disconnect(new net.minecraft.client.gui.screens.TitleScreen());return;
            }
            if(stage==9){
                check(client(O)!=null&&client(O).brightness()==15&&client(O).length()==8,"Source and effect state reload after closing world");
                check(client(O.below(8)).brightness()==7,"Reloaded relay retains attenuation");
                check(mc.level.getBrightness(LightLayer.BLOCK,O.below(3))>=12,"Persisted illumination resumes after real reload");
                server(p->{p.serverLevel().setBlock(O,ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);p.serverLevel().setBlock(O.below(8),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);});stage=10;return;
            }
            if(stage==10){
                check(mc.level.getBrightness(LightLayer.BLOCK,O.below(3))==0,"Reloaded scheduled lights clean up after both sources removed");
                done=true;finish();
            }
        }catch(Throwable t){t.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(t).append('\n');done=true;finish();}
        finally{inFrame=false;}
    }
    private static void finish()throws Exception{Files.writeString(Path.of("lens-client-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
