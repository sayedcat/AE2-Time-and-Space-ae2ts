package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/** Capture actual animated translucent terrain, with the block state held constant. */
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class InjectedCrystalFadeClientSmoke {
    static boolean started,done,closing;static int stage,last=-1;static long deadline;
    static CompletableFuture<Void> work;static final StringBuilder report=new StringBuilder();
    static final BlockPos POS=new BlockPos(500,180,500);
    static Vec3 eye=new Vec3(502.6,182.1,503.8),aim=Vec3.atCenterOf(POS);
    static final Set<Integer> captured=new HashSet<>();
    static Object animation;
    static java.lang.reflect.Field frameIndex;
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
    static void camera(){var mc=Minecraft.getInstance();var d=aim.subtract(eye);mc.player.setPos(eye.x,eye.y-mc.player.getEyeHeight(),eye.z);mc.player.setYRot((float)Math.toDegrees(Math.atan2(-d.x,d.z)));mc.player.setXRot((float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z))));mc.player.setDeltaMovement(Vec3.ZERO);}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.injectedFadeSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage="+stage);
            if(closing){if(mc.getSingleplayerServer()==null){Files.writeString(Path.of("injected-fade-result.txt"),"PASSED\n"+report);done=true;mc.stop();}return;}
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;stage=1;}
            if(stage==0){mc.setScreen(null);mc.options.hideGui=true;var id=mc.player.getUUID();work=CompletableFuture.runAsync(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();var l=p.serverLevel();l.getChunkAt(POS);
                for(var pos:BlockPos.betweenClosed(POS.offset(-3,-1,-3),POS.offset(4,4,5)))l.removeBlock(pos,false);
                for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)l.setBlock(POS.offset(x,-1,z),net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState(),3);
                l.setBlock(POS,Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK.get().defaultBlockState(),3);l.setBlock(POS.north(),net.minecraft.world.level.block.Blocks.RED_CONCRETE.defaultBlockState(),3);
                l.setDayTime(6000);l.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false,l.getServer());l.setWeatherParameters(6000,0,false,false);
                p.connection.teleport(eye.x,eye.y-p.getEyeHeight(),eye.z,0,0);
            },mc.getSingleplayerServer());return;}
            mc.setScreen(null);camera();
            if(stage==1){
                var sprite=mc.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.parse("ae2ts:block/time_injected_crystal_block"));var contents=sprite.contents();
                check(contents.width()==16&&contents.height()==16&&contents.getUniqueFrames().count()==128,"Actual atlas loads 128 frames at original 16x16 resolution");
                var animated=Arrays.stream(contents.getClass().getDeclaredFields()).filter(f->f.getType().getSimpleName().equals("AnimatedTexture")).findFirst().orElseThrow();animated.setAccessible(true);animation=animated.get(contents);check(animation!=null,"Actual sprite has native animation");
                var atlas=(net.minecraft.client.renderer.texture.TextureAtlas)mc.getTextureManager().getTexture(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS);
                var ticks=atlas.getClass().getDeclaredField("animatedTextures");ticks.setAccessible(true);
                Object running=null;for(Object wrapper:(List<?>)ticks.get(atlas)){
                    var owner=wrapper.getClass().getDeclaredField("this$0");owner.setAccessible(true);if(owner.get(wrapper)!=sprite)continue;
                    var inner=wrapper.getClass().getDeclaredField("val$spriteticker");inner.setAccessible(true);running=inner.get(wrapper);break;
                }
                check(running!=null,"Actual atlas ticker advances this sprite");animation=running;
                frameIndex=animation.getClass().getDeclaredField("frame");frameIndex.setAccessible(true);stage=2;return;
            }
            if(stage==2){
                if(!mc.level.getBlockState(POS).is(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK.get()))return;
                int frame=frameIndex.getInt(animation);if(frame!=last){last=frame;if(Set.of(0,16,24,32,40,48,64,80,88,96,104,112).contains(frame)&&captured.add(frame)){
                    try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("injected-fade-frame-"+frame+".png"));}
                    report.append("Captured actual terrain frame ").append(frame).append('\n');
                }}
                if(captured.size()==12){report.append("Captured full disappearance/restoration cycle\n");closing=true;mc.level.disconnect();mc.disconnect(new net.minecraft.client.gui.screens.TitleScreen());}
            }
        }catch(Throwable t){Files.writeString(Path.of("injected-fade-result.txt"),"FAILED stage="+stage+"\n"+report+"\n"+t);t.printStackTrace();done=true;mc.stop();}
    }
}
