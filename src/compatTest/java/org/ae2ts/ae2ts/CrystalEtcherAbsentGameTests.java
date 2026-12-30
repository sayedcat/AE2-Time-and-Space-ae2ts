package org.ae2ts.ae2ts;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrystalEtcherAbsentGameTests {
    @GameTest(template = "empty")
    public static void optionalEtcherRecipeSkipsWithoutCrystalScience(GameTestHelper helper) {
        helper.assertFalse(ModList.get().isLoaded("ae2cs"), "Crystal Science is absent");
        var recipes = helper.getLevel().getRecipeManager();
        helper.assertTrue(recipes.byKey(ResourceLocation.parse(
                "ae2ts:compat/ae2cs/circuit_etcher/time_processor")).isEmpty(),
                "Etcher recipe skipped before resolving optional serializer");
        helper.assertTrue(recipes.byKey(ResourceLocation.parse(
                "ae2ts:compat/ae2cs/time_processor")).isEmpty(), "Aggregator recipe also remains optional");
        helper.assertTrue(recipes.byKey(ResourceLocation.parse(
                "ae2ts:inscriber/time_processor")).isPresent(), "Native processor recipe remains available");
        helper.succeed();
    }
}
