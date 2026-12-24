package org.ae2ts.ae2ts.terminal;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.GAME)
public final class TerminalFlowLocatorHighlight {
    public static final long DURATION_NANOS=10_000_000_000L;
    private record Marker(ClientLevel level,TerminalFlowLocation target,String icon,AABB box,long started){}
    private static Marker marker;
    public static void receive(TerminalFlowLocatorNetwork.Update update){
        marker=null;var level=Minecraft.getInstance().level;
        if(level==null||update.side() < -1||update.side()>5)return;
        var target=new TerminalFlowLocation(update.dimension(),update.pos(),
                update.side()==-1?null:Direction.from3DDataValue(update.side()));
        if(target.matches(level,update.icon()))marker=new Marker(level,target,update.icon(),
                new AABB(update.pos()).inflate(.004),System.nanoTime());
    }
    public static boolean visibleAt(long elapsed){return elapsed>=0&&elapsed<DURATION_NANOS&&(elapsed/500_000_000L&1L)==0;}
    public static boolean visibleNow(){return marker!=null&&Minecraft.getInstance().level==marker.level()
            &&visibleAt(System.nanoTime()-marker.started());}
    public static net.minecraft.core.BlockPos highlightedPosition(){return marker==null?null:marker.target().pos();}
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        var current=marker;if(current==null)return;
        if(Minecraft.getInstance().level!=current.level()||System.nanoTime()-current.started()>=DURATION_NANOS
                ||!current.target().matches(current.level(),current.icon()))marker=null;
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        var current=marker;
        if(!visibleNow())return;
        var camera=event.getCamera().getPosition();var box=current.box();
        if(box.distanceToSqr(camera)>192*192||!event.getFrustum().isVisible(box))return;
        var buffers=Minecraft.getInstance().renderBuffers().bufferSource();
        LevelRenderer.renderLineBox(event.getPoseStack(),buffers.getBuffer(Outline.TYPE),
                box.minX-camera.x,box.minY-camera.y,box.minZ-camera.z,
                box.maxX-camera.x,box.maxY-camera.y,box.maxZ-camera.z,.18f,.85f,1f,1f);
        buffers.endBatch(Outline.TYPE);
    }
    private static final class Outline extends RenderType {
        private static final RenderType TYPE=create("ae2ts_terminal_flow_locator",DefaultVertexFormat.POSITION_COLOR_NORMAL,
                VertexFormat.Mode.LINES,1536,false,false,CompositeState.builder().setShaderState(RENDERTYPE_LINES_SHADER)
                        .setLineState(new LineStateShard(OptionalDouble.of(3))).setDepthTestState(NO_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).createCompositeState(false));
        private Outline(){super("ae2ts_locator_unused",DefaultVertexFormat.POSITION_COLOR_NORMAL,
                VertexFormat.Mode.LINES,1536,false,false,()->{},()->{});}
    }
    private TerminalFlowLocatorHighlight(){}
}
