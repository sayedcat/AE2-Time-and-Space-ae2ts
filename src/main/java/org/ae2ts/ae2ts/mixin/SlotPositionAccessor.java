package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Slot.class)
public interface SlotPositionAccessor {
    @Mutable @Accessor("x") void ae2ts$setX(int x);
    @Mutable @Accessor("y") void ae2ts$setY(int y);
}
