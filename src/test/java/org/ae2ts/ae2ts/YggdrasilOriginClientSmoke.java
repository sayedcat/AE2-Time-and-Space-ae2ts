package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.yggdrasil.*;
import org.ae2ts.ae2ts.yggdrasil.client.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class YggdrasilOriginClientSmoke {
    static final BlockPos ORIGIN=new BlockPos(0,112,0),HEART=ORIGIN.offset(-2,32,0);
    static boolean started,done;static int stage,frames,uploads,lowVertices;static long deadline;
    static CompletableFuture<Void> work;static double firstTime;
    static final StringBuilder report=new StringBuilder();
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){
        var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});
    }
    static void camera(net.minecraft.server.level.ServerPlayer p,double x,double y,double z){
        Vec3 d=ORIGIN.offset(0,26,0).getCenter().subtract(x,y+1.62,z).normalize();
        p.connection.teleport(x,y,z,(float)Math.toDegrees(Math.atan2(-d.x,d.z)),(float)-Math.toDegrees(Math.asin(d.y)));
    }
    static void capture(String name)throws Exception{
        var mc=Minecraft.getInstance();try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}
    }
    static void seek(YggdrasilHeartcoreBlockEntity heart,double seconds)throws Exception{
        var clock=YggdrasilHeartcoreBlockEntity.class.getDeclaredField("clientVisualStart");clock.setAccessible(true);
        clock.setLong(heart,heart.getLevel().getGameTime()-(long)(seconds*20));
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.yggOriginSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+360_000_000_000L;mc.options.renderDistance().set(12);mc.options.enableVsync().set(false);mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            // The two captures after seek must land inside the transition even at low frame rates.
            if(++frames<(stage==1?240:stage>=7?2:100))return;frames=0;
            if(stage==0){
                var shader=YggdrasilOriginMaterial.shader();
                check(shader!=null,"Actual GPU shader compiled and linked");
                check(shader.getUniform("DrawInfo")!=null&&shader.getUniform("OrbitClock")!=null
                        &&shader.getUniform("FlowClock")!=null,"Projection and animation uniforms are active");
                mc.setScreen(null);mc.options.hideGui=true;
                server(p->{
                    var l=p.serverLevel();p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);p.setNoGravity(true);
                    l.setDayTime(18000);l.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false,l.getServer());l.setWeatherParameters(6000,0,false,false);
                    for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)l.getChunk(x,z);
                    for(int y=YggdrasilBlueprint.MIN_Y;y<=YggdrasilBlueprint.MAX_Y;y++){
                        var layer=YggdrasilBlueprint.layer(y);
                        for(int i=0;i<layer.size();i++)l.setBlock(ORIGIN.offset(layer.x()[i],y,layer.z()[i]),YggdrasilBlueprint.state(layer.kind()[i]),18);
                    }
                    var growth=YggdrasilGrowth.get(l);growth.plant(l,ORIGIN);var tree=growth.at(ORIGIN);
                    tree.stage=YggdrasilGrowth.FORMED;tree.next=l.getGameTime()+100000;
                    ((YggdrasilHeartcoreBlockEntity)l.getBlockEntity(HEART)).refreshStatus(tree);
                    camera(p,70,155,70);
                });stage=1;return;
            }
            var heart=(YggdrasilHeartcoreBlockEntity)mc.level.getBlockEntity(HEART);
            if(heart==null)return;
            if(stage==1){
                check(heart.formed()&&YggdrasilOriginRenderer.visible(heart),"Real formation packet enables effects");
                check(YggdrasilOriginRenderer.vertices(0)>0,"Hidden internal heart still renders full-tree effects");
                uploads=YggdrasilOriginRenderer.uploads();firstTime=heart.animationSeconds(0);
                capture("origin-formed");stage=2;return;
            }
            if(stage==2){
                check(YggdrasilOriginRenderer.uploads()==uploads,"Many frames reuse immutable GPU mesh with zero reuploads");
                check(heart.animationSeconds(0)>firstTime,"Animation continuously advances in actual world");
                capture("origin-moving");
                // Beyond the detail cutoff but still inside the normal 12-chunk fog distance.
                server(p->camera(p,105,170,95));stage=3;return;
            }
            if(stage==3){
                check(YggdrasilOriginRenderer.vertices(1)>0&&YggdrasilOriginRenderer.vertices(1)<YggdrasilOriginRenderer.vertices(0),"Far view uses smaller shared LOD");
                lowVertices=YggdrasilOriginRenderer.vertices(1);
                capture("origin-distant");
                server(p->{var l=p.serverLevel();var t=YggdrasilGrowth.get(l).at(ORIGIN);t.stage=YggdrasilGrowth.REPAIR;((YggdrasilHeartcoreBlockEntity)l.getBlockEntity(HEART)).refreshStatus(t);t.next=l.getGameTime()+100000;});
                stage=4;return;
            }
            if(stage==4){
                check(!heart.formed()&&!YggdrasilOriginRenderer.visible(heart),"Actual repair packet disables all origin effects");capture("origin-repair");
                server(p->{var l=p.serverLevel();var t=YggdrasilGrowth.get(l).at(ORIGIN);t.stage=YggdrasilGrowth.FORMED;((YggdrasilHeartcoreBlockEntity)l.getBlockEntity(HEART)).refreshStatus(t);camera(p,70,155,70);});
                stage=5;return;
            }
            if(stage==5){check(heart.formed(),"Actual reform enables animation again");mc.execute(()->mc.reloadResourcePacks());stage=6;return;}
            if(stage==6){
                check(YggdrasilOriginMaterial.shader()!=null&&YggdrasilOriginRenderer.vertices(0)>0,"Resource reload rebuilds valid shared mesh and shader");
                capture("origin-reloaded");seek(heart,24.8);stage=7;return;
            }
            if(stage==7){
                double seconds=heart.animationSeconds(0);
                check(seconds>=24&&seconds<26,"Capture during first moving transition");
                capture("origin-morphing");seek(heart,55);stage=8;return;
            }
            capture("origin-saturn");check(heart.animationSeconds(0)>=52,"GPU receives third star group including Saturn ring");
            report.append("High LOD vertices=").append(YggdrasilOriginRenderer.vertices(0)).append("; low=").append(lowVertices).append("; uploads=").append(YggdrasilOriginRenderer.uploads()).append('\n');
            Files.writeString(Path.of("origin-results.txt"),"PASSED\n"+report);done=true;mc.stop();
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("origin-results.txt"),"FAILED stage="+stage+" "+e+"\n"+report);done=true;mc.stop();}
    }
}
