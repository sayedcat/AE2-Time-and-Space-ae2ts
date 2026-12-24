package org.ae2ts.ae2ts;

import Item.ModItem;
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
import appeng.api.parts.*;
import appeng.core.definitions.*;
import appeng.parts.networking.CablePart;
import appeng.blockentity.networking.CableBusBlockEntity;
import org.ae2ts.ae2ts.dimension.*;
import org.ae2ts.ae2ts.dimension.portal.*;
import org.ae2ts.ae2ts.lens.*;
import org.ae2ts.ae2ts.fiber.OpticalLightNetwork;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class OpticalLightClientChecks {
 static final BlockPos FIELD=new BlockPos(160,220,160),MIRROR=FIELD.north(7),SOURCE=MIRROR.above(2),TARGET=new BlockPos(0,2,4);
 static boolean started,done,inFrame;static int stage;static long next,deadline;static CompletableFuture<Void> work;static final StringBuilder report=new StringBuilder();
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);report.append("PASS ").append(s).append('\n');}
 static void server(java.util.function.Consumer<ServerPlayer> action){var mc=Minecraft.getInstance();work=CompletableFuture.runAsync(()->action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID())),mc.getSingleplayerServer());}
 static void force(ServerLevel l,BlockPos p){var c=new ChunkPos(p);for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)l.setChunkForced(c.x+x,c.z+z,true);}
 static void mount(ServerLevel l,BlockPos p,boolean mirror){l.setBlock(p.east(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);l.setBlock(p,(mirror?LensRegistration.SHIMMERING.get():LensRegistration.LENS.get()).defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,true).setValue(GravitationalLensBlock.FACING,Direction.SOUTH),3);}
 static CablePart cable(net.minecraft.world.level.Level l,BlockPos p){return (CablePart)((CableBusBlockEntity)l.getBlockEntity(p)).getPart(null);}
 static void setup(ServerPlayer player){var outside=player.getServer().overworld();force(outside,FIELD);outside.setDayTime(6000);outside.updateSkyBrightness();outside.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,outside.getServer());outside.setWeatherParameters(6000,0,false,false);
  for(var p:BlockPos.betweenClosed(FIELD.offset(-3,-3,-9),FIELD.offset(4,8,4)))outside.removeBlock(p,false);
  mount(outside,SOURCE,false);mount(outside,MIRROR,true);outside.setBlock(FIELD,TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState(),3);var f=(TimeCollapsePortalBlockEntity)outside.getBlockEntity(FIELD);var data=f.saveWithoutMetadata(outside.registryAccess());data.putInt("FormationTicks",160);f.loadWithComponents(data,outside.registryAccess());
  var inside=outside.getServer().getLevel(TimeCollapseDimension.KEY);force(inside,TARGET);force(inside,new BlockPos(0,2,-50));
  for(var p:BlockPos.betweenClosed(new BlockPos(-3,0,-51),new BlockPos(5,6,10)))inside.removeBlock(p,false);
  PartHelper.setPart(inside,TARGET,null,null,(IPartItem<?>)ModItem.SMART_OPTICAL_FIBER.get());PartHelper.setPart(inside,TARGET.south(),null,null,(IPartItem<?>)ModItem.SMART_OPTICAL_FIBER.get());
  inside.setBlock(TARGET.south(2),AEBlocks.DRIVE.block().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,Direction.SOUTH),3);
  player.setGameMode(GameType.CREATIVE);player.teleportTo(inside,7,4,10,0,0);player.setNoGravity(true);
 }
 static void shot(String name)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  if(done||inFrame||!Boolean.getBoolean("ae2ts.opticalLightChecks"))return;inFrame=true;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+300_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);return;}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
   mc.setScreen(null);mc.options.hideGui=true;mc.player.setDeltaMovement(Vec3.ZERO);var eye=new Vec3(6,5,11);var aim=Vec3.atCenterOf(TARGET);var delta=aim.subtract(eye);mc.player.setPos(eye.x,eye.y-mc.player.getEyeHeight(),eye.z);mc.player.setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));mc.player.setXRot((float)-Math.toDegrees(Math.atan2(delta.y,Math.sqrt(delta.x*delta.x+delta.z*delta.z))));
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+4_000_000_000L;}if(System.nanoTime()<next)return;
   if(stage==0){server(OpticalLightClientChecks::setup);stage=1;return;}
   if(stage==1){check(mc.level.dimension().equals(TimeCollapseDimension.KEY),"Actual field dimension synchronized");check(cable(mc.level,TARGET).isPowered(),"Client smart optical cable powered by actual light");check(cable(mc.level,TARGET).getChannelsOnSide(Direction.SOUTH)==1,"Client actual optical indicator shows one drive channel");
    check(CollapseLight.receiverAt(mc.level,TARGET)==11,"Client imported beam delivers strength eleven to receiver");shot("optical-light-powered");server(p->{check(OpticalLightNetwork.generatedFE(cable(p.serverLevel(),TARGET).getGridNode())==550_000,"Actual server produces exact 550kFE-equivalent per tick");p.serverLevel().setBlock(new BlockPos(0,2,-10),Blocks.STONE.defaultBlockState(),3);});stage=2;return;}
   if(stage==2){check(!cable(mc.level,TARGET).isPowered()&&cable(mc.level,TARGET).getChannelsOnSide(Direction.SOUTH)==0,"Client power and channel indicator clear after obstruction");shot("optical-light-dark");server(p->p.serverLevel().removeBlock(new BlockPos(0,2,-10),false));stage=3;return;}
   if(stage==3){check(cable(mc.level,TARGET).isPowered()&&cable(mc.level,TARGET).getChannelsOnSide(Direction.SOUTH)==1,"Client relight restores power and one channel");shot("optical-light-restored");done=true;finish();}
  }catch(Throwable t){t.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(t);done=true;finish();}finally{inFrame=false;}
 }
 static void finish()throws Exception{Files.writeString(Path.of("optical-light-client-results.txt"),report.toString());Minecraft.getInstance().stop();}
}
