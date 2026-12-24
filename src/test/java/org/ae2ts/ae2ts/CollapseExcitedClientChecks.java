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
import org.ae2ts.ae2ts.dimension.*;
import org.ae2ts.ae2ts.dimension.portal.*;
import org.ae2ts.ae2ts.lens.*;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class CollapseExcitedClientChecks {
 private static final BlockPos FIELD=new BlockPos(64,190,64),SOURCE=FIELD.above(7),ORIGIN=new BlockPos(0,50,0);
 private static final StringBuilder report=new StringBuilder();private static CompletableFuture<Void> work;
 private static boolean started,done,inFrame;private static int stage;private static long next,deadline;private static Vec3 eye,aim;
 private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 private static void server(java.util.function.Consumer<ServerPlayer> action){var mc=Minecraft.getInstance();work=CompletableFuture.runAsync(()->action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID())),mc.getSingleplayerServer());}
 private static void camera(ServerPlayer p,Vec3 e,Vec3 a){eye=e;aim=a;var v=a.subtract(e);p.connection.teleport(e.x,e.y-p.getEyeHeight(),e.z,(float)Math.toDegrees(Math.atan2(-v.x,v.z)),(float)-Math.toDegrees(Math.atan2(v.y,Math.sqrt(v.x*v.x+v.z*v.z))));}
 private static void mount(net.minecraft.server.level.ServerLevel l,BlockPos p,boolean shimmer){l.setBlock(p.east(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);l.setBlock(p,(shimmer?LensRegistration.SHIMMERING.get():LensRegistration.LENS.get()).defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,true).setValue(GravitationalLensBlock.FACING,Direction.SOUTH),3);}
 private static void force(net.minecraft.server.level.ServerLevel l,BlockPos p){var c=new ChunkPos(p);for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)l.setChunkForced(c.x+x,c.z+z,true);}
 private static void setup(ServerPlayer p){var l=p.serverLevel().getServer().overworld();p.teleportTo(l,76,197,77,0,0);p.setGameMode(GameType.CREATIVE);p.setNoGravity(true);p.closeContainer();force(l,FIELD);
  for(int x=61;x<=69;x++)for(int y=180;y<=202;y++)for(int z=61;z<=77;z++)l.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);
  mount(l,SOURCE,false);l.removeBlock(FIELD,false);l.setBlock(FIELD,TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState(),3);var f=(TimeCollapsePortalBlockEntity)l.getBlockEntity(FIELD);if(f==null)throw new AssertionError("Isolated field setup missing block entity: "+l.getBlockState(FIELD));var tag=f.saveWithoutMetadata(l.registryAccess());tag.putInt("FormationTicks",160);f.loadWithComponents(tag,l.registryAccess());
  l.setDayTime(6000);l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,l.getServer());l.setWeatherParameters(6000,0,false,false);
  var dest=l.getServer().getLevel(TimeCollapseDimension.KEY);force(dest,ORIGIN);force(dest,BlockPos.ZERO);for(int y=1;y<=50;y++)for(int x=0;x<=1;x++)dest.removeBlock(new BlockPos(x,y,0),false);for(var cell:BlockPos.betweenClosed(new BlockPos(-3,-4,-3),new BlockPos(7,2,9)))dest.removeBlock(cell,false);mount(dest,BlockPos.ZERO.below(3),true);dest.setBlock(new BlockPos(5,-3,4),Blocks.GLOWSTONE.defaultBlockState(),3);
  for(int x=-3;x<=7;x++)for(int z=-3;z<=9;z++)dest.setBlock(new BlockPos(x,-5,z),Blocks.SMOOTH_STONE.defaultBlockState(),3);
  camera(p,new Vec3(76,197,77),Vec3.atCenterOf(FIELD).add(0,2,0));
 }
 private static void capture(String name)throws Exception{try(var image=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){image.writeToFile(Path.of(name+".png"));}}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  if(done||inFrame||!Boolean.getBoolean("ae2ts.collapseChecks"))return;inFrame=true;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("LensCheck",mc::stop);return;}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Client timeout stage "+stage);
   if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
   if(eye!=null){var v=aim.subtract(eye);mc.player.setPos(eye.x,eye.y-mc.player.getEyeHeight(),eye.z);mc.player.setYRot((float)Math.toDegrees(Math.atan2(-v.x,v.z)));mc.player.setXRot((float)-Math.toDegrees(Math.atan2(v.y,Math.sqrt(v.x*v.x+v.z*v.z))));mc.player.setDeltaMovement(Vec3.ZERO);mc.setScreen(null);}
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+5_000_000_000L;}if(System.nanoTime()<next)return;
   if(stage==0){mc.options.hideGui=true;mc.setScreen(null);server(CollapseExcitedClientChecks::setup);stage=1;return;}
   if(stage==1){check(mc.level.getBlockEntity(FIELD) instanceof TimeCollapsePortalBlockEntity f&&f.isExcited(),"External field synchronized excited state");check(((LensBlockEntity)mc.level.getBlockEntity(SOURCE)).brightness()==15,"Actual sun source lit");capture("collapse-excited-outside");
    server(p->{p.teleportTo(p.serverLevel().getServer().getLevel(TimeCollapseDimension.KEY),8,1,9,0,0);for(var cell:BlockPos.betweenClosed(new BlockPos(-3,-4,-3),new BlockPos(7,2,9)))p.serverLevel().removeBlock(cell,false);mount(p.serverLevel(),BlockPos.ZERO.below(3),true);p.setNoGravity(true);camera(p,new Vec3(9,3,11),new Vec3(.8,-2,2));});stage=20;return;}
   if(stage==20){server(p->{var q=BlockPos.ZERO.below(3).south(2);check(p.serverLevel().getBrightness(LightLayer.BLOCK,q)>=10,"Server real light at post-origin receiver: "+p.serverLevel().getBrightness(LightLayer.BLOCK,q));report.append("SERVER minY=").append(p.serverLevel().getMinBuildHeight()).append(" pos=").append(p.position()).append(" engine=").append(p.serverLevel().getChunkSource().getLightEngine().getDebugData(LightLayer.BLOCK,SectionPos.of(q))).append('\n');});stage=21;return;}
   if(stage==21){var q=BlockPos.ZERO.below(3).south(2);report.append("CLIENT minY=").append(mc.level.getMinBuildHeight()).append(" pos=").append(mc.player.position()).append(" engine=").append(mc.level.getChunkSource().getLightEngine().getDebugData(LightLayer.BLOCK,SectionPos.of(q))).append(" originLight=").append(mc.level.getBrightness(LightLayer.BLOCK,BlockPos.ZERO)).append('\n');stage=2;return;}
   if(stage==2){check(mc.level.dimension().equals(TimeCollapseDimension.KEY),"Player entered internal realm");check(!CollapseLight.rays(mc.level).isEmpty(),"Internal light packet received after entry");check(CollapseLight.rays(mc.level).getFirst().origin().equals(ORIGIN),"Ray starts at same-side fifty");check(mc.level.getBlockState(ORIGIN).isAir(),"Pre-origin approach contains no emitting marker");check(((LensBlockEntity)mc.level.getBlockEntity(BlockPos.ZERO.below(3))).brightness()==12,"Internal tilted receiver gets twelve after origin");check(mc.level.getBrightness(LightLayer.BLOCK,BlockPos.ZERO.below(3).south(2))>=10,"Real internal block light exists: state="+mc.level.getBlockState(BlockPos.ZERO.below(3).south(2))+", actual="+mc.level.getBrightness(LightLayer.BLOCK,BlockPos.ZERO.below(3).south(2))+", length="+((LensBlockEntity)mc.level.getBlockEntity(BlockPos.ZERO.below(3))).length());check(mc.level.getBrightness(LightLayer.BLOCK,new BlockPos(5,-3,4))<15,"Ordinary glowstone does not emit fifteen");capture("collapse-excited-inside");
    server(p->{var outside=p.serverLevel().getServer().overworld();outside.setBlock(SOURCE.above(),Blocks.STONE.defaultBlockState(),3);});stage=3;return;}
   if(stage==3){check(CollapseLight.rays(mc.level).isEmpty(),"Continuous source loss clears ray packet");check(((LensBlockEntity)mc.level.getBlockEntity(BlockPos.ZERO.below(3))).brightness()==0,"Internal lens turned off");check(mc.level.getBrightness(LightLayer.BLOCK,BlockPos.ZERO.below(3).south(2))==0,"Imported illumination cleared");check(mc.level.getBrightness(LightLayer.BLOCK,new BlockPos(5,-3,4))==0,"Glowstone remains fully dark");capture("collapse-dark-inside");
    server(p->{p.teleportTo(p.serverLevel().getServer().overworld(),76,197,77,0,0);p.setNoGravity(true);camera(p,new Vec3(76,197,77),Vec3.atCenterOf(FIELD));});stage=4;return;}
   if(stage==4){check(mc.level.getBlockEntity(FIELD) instanceof TimeCollapsePortalBlockEntity f&&!f.isExcited(),"External field restored ordinary state");capture("collapse-ordinary-outside");done=true;finish();}
  }catch(Throwable t){t.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(t).append('\n');done=true;finish();}finally{inFrame=false;}
 }
 private static void finish()throws Exception{Files.writeString(Path.of("collapse-client-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
