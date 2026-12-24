package org.ae2ts.ae2ts.fiber;

import java.util.function.Function;
import appeng.items.parts.ColoredPartItem;
import appeng.parts.networking.CablePart;
import appeng.api.util.AEColor;
import net.minecraft.world.item.*;

public final class OpticalFiberItem<T extends CablePart & OpticalFiberPart> extends ColoredPartItem<T> {
    public OpticalFiberItem(Class<T> type, Function<ColoredPartItem<T>, T> factory, int capacity) {
        super(new Item.Properties(), type, factory, AEColor.TRANSPARENT);
    }
}
