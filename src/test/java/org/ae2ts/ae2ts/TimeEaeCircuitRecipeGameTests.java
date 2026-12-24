package org.ae2ts.ae2ts;

import Item.ModItem;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeEaeCircuitRecipeGameTests {
    @GameTest(template="empty", timeoutTicks=40)
    public static void optionalExtendedAeCircuitCutterRecipes(GameTestHelper h) {
        var manager=h.getLevel().getRecipeManager();
        var fixed=manager.byKey(ResourceLocation.parse("ae2ts:compat/extendedae/fixed_time_circuit"));
        var infused=manager.byKey(ResourceLocation.parse("ae2ts:compat/extendedae/time_infused_circuit"));
        boolean loaded=ModList.get().isLoaded("extendedae");
        h.assertTrue(fixed.isPresent()==loaded && infused.isPresent()==loaded,"Both circuit-cutter recipes follow ExtendedAE availability");
        if(loaded) {
            var result=infused.orElseThrow().value().getResultItem(h.getLevel().registryAccess());
            h.assertTrue(result.is(ModItem.TIME_INFUSED_CIRCUIT.get()) && result.getCount()==9,"Injected block cutter recipe outputs nine infused time circuits");
        }
        h.succeed();
    }
}
