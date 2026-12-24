package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.compat.faa.TimeForgePedestal;
import org.spongepowered.asm.mixin.*;

@Pseudo
@Mixin(targets="com.stal111.forbidden_arcanus.common.block.entity.PedestalBlockEntity",remap=false)
public abstract class ForbiddenTimeForgePedestalMixin implements TimeForgePedestal {
    @Shadow private ItemStack stack;
    @Shadow protected abstract void markUpdated();
    @Override public void ae2ts$stageStack(ItemStack stack){this.stack=stack;}
    @Override public void ae2ts$commitStack(){markUpdated();}
}
