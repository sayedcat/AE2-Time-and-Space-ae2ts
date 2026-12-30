package org.ae2ts.ae2ts.block;

import Item.ModItem;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.ae2ts.ae2ts.lens.PrismSpectrum;
import org.ae2ts.ae2ts.lens.SpectrumNetwork;

/** The same two yellow-light exposures are used by the factory, status display and JEI. */
public final class LaserAssemblySequence {
    private static final int YELLOW = 1;
    private static final String STEP = "MechanicalChipLaserStep";

    public record Step(int color, int strength, int ticks) {
        public boolean matches(SpectrumNetwork.Combined light) {
            return light != null && light.color() == color && light.strength() == strength;
        }

        public String energy() {
            return PrismSpectrum.latticeEnergyJ(color, strength).stripTrailingZeros().toPlainString();
        }
    }

    public static final List<Step> STEPS = List.of(new Step(YELLOW, 4, 20), new Step(YELLOW, 4, 20));
    public static final int TOTAL_TICKS = STEPS.stream().mapToInt(Step::ticks).sum();

    static int stepIndex(ItemStack stack) {
        int index = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(STEP);
        return index >= 0 && index < STEPS.size() ? index : 0;
    }

    static ItemStack advance(ItemStack substrate, int index) {
        if (index + 1 == STEPS.size()) return ModItem.MECHANICAL_CHIP.toStack();
        var next = substrate.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, next, tag -> tag.putInt(STEP, index + 1));
        return next;
    }

    private LaserAssemblySequence() {}
}
