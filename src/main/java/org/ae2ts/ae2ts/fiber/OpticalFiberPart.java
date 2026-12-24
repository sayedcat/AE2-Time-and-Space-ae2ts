package org.ae2ts.ae2ts.fiber;

import appeng.items.parts.ColoredPartItem;
import appeng.parts.networking.*;
import appeng.api.util.AEColor;
import net.minecraft.world.entity.player.Player;

public interface OpticalFiberPart {
    int channelCapacity();

    final class Glass extends GlassCablePart implements OpticalFiberPart {
        public Glass(ColoredPartItem<?> item) { super(item); }
        public int channelCapacity() { return 4; }
        @Override public boolean changeColor(AEColor color, Player player) { return false; }
    }
    final class Covered extends CoveredCablePart implements OpticalFiberPart {
        public Covered(ColoredPartItem<?> item) { super(item); }
        public int channelCapacity() { return 4; }
        @Override public boolean changeColor(AEColor color, Player player) { return false; }
    }
    final class Smart extends SmartCablePart implements OpticalFiberPart {
        public Smart(ColoredPartItem<?> item) { super(item); }
        public int channelCapacity() { return 4; }
        @Override public boolean changeColor(AEColor color, Player player) { return false; }
    }
    final class Dense extends SmartDenseCablePart implements OpticalFiberPart {
        public Dense(ColoredPartItem<?> item) { super(item); }
        public int channelCapacity() { return 8; }
        @Override public boolean changeColor(AEColor color, Player player) { return false; }
    }
    final class DenseCovered extends CoveredDenseCablePart implements OpticalFiberPart {
        public DenseCovered(ColoredPartItem<?> item) { super(item); }
        public int channelCapacity() { return 8; }
        @Override public boolean changeColor(AEColor color, Player player) { return false; }
    }
}
