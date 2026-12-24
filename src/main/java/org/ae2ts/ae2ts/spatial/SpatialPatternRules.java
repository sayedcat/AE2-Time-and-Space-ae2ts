package org.ae2ts.ae2ts.spatial;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.ids.AEComponents;
import appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern;
import net.minecraft.world.item.ItemStack;

public final class SpatialPatternRules {
    public static boolean accepts(ItemStack stack) {
        if (stack.isEmpty() || stack.has(AEComponents.ENCODED_PROCESSING_PATTERN)
                || !PatternDetailsHelper.isEncodedPattern(stack)) return false;
        return stack.has(AEComponents.ENCODED_CRAFTING_PATTERN)
                || stack.has(AEComponents.ENCODED_SMITHING_TABLE_PATTERN)
                || stack.has(AEComponents.ENCODED_STONECUTTING_PATTERN);
    }

    public static boolean supports(IPatternDetails details) {
        return details instanceof IMolecularAssemblerSupportedPattern && accepts(details.getDefinition().toStack());
    }

    private SpatialPatternRules() {}
}
