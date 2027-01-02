package org.ae2ts.ae2ts.wormhole.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.io.IOException;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.ae2ts.ae2ts.block.client.SpatialShaderCompat;
import org.ae2ts.ae2ts.wormhole.WormholeData;
import org.ae2ts.ae2ts.wormhole.WormholeLens;
import org.ae2ts.ae2ts.wormhole.WormholeTravel;
import org.ae2ts.ae2ts.wormhole.WormholeView;
import org.joml.Matrix4f;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class WormholeRenderer {
    private static ShaderInstance shader;
    private static final Map<GlobalPos,WormholeTextures> textures=new HashMap<>();
    private static final double R=WormholeData.RADIUS;
    private static GlobalPos entering;
    private static Vec3 projectedEye;
    private static long previewUntil;

    @SubscribeEvent public static void remoteFov(ViewportEvent.ComputeFov e) {
        WormholeLiveView.expandFov(e);
    }

    @SubscribeEvent public static void register(RegisterShadersEvent e) throws IOException {
        WormholeDistortion.register(e);
        e.registerShader(new ShaderInstance(e.getResourceProvider(),ResourceLocation.parse("ae2ts:wormhole"),
                DefaultVertexFormat.POSITION),loaded->{shader=loaded; prune(Set.of());});
    }

    static void prune(Set<GlobalPos> keep) {
        if (WormholeClient.openings.isEmpty()) WormholeDistortion.release();
        WormholeLiveView.prune(keep);
        if (entering!=null && !keep.contains(entering)) entering=null;
        textures.entrySet().removeIf(entry->{
            if (keep.contains(entry.getKey())) return false;
            entry.getValue().close();
            return true;
        });
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (shader==null || (WormholeClient.openings.isEmpty() && WormholeClient.arriving==null)) return;
        if (e.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL
                && e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        // With a shader pack the world and depth can live in private framebuffers.
        // Keep the original sphere pass there. Otherwise wait for clouds, weather
        // and Fabulous transparency to resolve, before the hand and HUD are drawn.
        boolean external=SpatialShaderCompat.shaderPackActive();
        var stage=external?RenderLevelStageEvent.Stage.AFTER_PARTICLES:RenderLevelStageEvent.Stage.AFTER_LEVEL;
        if (e.getStage()!=stage || SpatialShaderCompat.shadowPass() || WormholeLiveView.nested(e)) return;
        var mc=Minecraft.getInstance();
        if (mc.level==null) return;
        var camera=e.getCamera().getPosition();
        var previous=RenderSystem.getShader();
        int atlas=RenderSystem.getShaderTexture(0), cells=RenderSystem.getShaderTexture(1), palette=RenderSystem.getShaderTexture(2);
        int surfaces=RenderSystem.getShaderTexture(3), live=RenderSystem.getShaderTexture(4);
        try {
            WormholeLiveView.begin();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.disableCull();
            RenderSystem.disableBlend();
            var projection=new Matrix4f(e.getProjectionMatrix()).mul(e.getModelViewMatrix());
            if (!external && WormholeClient.arriving==null) WormholeDistortion.render(mc,e,projection);
            RenderSystem.setShader(()->shader);
            shader.safeGetUniform("ViewProjection").set(projection);
            RenderSystem.setShaderTexture(0,InventoryMenu.BLOCK_ATLAS);
            var focus=WormholePicking.pick(mc);
            shader.safeGetUniform("Focus").set(-1f,-1f,-1f);
            shader.safeGetUniform("Phase").set((float)((System.nanoTime()%60_000_000_000L)*1.0471975512e-10));
            var arrival=WormholeClient.arriving;
            if (arrival!=null && mc.level.dimension()==arrival.dimension()) {
                var view=WormholeClient.views.get(arrival);
                if (view!=null) draw(Vec3.ZERO,view,2,camera.subtract(arrival.pos().getCenter()),false);
            }
            for (var m:WormholeClient.openings) {
                if (m.at().dimension()!=mc.level.dimension()) continue;
                Vec3 center=m.at().pos().getCenter();
                if (!e.getFrustum().isVisible(new AABB(center,center).inflate(R))) continue;
                Vec3 offset=center.subtract(camera);
                var view=m.to()==null?null:WormholeClient.views.get(m.to());
                if (focus!=null && focus.gate().equals(m) && focus.block()!=null) {
                    var p=focus.block().subtract(m.to().pos());
                    shader.safeGetUniform("Focus").set((float)p.getX()+16,(float)p.getY()+16,(float)p.getZ()+16);
                    var box=focus.bounds().move(-m.to().pos().getX()-.5,-m.to().pos().getY()-.5,-m.to().pos().getZ()-.5);
                    shader.safeGetUniform("FocusMin").set((float)box.minX,(float)box.minY,(float)box.minZ);
                    shader.safeGetUniform("FocusMax").set((float)box.maxX,(float)box.maxY,(float)box.maxZ);
                } else shader.safeGetUniform("Focus").set(-1f,-1f,-1f);
                if (offset.lengthSqr()<R*R) {
                    // The local camera can cross the surface a frame or two before the
                    // server moves the player. Bridge only that short interval, so a
                    // rejected transfer never leaves the player stuck in the preview.
                    if (view!=null && mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity()==mc.player) {
                        if (!m.to().equals(entering)) {
                            entering=m.to();
                            var before=mc.player.getEyePosition(0);
                            var through=WormholeTravel.crossing(before,camera,center);
                            projectedEye=through!=null?through:WormholeLens.camera(offset,mc.player.getLookAngle());
                            previewUntil=System.nanoTime()+550_000_000L;
                        }
                        if (System.nanoTime()<previewUntil) draw(Vec3.ZERO,view,3,projectedEye,!external);
                    }
                    continue;
                }
                if (entering!=null && entering.equals(m.to())) entering=null;
                var eye=WormholeLens.camera(offset,new Vec3(e.getCamera().getLookVector()));
                draw(offset,view,view==null?0:1,eye,!external && offset.lengthSqr()<=28*28);
            }
        } finally {
            RenderSystem.setShaderTexture(0,atlas);
            RenderSystem.setShaderTexture(1,cells);
            RenderSystem.setShaderTexture(2,palette);
            RenderSystem.setShaderTexture(3,surfaces);
            RenderSystem.setShaderTexture(4,live);
            RenderSystem.setShader(()->previous);
            RenderSystem.enableCull();
        }
    }

    private static void draw(Vec3 offset,WormholeView view,int mode,Vec3 eye,boolean schedule) {
        int sky=0x668ee4;
        if (view!=null) {
            var volume=textures.computeIfAbsent(view.at(),k->new WormholeTextures());
            sky=volume.bind(view);
            int fog=volume.fog();
            boolean nether=view.at().dimension()==net.minecraft.world.level.Level.NETHER;
            float kind=nether?-1:view.horizon().length>0?1:0;
            shader.safeGetUniform("Fog").set((fog>>16&255)/255f,(fog>>8&255)/255f,(fog&255)/255f,kind);
        }
        boolean live=view!=null && schedule && WormholeLiveView.bind(view.at(),eye,shader,offset.lengthSqr());
        shader.safeGetUniform("Live").set(live?1f:0f);
        shader.safeGetUniform("ExitEye").set((float)eye.x,(float)eye.y,(float)eye.z);
        shader.safeGetUniform("Center").set((float)offset.x,(float)offset.y,(float)offset.z);
        shader.safeGetUniform("Sky").set((sky>>16&255)/255f,(sky>>8&255)/255f,(sky&255)/255f,
                view==null?1:view.daylight()/15f);
        shader.safeGetUniform("Mode").set((float)mode);
        // Rasterize only the near faces of a tight volume. The fragment shader intersects
        // the actual sphere and writes its curved depth, so nearby blocks still occlude it.
        // When the near face touches the camera's clip plane, use a camera-centred
        // volume instead. The analytic sphere test still controls coverage and depth.
        Vec3 box=mode>=2 || Math.max(Math.abs(offset.x),Math.max(Math.abs(offset.y),Math.abs(offset.z)))<R+.15
                ? Vec3.ZERO:offset;
        float[] c={(float)box.x,(float)box.y,(float)box.z};
        boolean inside=Math.max(Math.abs(c[0]),Math.max(Math.abs(c[1]),Math.abs(c[2])))<=R;
        var b=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION);
        for (int axis=0;axis<3;axis++) for (int s=-1;s<=1;s+=2) {
            if (!inside && c[axis]*s>=-R) continue;
            for (int i=0;i<4;i++) {
                float[] v=c.clone();
                v[axis]+=s*R;
                v[(axis+1)%3]+=(i==0 || i==3)?-R:R;
                v[(axis+2)%3]+=i<2?-R:R;
                b.addVertex(v[0],v[1],v[2]);
            }
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
    }
    private WormholeRenderer() {}
}
