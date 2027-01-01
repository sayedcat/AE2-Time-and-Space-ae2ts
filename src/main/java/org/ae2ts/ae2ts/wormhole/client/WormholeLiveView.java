package org.ae2ts.ae2ts.wormhole.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL30;

/** One deferred world render per visible exit. No IP classes are linked in standalone games. */
final class WormholeLiveView {
    private static final class Api {
        final Constructor<?> builder;
        final Method world, initialized, nested, currentTarget, submit, setWorld, setPosition,
                setId, setDistance, setBobbing, setOverwrite, build;

        Api() throws ReflectiveOperationException {
            var core = "qouteall.imm_ptl.core.";
            var loader = Class.forName(core+"ClientWorldLoader");
            var gui = Class.forName(core+"render.GuiPortalRendering");
            var info = Class.forName(core+"render.context_management.WorldRenderInfo");
            var factory = Class.forName(info.getName()+"$Builder");
            builder = factory.getConstructor();
            initialized = loader.getMethod("getIsInitialized");
            world = loader.getMethod("getOptionalWorld",ResourceKey.class);
            nested = info.getMethod("isRendering");
            currentTarget = gui.getMethod("getRenderingFrameBuffer");
            submit = gui.getMethod("submitNextFrameRendering",info,RenderTarget.class);
            setWorld = factory.getMethod("setWorld",ClientLevel.class);
            setPosition = factory.getMethod("setCameraPos",Vec3.class);
            setDistance = factory.getMethod("setRenderDistance",int.class);
            setId = factory.getMethod("setDescription",UUID.class);
            setBobbing = factory.getMethod("setEnableViewBobbing",boolean.class);
            setOverwrite = factory.getMethod("setOverwriteCameraTransformation",boolean.class);
            build = factory.getMethod("build");
        }
    }

    private static final Map<GlobalPos,WormholeLiveView> views = new HashMap<>();
    private static Api api = connect();
    private static int frame, requested;

    private final UUID id = UUID.randomUUID();
    private final TextureTarget buffer;
    private final Matrix4f matrix = new Matrix4f();
    private int submitted = -1, completed = -1;
    private boolean ready;

    private static Api connect() {
        if (!ModList.get().isLoaded("immersive_portals_core")) return null;
        try {
            return new Api();
        } catch (ReflectiveOperationException | LinkageError ex) {
            disable(ex);
            return null;
        }
    }

    private static void disable(Throwable ex) {
        api = null;
        LogUtils.getLogger().warn("Live wormhole views unavailable, falling back to terrain snapshots",ex);
    }

    private WormholeLiveView(RenderTarget main) {
        buffer = new TextureTarget(main.width,main.height,true,Minecraft.ON_OSX);
        buffer.setFilterMode(GL30.GL_LINEAR);
        main.bindWrite(true);
    }

    static void prune(Set<GlobalPos> keep) {
        if (views.isEmpty()) return;
        int read = GL30.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int draw = GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        views.entrySet().removeIf(entry -> {
            if (keep.contains(entry.getKey())) return false;
            entry.getValue().buffer.destroyBuffers();
            return true;
        });
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,read);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,draw);
    }

    /** IP calls GameRenderer again for a submitted view. Record its actual camera projection
     * for next frame's reprojection and never schedule more renders from inside it. */
    static boolean nested(RenderLevelStageEvent event) {
        if (api == null) return false;
        try {
            var target = api.currentTarget.invoke(null);
            if (target == null) return (boolean)api.nested.invoke(null);
            if (event.getStage()==RenderLevelStageEvent.Stage.AFTER_LEVEL) {
                for (var entry : views.entrySet()) {
                    var live = entry.getValue();
                    if (live.buffer != target) continue;
                    var mc = Minecraft.getInstance();
                    if (mc.level==null || mc.level.dimension()!=entry.getKey().dimension()) break;
                    live.matrix.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
                    live.completed = live.submitted;
                    live.ready = mc.levelRenderer.isSectionCompiled(BlockPos.containing(event.getCamera().getPosition()));
                }
            }
            return true;
        } catch (ReflectiveOperationException | LinkageError ex) {
            disable(ex);
            return true;
        }
    }

    static void begin() {
        frame++;
        requested = 0;
    }

    /** Give the refracted rays and last frame's camera rotation a small guard band.
     * Leave the player's FOV, hand, and other mods' renders unchanged. */
    static void expandFov(ViewportEvent.ComputeFov event) {
        if (api == null || views.isEmpty() || !event.usedConfiguredFov()) return;
        try {
            Object target = api.currentTarget.invoke(null);
            if (target == null) return;
            for (var view : views.values()) {
                if (view.buffer != target) continue;
                double half = Math.toRadians(event.getFOV() * .5);
                if (half>0 && half<Math.PI*.5) event.setFOV(Math.toDegrees(Math.atan(1.24 * Math.tan(half))) * 2);
                break;
            }
        } catch (ReflectiveOperationException | LinkageError ex) {
            disable(ex);
        }
    }

    static ClientLevel level(GlobalPos exit) {
        if (api == null || exit == null) return null;
        try {
            if (!(boolean)api.initialized.invoke(null)) return null;
            var level = (ClientLevel)api.world.invoke(null,exit.dimension());
            return level!=null && level.hasChunkAt(exit.pos()) ? level : null;
        } catch (ReflectiveOperationException | LinkageError ex) {
            disable(ex);
            return null;
        }
    }

    static boolean bind(GlobalPos exit, Vec3 eye, ShaderInstance shader, boolean schedule) {
        if (api == null || exit == null) return false;
        var live = views.get(exit);
        var main = Minecraft.getInstance().getMainRenderTarget();
        if (schedule && requested < 2) {
            var level = level(exit);
            if (level == null || GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING)!=main.frameBufferId) return false;
            if (live == null || live.buffer.width != main.width || live.buffer.height != main.height) {
                if (live != null) live.buffer.destroyBuffers();
                if (views.size()>=2 && live==null) {
                    var old = views.entrySet().stream().filter(e -> e.getValue().submitted!=frame).findFirst().orElseThrow();
                    old.getValue().buffer.destroyBuffers();
                    views.remove(old.getKey());
                }
                live = new WormholeLiveView(main);
                views.put(exit,live);
            }
            if (live.submitted != frame) {
                try {
                    Object b = api.builder.newInstance();
                    api.setWorld.invoke(b,level);
                    api.setPosition.invoke(b,exit.pos().getCenter().add(eye));
                    api.setDistance.invoke(b,Math.min(4,Minecraft.getInstance().options.getEffectiveRenderDistance()));
                    api.setId.invoke(b,live.id);
                    api.setBobbing.invoke(b,false);
                    // Keep the main camera's yaw and pitch. IP defaults to an identity view.
                    api.setOverwrite.invoke(b,false);
                    // IP reuses the GUI target. Stale depth can hide the new floor and
                    // moving models. Only the previous color is sampled by our lens.
                    live.buffer.bindWrite(false);
                    RenderSystem.clear(GL30.GL_DEPTH_BUFFER_BIT,Minecraft.ON_OSX);
                    main.bindWrite(false);
                    api.submit.invoke(null,api.build.invoke(b),live.buffer);
                    live.submitted = frame;
                    requested++;
                } catch (ReflectiveOperationException | LinkageError ex) {
                    disable(ex);
                    return false;
                }
            }
        }
        if (live==null || !live.ready || frame-live.completed>1) return false;
        RenderSystem.setShaderTexture(4,live.buffer.getColorTextureId());
        shader.safeGetUniform("RemoteProjection").set(live.matrix);
        return true;
    }

}
