package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.dimension.portal.*;

/** Disposable world/render/Jade check, never included in the release jar. */
@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class TimeCollapsePortalClientSmoke {
    private static boolean started, prepared, done;
    private static final boolean[] captured = new boolean[3];
    private static long deadline;
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event) {
        if (!Boolean.getBoolean("ae2ts.portalSmoke") || done) return;
        var mc = Minecraft.getInstance();
        try {
            if (!started && mc.getOverlay() == null && mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen) {
                started = true;
                deadline = System.currentTimeMillis() + 180000;
                mc.createWorldOpenFlows().openWorld("PortalSmoke", mc::stop);
            }
            if (!started) return;
            if (mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen screen) {
                for (var child : screen.children()) {
                    if (child instanceof net.minecraft.client.gui.components.Button button
                            && button.getMessage().equals(net.minecraft.network.chat.Component.translatable("selectWorld.backupJoinSkipButton"))) {
                        button.onPress();
                        return;
                    }
                }
            }
            if (System.currentTimeMillis() > deadline) throw new AssertionError("Portal client test timed out");
            if (mc.level == null || mc.player == null || mc.getOverlay() != null) return;
            if (!prepared && mc.getSingleplayerServer() != null) {
                prepared = true;
                mc.setScreen(null);
                mc.options.hideGui = true;
                var id = mc.player.getUUID();
                mc.getSingleplayerServer().execute(() -> {
                    var server = mc.getSingleplayerServer();
                    var player = server.getPlayerList().getPlayer(id);
                    var level = server.overworld();
                    var center = new BlockPos(0,100,0);
                    for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++)
                        level.setBlockAndUpdate(center.offset(x,-4,z),appeng.core.definitions.AEBlocks.SKY_STONE_BLOCK.block().defaultBlockState());
                    level.removeBlock(center,false);
                    for (var offset : TimeCollapsePortalStructure.OFFSETS)
                        level.setBlockAndUpdate(center.offset(offset), TimeCollapsePortalStructure.expected(offset));
                    player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    player.getAbilities().flying = true; player.onUpdateAbilities();
                    player.teleportTo(level, 8.5,105,14.5,149,26);
                    var shot=org.ae2ts.ae2ts.equipment.gravity.GravitySlingshotRegistration.BLACK_HOLE.get().create(level);
                    shot.setOwner(player);shot.setPos(net.minecraft.world.phys.Vec3.atCenterOf(center).add(4,4,4));
                    shot.setDeltaMovement(-8,-8,-8);level.addFreshEntity(shot);

                });
            }
            if (!(mc.level.getBlockEntity(new BlockPos(0,100,0)) instanceof TimeCollapsePortalBlockEntity portal)) return;
            if (!(mc.getBlockEntityRenderDispatcher().getRenderer(portal) instanceof TimeCollapsePortalRenderer))
                throw new AssertionError("Field block renderer missing");
            if (!TimeCollapsePortalRegistration.BLOCK.get().getName().getString().equals("\u65f6\u95f4\u574d\u7f29\u7acb\u573a"))
                throw new AssertionError("Wrong Jade block title");
            if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ae2ts","time_collapse_portal")))
                throw new AssertionError("Field must not be an entity");
            int[] thresholds = {40,100,160};
            for (int i=0;i<3;i++) {
                if (captured[i] || portal.formationTicks()<thresholds[i]) continue;
                try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                    image.writeToFile(Path.of("portal-stage-"+thresholds[i]+".png"));
                }
                captured[i] = true;
            }
            if (captured[2] && portal.formationTicks()>=160) {
                try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                    image.writeToFile(Path.of("portal-ripples.png"));
                }
                var direction=net.minecraft.world.phys.Vec3.atCenterOf(portal.getBlockPos()).subtract(mc.player.getEyePosition()).normalize();
                mc.player.setYRot((float)Math.toDegrees(Math.atan2(-direction.x,direction.z)));
                mc.player.setXRot((float)-Math.toDegrees(Math.asin(direction.y)));
                var miss=net.minecraft.world.phys.BlockHitResult.miss(mc.player.getEyePosition().add(direction.scale(32)),net.minecraft.core.Direction.UP,portal.getBlockPos());
                snownee.jade.api.Accessor<?> selected=null;
                for(var callback:snownee.jade.impl.WailaClientRegistration.instance().rayTraceCallback.callbacks())
                    selected=callback.onRayTrace(miss,selected,null);
                if (!(selected instanceof snownee.jade.api.BlockAccessor block) || block.getBlockEntity()!=portal)
                    throw new AssertionError("Jade did not select the non-entity field");
                Files.writeString(Path.of("portal-client-result.txt"),"PASSED: block renderer, formation sync, Jade block title, non-entity registration, three rendered stages");
                System.out.println("AE2TS_PORTAL_CLIENT_PASSED"); done = true; mc.stop();
            }
        } catch (Throwable error) {
            error.printStackTrace();
            try { Files.writeString(Path.of("portal-client-result.txt"),"FAILED: "+error); } catch(Exception ignored) {}
            done=true; mc.stop();
        }
    }
}
