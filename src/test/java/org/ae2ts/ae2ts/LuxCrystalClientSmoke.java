package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.crystal.LuxCrystalGrowthRegistration;

/** Opt-in registry and resource loading check; excluded from the mod jar. */
@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class LuxCrystalClientSmoke {
    private static boolean done;

    @SubscribeEvent
    public static void frame(RenderFrameEvent.Post event) {
        if (done || !Boolean.getBoolean("ae2ts.luxCrystalSmoke")) return;
        var mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || mc.screen == null) return;
        done = true;
        try {
            for (int i = 0; i < LuxCrystalGrowthRegistration.ALL.size(); i++) {
                var entry = LuxCrystalGrowthRegistration.ALL.get(i);
                var block = entry.block().get();
                var id = BuiltInRegistries.BLOCK.getKey(block);
                var expected = ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID,
                        "block/" + id.getPath() + (i > 0 ? "_sheen" : ""));
                for (var direction : Direction.values()) {
                    for (boolean waterlogged : new boolean[]{false, true}) {
                        var state = block.defaultBlockState().setValue(AmethystClusterBlock.FACING, direction)
                                .setValue(AmethystClusterBlock.WATERLOGGED, waterlogged);
                        // World data-pack tags are checked in the packaged-resource verifier.
                        // They are not bound while this title-screen check runs.
                        if (state.isRandomlyTicking() || state.hasBlockEntity()
                                || !state.requiresCorrectToolForDrops())
                            throw new AssertionError("Unexpected block properties " + id);
                        var model = mc.getBlockRenderer().getBlockModel(state);
                        var quads = model.getQuads(state, null, RandomSource.create(1));
                        if (model == mc.getModelManager().getMissingModel() || quads.isEmpty())
                            throw new AssertionError("Missing placed model " + id + " " + direction);
                        for (var quad : quads) {
                            var sprite = quad.getSprite().contents();
                            if (!sprite.name().equals(expected) || sprite.getUniqueFrames().count() != (i > 0 ? 96 : 1))
                                throw new AssertionError("Wrong placed animation " + id);
                        }
                    }
                }
                var item = mc.getItemRenderer().getModel(new ItemStack(entry.item().get()), null, null, 0);
                var quads = item.getQuads(null, null, RandomSource.create(1));
                if (item == mc.getModelManager().getMissingModel() || quads.isEmpty())
                    throw new AssertionError("Missing inventory model " + id);
                for (var quad : quads) {
                    var sprite = quad.getSprite().contents();
                    if (!sprite.name().equals(expected) || sprite.getUniqueFrames().count() != (i > 0 ? 96 : 1))
                        throw new AssertionError("Wrong inventory animation " + id);
                }
                String key = "block.ae2ts." + id.getPath();
                if (net.minecraft.network.chat.Component.translatable(key).getString().equals(key))
                    throw new AssertionError("Missing translation " + id);
            }
            var crystalModel = mc.getItemRenderer().getModel(new ItemStack(Item.ModItem.LUX_CRYSTAL.get()), null, null, 0);
            var crystalQuads = crystalModel.getQuads(null, null, RandomSource.create(1));
            if (crystalModel == mc.getModelManager().getMissingModel() || crystalQuads.isEmpty()
                    || !crystalQuads.getFirst().getSprite().contents().name().equals(
                            ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "item/lux_crystal")))
                throw new AssertionError("Lux harvest item model missing");
            Files.writeString(Path.of("lux-crystal-smoke-result.txt"), "PASSED");
            System.out.println("AE2TS_LUX_CRYSTALS_REGISTRY_MODELS_ANIMATION_NO_GROWTH_PASSED");
        } catch (Throwable error) {
            error.printStackTrace();
            try { Files.writeString(Path.of("lux-crystal-smoke-result.txt"), "FAILED: " + error); }
            catch (java.io.IOException ignored) { }
        } finally { mc.stop(); }
    }
}
