package org.ae2ts.ae2ts;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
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
import org.ae2ts.ae2ts.motherrock.LuxMotherRockRegistration;
import org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class CrystalLightClientChecks {
 private static final BlockPos FIELD=new BlockPos(160,220,160),MIRROR=FIELD.north(7),SOURCE=MIRROR.above(2),TARGET=new BlockPos(0,2,4);
 private static boolean started,done,inFrame;private static int stage;private static long next,deadline;
 private static CompletableFuture<Void> work;private static Vec3 eye,aim;private static final StringBuilder report=new StringBuilder();
 private static void check(boolean b,String s){if(!b)throw new AssertionError(s);report.append("PASS ").append(s).append('\n');}
 private static void server(java.util.function.Consumer<ServerPlayer> a){var mc=Minecraft.getInstance();work=CompletableFuture.runAsync(()->a.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID())),mc.getSingleplayerServer());}
 private static void force(ServerLevel l,BlockPos p){var c=new ChunkPos(p);for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)l.setChunkForced(c.x+x,c.z+z,true);}
 private static void mount(ServerLevel l,BlockPos p,boolean m){l.setBlock(p.east(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);l.setBlock(p,(m?LensRegistration.SHIMMERING.get():LensRegistration.LENS.get()).defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,true).setValue(GravitationalLensBlock.FACING,Direction.SOUTH),3);}
 private static void view(ServerPlayer p,Vec3 e,Vec3 a){eye=e;aim=a;var d=a.subtract(e);p.connection.teleport(e.x,e.y-p.getEyeHeight(),e.z,(float)Math.toDegrees(Math.atan2(-d.x,d.z)),(float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z))));}
 private static void setup(ServerPlayer p){var l=p.serverLevel().getServer().overworld();p.teleportTo(l,170,226,170,0,0);p.setGameMode(GameType.CREATIVE);p.setNoGravity(true);force(l,FIELD);
  for(var q:BlockPos.betweenClosed(FIELD.offset(-3,-3,-9),FIELD.offset(4,8,4)))l.removeBlock(q,false);
  mount(l,SOURCE,false);mount(l,MIRROR,true);l.setBlock(FIELD,TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState(),3);
  var be=(TimeCollapsePortalBlockEntity)l.getBlockEntity(FIELD);var tag=be.saveWithoutMetadata(l.registryAccess());tag.putInt("FormationTicks",160);be.loadWithComponents(tag,l.registryAccess());
  l.setDayTime(6000);l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,l.getServer());l.setWeatherParameters(6000,0,false,false);
  var dest=l.getServer().getLevel(TimeCollapseDimension.KEY);
  for(int z=-50;z<=16;z++){var q=new BlockPos(0,2,z);force(dest,q);dest.removeBlock(q,false);dest.removeBlock(q.east(),false);}
  for(var q:BlockPos.betweenClosed(new BlockPos(-3,0,-3),new BlockPos(7,6,10)))dest.removeBlock(q,false);
  for(int x=-3;x<=7;x++)for(int z=-3;z<=10;z++)dest.setBlock(new BlockPos(x,-1,z),Blocks.SMOOTH_STONE.defaultBlockState(),3);
  view(p,new Vec3(172,226,170),Vec3.atCenterOf(FIELD));
 }
 private static void shot(String n)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(n+".png"));}}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  if(done||inFrame||!Boolean.getBoolean("ae2ts.crystalLightChecks"))return;inFrame=true;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+300_000_000_000L;mc.createWorldOpenFlows().openWorld("LensCheck",mc::stop);return;}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
   if(eye!=null){var d=aim.subtract(eye);mc.player.setPos(eye.x,eye.y-mc.player.getEyeHeight(),eye.z);mc.player.setYRot((float)Math.toDegrees(Math.atan2(-d.x,d.z)));mc.player.setXRot((float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z))));mc.player.setDeltaMovement(Vec3.ZERO);mc.setScreen(null);}
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+2_000_000_000L;}if(System.nanoTime()<next)return;
   if(stage==0){mc.options.hideGui=true;server(CrystalLightClientChecks::setup);stage=1;return;}
   if(stage==1){check(mc.level.getBlockEntity(FIELD) instanceof TimeCollapsePortalBlockEntity f&&f.isExcited(),"Real external field synchronized excited state from horizontal daylight");shot("crystal-excited-exterior");
    server(p->{p.teleportTo(p.serverLevel().getServer().getLevel(TimeCollapseDimension.KEY),7,3,10,0,0);p.setNoGravity(true);view(p,new Vec3(7,5,10),new Vec3(0,2,1));});stage=2;return;}
   if(stage==2){check(mc.level.dimension().equals(TimeCollapseDimension.KEY),"Entered real field dimension");check(CollapseLight.rays(mc.level).stream().anyMatch(r->r.direction()==Direction.SOUTH&&r.origin().equals(new BlockPos(0,2,-50))),"Client packet derives raised Y=2 horizontal path");
    server(p->{p.serverLevel().setBlock(TARGET,LuxMotherRockRegistration.SPARKLING.block().get().defaultBlockState(),3);});stage=3;return;}
   if(stage==3){check(mc.level.getBlockState(TARGET).is(LuxMotherRockRegistration.SPARKLING.block().get()),"Lux still present before five seconds");check(CollapseLight.at(mc.level,new BlockPos(0,2,2),null)==13,"Actual raised ray has correct attenuation");shot("crystal-raised-lux-before");next=System.nanoTime()+5_000_000_000L;stage=4;return;}
   if(stage==4){check(mc.level.getBlockState(TARGET).is(SpatialCrystalRegistration.MOTHER_ROCK.get()),"Actual spatial mother conversion synchronized after five seconds");shot("crystal-spatial-after");server(p->{var l=p.serverLevel().getServer().overworld();l.setBlock(SOURCE.above(),Blocks.STONE.defaultBlockState(),3);});stage=5;return;}
   if(stage==5){check(CollapseLight.rays(mc.level).isEmpty(),"Blocking real external source clears imported rays");shot("crystal-source-blocked");done=true;finish();}
  }catch(Throwable t){t.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(t);done=true;finish();}finally{inFrame=false;}
 }
 private static void finish()throws Exception{Files.writeString(Path.of("crystal-light-client-results.txt"),report.toString());Minecraft.getInstance().stop();}
}
