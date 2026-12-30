package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import org.ae2ts.ae2ts.entity.LargeDrop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Split only when Create's timer has elapsed, before the recipe rolls any products. */
@Pseudo
@Mixin(targets="com.simibubi.create.content.kinetics.fan.processing.FanProcessing", remap=false)
public abstract class LargeDropFanMixin {
    private static final String AE2TS_APPLY = "applyProcessing(Lnet/minecraft/world/entity/item/ItemEntity;Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;)Z";

    @Inject(method=AE2TS_APPLY, at=@At("HEAD"))
    private static void ae2ts$activeBatch(ItemEntity entity, @Coerce Object type, CallbackInfoReturnable<Boolean> cir) {
        ((LargeDrop)entity).ae2ts$fanProcessingTick();
    }

    @Inject(method=AE2TS_APPLY,
            at=@At(value="INVOKE", target="Lnet/minecraft/world/entity/item/ItemEntity;getItem()Lnet/minecraft/world/item/ItemStack;"),
            cancellable=true)
    private static void ae2ts$beforeRecipe(ItemEntity entity, @Coerce Object type, CallbackInfoReturnable<Boolean> cir) {
        if (!((LargeDrop)entity).ae2ts$separateInput()) {
            // The entity join was vetoed. Leave all inputs intact and retry on the next processing tick.
            entity.getPersistentData().getCompound("CreateData").getCompound("Processing").putInt("Time", 1);
            cir.setReturnValue(false);
        }
    }
}
