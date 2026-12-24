package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.motherrock.LuxMotherRockRegistration;

/** Opt-in client check; excluded from the distributed mod. */
@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class LuxMotherRockClientSmoke {
    private static boolean done;

    @SubscribeEvent
    public static void frame(RenderFrameEvent.Post event) {
        if (done || !Boolean.getBoolean("ae2ts.luxSmoke")) return;
        var mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || mc.screen == null) return;
        done = true;
        try {
            for (int i = 0; i < LuxMotherRockRegistration.ALL.size(); i++) {
                var entry = LuxMotherRockRegistration.ALL.get(i);
                var block = entry.block().get();
                var state = block.defaultBlockState();
                var id = BuiltInRegistries.BLOCK.getKey(block);
                if (!(block instanceof org.ae2ts.ae2ts.motherrock.LuxMotherRockBlock)
                        || !state.isRandomlyTicking() || state.hasBlockEntity())
                    throw new AssertionError("Lux mother-rock growth properties missing " + id);
                if (!state.requiresCorrectToolForDrops()) throw new AssertionError("Tool requirement missing " + id);
                var model = mc.getBlockRenderer().getBlockModel(state);
                var item = mc.getItemRenderer().getModel(new ItemStack(entry.item().get()), null, null, 0);
                if (model == mc.getModelManager().getMissingModel() || item == mc.getModelManager().getMissingModel())
                    throw new AssertionError("Model missing " + id);
                for (var face : Direction.values()) {
                    String suffix = switch (face) {
                        case UP -> "top";
                        case DOWN -> "bottom";
                        default -> "side";
                    };
                    var quads = model.getQuads(state, face, RandomSource.create(1));
                    var expected = ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID,
                            "block/" + id.getPath() + "_" + suffix + (i < 3 ? "_placed" : ""));
                    if (quads.isEmpty() || !quads.getFirst().getSprite().contents().name().equals(expected))
                        throw new AssertionError("World texture mismatch " + id + " " + face);
                    if (quads.getFirst().getSprite().contents().getUniqueFrames().count() != (i < 3 ? 144 : 1))
                        throw new AssertionError("Atlas animation frames mismatch " + id);
                    var itemQuads = item.getQuads(null, face, RandomSource.create(1));
                    var staticId = ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID,
                            "block/" + id.getPath() + "_" + suffix);
                    if (itemQuads.isEmpty() || !itemQuads.getFirst().getSprite().contents().name().equals(staticId)
                            || itemQuads.getFirst().getSprite().contents().getUniqueFrames().count() != 1)
                        throw new AssertionError("Inventory must use static original face " + id);
                }
                String key = "block.ae2ts." + id.getPath();
                if (net.minecraft.network.chat.Component.translatable(key).getString().equals(key))
                    throw new AssertionError("Translation missing " + id);
            }
            Files.writeString(Path.of("lux-smoke-result.txt"), "PASSED");
            System.out.println("AE2TS_LUX_REGISTRY_WORLD_ANIMATION_STATIC_ITEMS_PASSED");
        } catch (Throwable error) {
            error.printStackTrace();
            try { Files.writeString(Path.of("lux-smoke-result.txt"), "FAILED: " + error); }
            catch (java.io.IOException ignored) { }
        } finally { mc.stop(); }
    }
}
