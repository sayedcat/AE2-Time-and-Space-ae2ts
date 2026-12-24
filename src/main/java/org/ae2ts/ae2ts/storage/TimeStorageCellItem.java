package org.ae2ts.ae2ts.storage;

import java.math.BigInteger;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import appeng.core.localization.Tooltips;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class TimeStorageCellItem extends Item {
    private final long capacityB;
    private final BigInteger capacityMilliBuckets;
    private final boolean creative;

    public TimeStorageCellItem(Properties properties, long capacityB) {
        this(properties,capacityB,false);
    }
    public TimeStorageCellItem(Properties properties, long capacityB, boolean creative) {
        super(properties);
        if (capacityB <= 0) throw new IllegalArgumentException("Nonpositive time cell capacity");
        this.capacityB = capacityB;
        this.capacityMilliBuckets = BigInteger.valueOf(capacityB).multiply(BigInteger.valueOf(1000));
        this.creative = creative;
    }
    public boolean creative() { return creative; }

    public long capacityB() { return capacityB; }
    public BigInteger capacityMilliBuckets() { return capacityMilliBuckets; }

    public long usedBytes(ItemStack stack) {
        if(creative)return capacityB;
        var amount = TimeStorageCellInventory.readAmount(stack, capacityMilliBuckets);
        return amount.add(BigInteger.valueOf(999)).divide(BigInteger.valueOf(1000)).longValueExact();
    }

    public static long tierCapacityB(String tier) {
        return switch (tier) {
            case "1k" -> 1024L;
            case "4k" -> 4096L;
            case "16k" -> 16384L;
            case "64k" -> 65536L;
            case "256k" -> 262144L;
            case "1m" -> 1048576L;
            case "4m" -> 4194304L;
            case "16m" -> 16777216L;
            case "64m" -> 67108864L;
            case "256m" -> 268435456L;
            case "long_max" -> Long.MAX_VALUE;
            default -> throw new IllegalArgumentException("Unknown time cell tier: " + tier);
        };
    }

    public static String formatB(BigInteger milliBuckets) {
        var parts = milliBuckets.divideAndRemainder(BigInteger.valueOf(1000));
        String whole = NumberFormat.getIntegerInstance(Locale.ROOT).format(parts[0]);
        return parts[1].signum() == 0 ? whole
                : whole + "." + String.format(Locale.ROOT, "%03d", parts[1].intValue()).replaceFirst("0+$", "");
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context,
            List<Component> lines, TooltipFlag flag) {
        if (creative) return;
        var amount = TimeStorageCellInventory.readAmount(stack, capacityMilliBuckets);
        lines.add(Tooltips.bytesUsed(usedBytes(stack), capacityB));
        lines.add(Tooltips.typesUsed(amount.signum() == 0 ? 0 : 1, 1));
    }

    @Override public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        return creative ? Optional.of(new CreativeTimeCellTooltip(capacityB)) : super.getTooltipImage(stack);
    }
}
