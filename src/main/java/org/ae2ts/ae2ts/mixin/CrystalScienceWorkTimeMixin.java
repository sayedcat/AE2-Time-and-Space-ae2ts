package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets={
        "io.github.lounode.ae2cs.common.block.entity.CrystalPulverizerBlockEntity",
        "io.github.lounode.ae2cs.common.block.entity.CrystalAggregatorBlockEntity",
        "io.github.lounode.ae2cs.common.block.entity.CircuitEtcherBlockEntity",
        "io.github.lounode.ae2cs.common.block.entity.QuartzGrindstoneBlockEntity",
        "io.github.lounode.ae2cs.common.block.entity.EntropyVariationReactionChamberBlockEntity"},remap=false)
public abstract class CrystalScienceWorkTimeMixin {
    @WrapOperation(method="serverTick",at={
            @At(value="FIELD",target="Lio/github/lounode/ae2cs/common/block/entity/CrystalPulverizerBlockEntity;recipeProgress:I",opcode=181),
            @At(value="FIELD",target="Lio/github/lounode/ae2cs/common/block/entity/CrystalAggregatorBlockEntity;recipeProgress:I",opcode=181),
            @At(value="FIELD",target="Lio/github/lounode/ae2cs/common/block/entity/CircuitEtcherBlockEntity;recipeProgress:I",opcode=181),
            @At(value="FIELD",target="Lio/github/lounode/ae2cs/common/block/entity/QuartzGrindstoneBlockEntity;recipeProgress:I",opcode=181),
            @At(value="FIELD",target="Lio/github/lounode/ae2cs/common/block/entity/EntropyVariationReactionChamberBlockEntity;recipeProgress:I",opcode=181)},require=0)
    private void work(@Coerce Object owner,int progress,Operation<Void> original) {
        int before=OptionalWorkAdapters.number(owner,"recipeProgress",0);
        original.call(owner,progress);
        if(owner instanceof BlockEntity machine)OptionalWorkAdapters.crystalScience(machine,before,progress);
    }
}
