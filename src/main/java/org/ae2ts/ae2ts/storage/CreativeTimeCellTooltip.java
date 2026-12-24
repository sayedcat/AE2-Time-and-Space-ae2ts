package org.ae2ts.ae2ts.storage;

import appeng.util.ReadableNumberConverter;
import appeng.api.stacks.AmountFormat;
import java.text.NumberFormat;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/** Keeps the full B capacity: a GenericStack's long mB amount cannot represent it. */
public record CreativeTimeCellTooltip(long amountB) implements TooltipComponent {
    public String amountLabel() {
        return formatAmount(AmountFormat.SLOT);
    }

    public String formatAmount(AmountFormat format) {
        return switch (format) {
            case FULL -> NumberFormat.getIntegerInstance().format(amountB) + " B";
            case SLOT -> ReadableNumberConverter.format(amountB, 4);
            case SLOT_LARGE_FONT -> ReadableNumberConverter.format(amountB, 3);
        };
    }
}
