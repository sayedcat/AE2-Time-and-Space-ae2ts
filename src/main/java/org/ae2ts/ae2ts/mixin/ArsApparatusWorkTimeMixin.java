package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.vector.work.WorkTimeCollection;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="com.hollingsworth.arsnouveau.common.block.tile.EnchantingApparatusTile",remap=false)
public abstract class ArsApparatusWorkTimeMixin {
    @Shadow public boolean isCrafting;
    @Inject(method="tick",at=@At(value="FIELD",target="Lcom/hollingsworth/arsnouveau/common/block/tile/EnchantingApparatusTile;counter:I",opcode=181,ordinal=0,shift=At.Shift.AFTER),require=0)
    private void advance(CallbackInfo ci) {
        if(isCrafting)WorkTimeCollection.progressed((BlockEntity)(Object)this,1);
    }
}
