package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.entity.LargeDrop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** These Create handlers insert a copy into a machine and discard a still nonempty drop. */
@Pseudo
@Mixin(targets={
        "com.simibubi.create.content.kinetics.belt.BeltBlock",
        "com.simibubi.create.content.kinetics.crusher.CrushingWheelControllerBlockEntity",
        "com.simibubi.create.content.kinetics.millstone.MillstoneBlock",
        "com.simibubi.create.content.kinetics.saw.SawBlockEntity",
        "com.simibubi.create.content.processing.basin.BasinBlock",
        "com.simibubi.create.content.logistics.chute.AbstractChuteBlock",
        "com.simibubi.create.content.logistics.chute.ChuteBlockEntity",
        "com.simibubi.create.content.logistics.funnel.FunnelBlock",
        "com.simibubi.create.content.logistics.funnel.FunnelMovementBehaviour",
        "com.simibubi.create.content.equipment.sandPaper.SandPaperItem",
        "com.simibubi.create.foundation.recipe.RecipeApplier"
}, remap=false)
public abstract class LargeDropCreateIntakeMixin {
    @WrapOperation(method={"lambda$entityInside$0","updateEntityAfterFallOn","entityInside","succ"},
            at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;discard()V"),require=0)
    private static void ae2ts$takeEntity(Entity entity, Operation<Void> original) {
        if (entity instanceof ItemEntity item && ((LargeDrop)item).ae2ts$hasReserve()) {
            item.setItem(ItemStack.EMPTY);
        } else original.call(entity);
    }

    @WrapOperation(method={"intakeItem","updateEntityAfterFallOn","insertItem","findEntities",
            "lambda$updateEntityAfterFallOn$2","use","applyRecipeOn"},
            at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/item/ItemEntity;discard()V"),require=0)
    private static void ae2ts$takeItem(ItemEntity item, Operation<Void> original) {
        // Refill on the next item tick. Several machines call setItem(EMPTY) again after discard.
        if (((LargeDrop)item).ae2ts$hasReserve()) item.setItem(ItemStack.EMPTY);
        else original.call(item);
    }
}
