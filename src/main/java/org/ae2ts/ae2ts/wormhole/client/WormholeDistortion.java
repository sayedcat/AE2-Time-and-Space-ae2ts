package org.ae2ts.ae2ts.wormhole.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.ae2ts.ae2ts.wormhole.WormholeData;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL30;

/** Bend the local scene once, before any of the remote views can enter the source image. */
final class WormholeDistortion {
    private static final float RADIUS = (float) WormholeData.RADIUS;
    private static final float RANGE = 5.0f;
    private static final int MAX_LENSES = 8;
    private static final float[] CENTERS = new float[MAX_LENSES * 3];
    private static ShaderInstance shader;
    private static TextureTarget scene;

    static void register(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.parse("ae2ts:wormhole_distortion"), DefaultVertexFormat.POSITION), loaded -> {
            shader = loaded;
            release();
        });
    }

    static void render(Minecraft mc, RenderLevelStageEvent event, Matrix4f projection) {
        if (shader == null) return;
        var camera = event.getCamera().getPosition();
        int count = 0;
        // Restrict the screen pass to the union of the projected lens volumes.
        float left = 1, right = -1, bottom = 1, top = -1;
        var corner = new Vector4f();
        for (var opening : WormholeClient.openings) {
            if (opening.at().dimension() != mc.level.dimension()) continue;
            var center = opening.at().pos().getCenter();
            var offset = center.subtract(camera);
            double d2 = offset.lengthSqr();
            if (d2 <= 1.08*1.08*RADIUS*RADIUS) continue;
            // Convert the shader's tangent-plane limit back to a world-space
            // bounding radius. Even up close it never encloses the eye.
            float reach = RANGE * RADIUS * (float) Math.sqrt(d2 / (d2 + (RANGE*RANGE-1) * RADIUS*RADIUS));
            if (!event.getFrustum().isVisible(new AABB(center, center).inflate(reach))) continue;
            float x = (float) offset.x, y = (float) offset.y, z = (float) offset.z;
            int index = 3 * count++;
            CENTERS[index] = x;
            CENTERS[index + 1] = y;
            CENTERS[index + 2] = z;
            for (int i = 0; i < 8; i++) {
                corner.set(x + ((i & 1) == 0 ? -reach : reach), y + ((i & 2) == 0 ? -reach : reach),
                        z + ((i & 4) == 0 ? -reach : reach), 1).mul(projection);
                if (corner.w <= 0.05f) {
                    left = bottom = -1;
                    right = top = 1;
                    break;
                }
                left = Math.min(left, corner.x / corner.w);
                right = Math.max(right, corner.x / corner.w);
                bottom = Math.min(bottom, corner.y / corner.w);
                top = Math.max(top, corner.y / corner.w);
            }
            if (count == MAX_LENSES) break;
        }
        if (count == 0 || left >= right || bottom >= top
                || !capture(mc.getMainRenderTarget(),count==1?left:-1,count==1?bottom:-1,
                        count==1?right:1,count==1?top:1)) return;
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, scene.getColorTextureId());
        RenderSystem.setShaderTexture(1, scene.getDepthTextureId());
        shader.safeGetUniform("ViewProjection").set(projection);
        shader.safeGetUniform("InverseViewProjection").set(new Matrix4f(projection).invert());
        shader.safeGetUniform("Centers").set(CENTERS);
        shader.safeGetUniform("LensCount").set(count);
        shader.safeGetUniform("LensSize").set(RADIUS, RANGE);
        // Only color changes. The sphere and its selection outline still use the original depth.
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        try {
            var quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            quad.addVertex(left, bottom, 0);
            quad.addVertex(right, bottom, 0);
            quad.addVertex(right, top, 0);
            quad.addVertex(left, top, 0);
            BufferUploader.drawWithShader(quad.buildOrThrow());
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
        }
    }

    private static boolean capture(RenderTarget main,float left,float bottom,float right,float top) {
        int w = main.width, h = main.height;
        if (!main.useDepth || w <= 0 || h <= 0 || w != main.viewWidth || h != main.viewHeight
                || GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING) != main.frameBufferId) return false;
        int read = GL30.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        try {
            if (scene == null || scene.width != w || scene.height != h || main.isStencilEnabled() != scene.isStencilEnabled()) {
                if (scene != null) scene.destroyBuffers();
                scene = new TextureTarget(w, h, true, Minecraft.ON_OSX);
                if (main.isStencilEnabled()) scene.enableStencil();
                scene.setFilterMode(GL30.GL_LINEAR);
            }
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, scene.frameBufferId);
            // The displacement is toward the optical axis. Include a border for
            // bilinear filtering and the two-pixel dispersion taps. Overlapping
            // fields can add displacements, so keep the full source for those.
            int x0=Math.max(0,(int)((left+1)*.5f*w)-4);
            int y0=Math.max(0,(int)((bottom+1)*.5f*h)-4);
            int x1=Math.min(w,(int)((right+1)*.5f*w)+5);
            int y1=Math.min(h,(int)((top+1)*.5f*h)+5);
            GlStateManager._glBlitFrameBuffer(x0, y0, x1, y1, x0, y0, x1, y1,
                    GL30.GL_COLOR_BUFFER_BIT | GL30.GL_DEPTH_BUFFER_BIT, GL30.GL_NEAREST);
            return true;
        } finally {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, main.frameBufferId);
        }
    }

    static void release() {
        if (scene == null) return;
        int read = GL30.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int draw = GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        scene.destroyBuffers();
        scene = null;
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
    }

    private WormholeDistortion() {}
}
