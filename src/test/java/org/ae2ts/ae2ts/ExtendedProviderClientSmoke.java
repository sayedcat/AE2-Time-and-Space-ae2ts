package org.ae2ts.ae2ts;

import appeng.client.gui.style.StyleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.mixin.SlotPositionAccessor;

/** Opt-in client resource and mutable-slot check, excluded from the release jar. */
@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class ExtendedProviderClientSmoke {
    private static boolean done;

    @SubscribeEvent public static void frame(RenderFrameEvent.Post event) {
        if (done || !Boolean.getBoolean("ae2ts.extendedProviderSmoke")) return;
        var minecraft = Minecraft.getInstance();
        if (minecraft.getOverlay() != null || minecraft.screen == null) return;
        done = true;
        try {
            var style = StyleManager.loadStyleDoc("/screens/ae2ts/extended_conjugate_pattern_provider.json");
            if (style.getBackground().getSrcWidth() != 176 || style.getBackground().getSrcHeight() != 245
                    || !style.getText().containsKey("pattern_page")) throw new AssertionError("Invalid paged style");
            var marker = style.getSlots().get("ae2ts_MACHINE_MARKER");
            if (marker == null) throw new AssertionError("Missing machine marker position");
            var ordinaryStyle = StyleManager.loadStyleDoc("/screens/ae2ts/conjugate_pattern_provider.json");
            if (!ordinaryStyle.getSlots().containsKey("ae2ts_MACHINE_MARKER")) throw new AssertionError("Ordinary marker missing");
            try (var stream = minecraft.getResourceManager().open(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "ae2ts", "textures/gui/conjugate_machine_marker.png"));
                    var pixels = com.mojang.blaze3d.platform.NativeImage.read(stream)) {
                if (pixels.getWidth() != 32 || pixels.getHeight() != 32) throw new AssertionError("Invalid marker panel texture");
            }
            if (Component.translatable("gui.ae2ts.machine_marker").getString().equals("gui.ae2ts.machine_marker"))
                throw new AssertionError("Missing marker tooltip");
            var slot = new Slot(new SimpleContainer(1), 0, 8, 42);
            var position = (SlotPositionAccessor) slot;
            position.ae2ts$setX(-10000);
            position.ae2ts$setY(-10000);
            if (slot.x != -10000 || slot.y != -10000) throw new AssertionError("Page hiding failed");
            position.ae2ts$setX(152);
            position.ae2ts$setY(96);
            if (slot.x != 152 || slot.y != 96) throw new AssertionError("Page positioning failed");
            String key = "block.ae2ts.extended_conjugate_pattern_provider";
            if (Component.translatable(key).getString().equals(key)) throw new AssertionError("Missing title translation");
            try (var stream = minecraft.getResourceManager().open(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "ae2ts", "textures/gui/conjugate_provider_modes.png"));
                    var pixels = com.mojang.blaze3d.platform.NativeImage.read(stream)) {
                if (pixels.getWidth() != 32 || pixels.getHeight() != 16) throw new AssertionError("Invalid mode icons");
            }
            var bridge = new boolean[1];
            var modeButton = new org.ae2ts.ae2ts.provider.ConjugateProviderModeButton(() -> bridge[0], () -> bridge[0] = !bridge[0]);
            if (modeButton.isDisableClickSound() || !modeButton.isTooltipAreaVisible()) throw new AssertionError("Mode button has no sound or tooltip");
            var normalText = Component.translatable("gui.ae2ts.provider_mode.normal");
            var bridgeText = Component.translatable("gui.ae2ts.provider_mode.bridge");
            if (modeButton.getTooltipMessage().getFirst().getString().equals("gui.ae2ts.provider_mode.normal")
                    || !modeButton.getTooltipMessage().getFirst().equals(normalText)) throw new AssertionError("Normal mode label missing");
            modeButton.onPress();
            if (!bridge[0] || !modeButton.getTooltipMessage().getFirst().equals(bridgeText)) throw new AssertionError("Mode button does not switch");
            modeButton.onPress();
            if (bridge[0]) throw new AssertionError("Second click must return to normal");
            System.out.println("AE2TS_EXTENDED_PROVIDER_CLIENT_SMOKE_PASSED");
            java.nio.file.Files.writeString(java.nio.file.Path.of("smoke-result.txt"), "PASSED");
        } catch (Throwable error) {
            System.out.println("AE2TS_EXTENDED_PROVIDER_CLIENT_SMOKE_FAILED");
            error.printStackTrace();
            try {
                java.nio.file.Files.writeString(java.nio.file.Path.of("smoke-result.txt"), "FAILED: " + error);
            } catch (java.io.IOException ignored) { }
        } finally {
            minecraft.stop();
        }
    }
}
