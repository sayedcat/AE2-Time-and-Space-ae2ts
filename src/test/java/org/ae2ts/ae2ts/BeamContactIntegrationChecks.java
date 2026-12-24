package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;
import org.ae2ts.ae2ts.lens.*;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class BeamContactIntegrationChecks {
    private static final BlockPos O=new BlockPos(64,190,64),M=O.below(4),R=M.south(6);
    private static final StringBuilder report=new StringBuilder();private static CompletableFuture<Void> work;
    private static boolean started,done,inFrame;private static int stage;private static long deadline,next;
    private static volatile Vec3 fixedEye,fixedAim;
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);report.append("PASS ").append(s).append('\n');}
    private static void server(java.util.function.Consumer<ServerPlayer> f){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{f.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
    private static LensBlockEntity be(BlockPos p){return (LensBlockEntity)Minecraft.getInstance().level.getBlockEntity(p);}
    private static void mount(ServerPlayer p,BlockPos pos,boolean shimmer){var l=p.serverLevel();l.setBlock(pos.east(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);l.setBlock(pos.west(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);l.setBlock(pos,(shimmer?LensRegistration.SHIMMERING.get():LensRegistration.LENS.get()).defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,false).setValue(GravitationalLensBlock.AXIS,Direction.Axis.X).setValue(GravitationalLensBlock.FACING,Direction.SOUTH),3);}
    private static void setup(ServerPlayer p){
        var l=p.serverLevel();p.setGameMode(GameType.CREATIVE);p.setNoGravity(true);p.closeContainer();
        for(int x=61;x<=69;x++)for(int y=180;y<=194;y++)for(int z=61;z<=77;z++)l.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);
        for(int y=180;y<=194;y++)for(int z=61;z<=77;z++)l.setBlock(new BlockPos(62,y,z),Blocks.GRAY_CONCRETE.defaultBlockState(),2);
        for(int x=62;x<=69;x++)for(int z=61;z<=77;z++)l.setBlock(new BlockPos(x,180,z),Blocks.SMOOTH_STONE.defaultBlockState(),2);
        for(int y=-6;y<=1;y++)for(int x:new int[]{-1,1})l.setBlock(O.offset(x,y,0),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        mount(p,O,false);mount(p,M,true);mount(p,R,true);
        l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,l.getServer());l.setDayTime(6000);l.setWeatherParameters(6000,0,false,false);
        var eye=new Vec3(76,190,78);var aim=Vec3.atCenterOf(M.south(3));var v=aim.subtract(eye);
        p.connection.teleport(eye.x,eye.y-p.getEyeHeight(),eye.z,(float)Math.toDegrees(Math.atan2(-v.x,v.z)),(float)-Math.toDegrees(Math.atan2(v.y,Math.sqrt(v.x*v.x+v.z*v.z))));
    }
    private static void capture(String s)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(s+".png"));}}
    private static void camera(ServerPlayer p,Vec3 eye,Vec3 aim){fixedEye=eye;fixedAim=aim;var v=aim.subtract(eye);p.connection.teleport(eye.x,eye.y-p.getEyeHeight(),eye.z,(float)Math.toDegrees(Math.atan2(-v.x,v.z)),(float)-Math.toDegrees(Math.atan2(v.y,Math.sqrt(v.x*v.x+v.z*v.z))));}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||inFrame||!Boolean.getBoolean("ae2ts.beamContact"))return;inFrame=true;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+300_000_000_000L;mc.createWorldOpenFlows().openWorld("LensCheck",mc::stop);return;}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout "+stage);
            if(stage==7&&mc.getOverlay()==null&&System.nanoTime()>=next){stage=8;next=System.nanoTime()+8_000_000_000L;mc.createWorldOpenFlows().openWorld("LensCheck",mc::stop);return;}
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(fixedEye!=null){
                var v=fixedAim.subtract(fixedEye);mc.player.setPos(fixedEye.x,fixedEye.y-mc.player.getEyeHeight(),fixedEye.z);
                mc.player.setYRot((float)Math.toDegrees(Math.atan2(-v.x,v.z)));mc.player.setXRot((float)-Math.toDegrees(Math.atan2(v.y,Math.sqrt(v.x*v.x+v.z*v.z))));
                mc.player.setDeltaMovement(Vec3.ZERO);mc.setScreen(null);
            }
            if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+4_000_000_000L;}
            if(System.nanoTime()<next)return;
            if(stage==0){mc.setScreen(null);mc.options.hideGui=true;server(BeamContactIntegrationChecks::setup);stage=1;return;}
            if(stage==1){BeamContactClientChecks.run(report);
                check(be(O).brightness()==15&&be(O).length()==4,"Gravity beam reaches tilted receiver");
                check(be(M).brightness()==11&&be(M).length()==6&&be(M).relay(),"Tilted receiver retains eleven and feeds horizontal relay");
                check(be(R).power(Direction.DOWN)==5&&be(R).length(Direction.DOWN)==4&&be(R).power(Direction.SOUTH)==0,"Second tilted mirror reflects horizontal light downwards with remaining five");
                check(LensBeam.output(be(M).getBlockState())==Direction.SOUTH,"Horizontal output follows synchronized facing");
                check(mc.level.getBrightness(LightLayer.BLOCK,M.south(2))>=9,"Actual client receives horizontal environment light");
                check(mc.level.getBlockState(M.below()).isAir()&&mc.level.getBlockState(M.below().west()).is(ShimmeringSupportRegistration.BLOCK.get())&&mc.level.getBlockState(M.below().east()).is(ShimmeringSupportRegistration.BLOCK.get()),"Mirror turns light horizontally and both separated support columns remain intact");
                var model=mc.getBlockRenderer().getBlockModel(mc.level.getBlockState(M));check(!model.getQuads(null,null,mc.level.random).isEmpty(),"135-degree plate model baked and visible");
                for(var pos:new BlockPos[]{O,M}){
                    var quads=mc.getBlockRenderer().getBlockModel(mc.level.getBlockState(pos)).getQuads(null,null,mc.level.random);
                    check(quads.stream().noneMatch(q->q.getSprite().contents().name().getPath().equals("missingno")),"No missing textures on placed lens "+pos);
                    check(quads.stream().anyMatch(q->q.getSprite().contents().name().getPath().endsWith("_face")),"Dedicated placed mirror face baked "+pos);
                    check(quads.stream().anyMatch(q->q.getSprite().contents().name().getPath().endsWith("_edge")),"Dedicated rim material baked "+pos);
                }
                check(!be(O).getBlockState().getValue(GravitationalLensBlock.MOUNTED)&&!be(M).getBlockState().getValue(GravitationalLensBlock.MOUNTED),"Both beams use centre-cell position without half-block offset");
                check(LensBeam.lightAt(mc.level,O.below(2))==13&&LensBeam.receiverLightAt(mc.level,O.below(2).east())==0,"Light follows centre column without phantom side-column reception");
                capture("shimmer-day-horizontal");server(p->camera(p,new Vec3(64.5,188,68),new Vec3(64.5,186.5,64.5)));stage=11;return;
            }
            if(stage==11){
                var state=be(M).getBlockState();var normal=LensBeam.normal(state);
                for(var dir:new Direction[]{Direction.DOWN,Direction.SOUTH}){var axis=Vec3.atLowerCornerOf(dir.getNormal());var offset=new Vec3(.04,.03,.02);var hit=org.ae2ts.ae2ts.lens.client.LensRenderer.surfaceOffset(state,offset,axis);check(Math.abs(hit.dot(normal))<1e-10,"Visible strand intersects actual mirror plane "+dir);}
                capture("shimmer-mirror-close");server(p->camera(p,new Vec3(64.5,193,67),new Vec3(64.5,190.5,64.5)));stage=12;return;}
            if(stage==12){capture("gravity-mirror-close");server(p->{p.serverLevel().setBlock(M.south(3),Blocks.STONE.defaultBlockState(),3);camera(p,new Vec3(69,188,65),Vec3.atCenterOf(M.south(3)));});stage=2;return;}
            if(stage==2){check(be(M).length()==2&&be(R).brightness()==0,"Actual obstruction truncates output and turns relay off");capture("shimmer-blocked");server(p->p.serverLevel().removeBlock(M.south(3),false));stage=3;return;}
            if(stage==3){check(be(R).power(Direction.DOWN)==5,"Reflected downward ray resumes after removing obstruction");server(p->p.serverLevel().setDayTime(18000));stage=4;return;}
            if(stage==4){check(be(O).brightness()==0&&be(M).brightness()==0&&be(R).brightness()==0,"Night disables entire bent path");check(mc.level.getBrightness(LightLayer.BLOCK,M.south(2))==0,"Night clears real horizontal illumination");capture("shimmer-night");server(p->p.serverLevel().setDayTime(6000));stage=5;return;}
            if(stage==5){check(be(M).brightness()==11,"Daylight restores tilted lens");server(p->p.serverLevel().removeBlock(M.east(),false));stage=6;return;}
            if(stage==6){check(!LensBeam.lens(mc.level.getBlockState(M))&&mc.level.getBlockState(M.west()).is(ShimmeringSupportRegistration.BLOCK.get()),"Breaking partner removes lens and preserves opposite post");check(be(R).brightness()==0,"Partner removal removes horizontal supply");server(p->{mount(p,M,true);});stage=9;return;}
            if(stage==9){check(be(R).brightness()==5,"Reinstalled lens restores horizontal path");stage=7;next=System.nanoTime()+3_000_000_000L;mc.level.disconnect();mc.disconnect(new net.minecraft.client.gui.screens.TitleScreen());return;}
            if(stage==8){check(be(M).brightness()==11&&be(R).brightness()==5,"Real world reload preserves tilted and horizontal relay states");check(mc.level.getBrightness(LightLayer.BLOCK,M.south(2))>=9,"Horizontal illumination restored after reload");server(p->{p.serverLevel().setBlock(O,Blocks.AIR.defaultBlockState(),3);});stage=10;return;}
            if(stage==10){check(be(M).brightness()==0&&be(R).brightness()==0,"Removing root shuts down both horizontal lenses");check(mc.level.getBrightness(LightLayer.BLOCK,M.south(2))==0,"No horizontal light after root removal");capture("shimmer-removed");done=true;finish();}
        }catch(Throwable t){t.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(t).append('\n');done=true;finish();}
        finally{inFrame=false;}
    }
    private static void finish()throws Exception{Files.writeString(Path.of("lens-gap-client-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
