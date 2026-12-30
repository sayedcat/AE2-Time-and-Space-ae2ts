package org.ae2ts.ae2ts.mixin;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import net.minecraft.server.level.ServerLevel;
import org.ae2ts.ae2ts.crafting.amount.PlannerDelivery;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/** The same target API handles local batches and wireless pushes, including partial overflow. */
@Pseudo
@Mixin(targets = "com.moakiee.ae2lt.logic.provider.ProviderTarget", remap = false)
public abstract class PlannerLightningDeliveryMixin {
    @Inject(method = "pushCopies(Lnet/minecraft/server/level/ServerLevel;Lappeng/api/crafting/IPatternDetails;"
            + "[Lappeng/api/stacks/KeyCounter;ILcom/moakiee/ae2lt/logic/provider/PatternInputAcceptance;"
            + "Ljava/util/Set;Lappeng/api/networking/security/IActionSource;)Lcom/moakiee/ae2lt/logic/provider/PushResult;",
            at = @At("RETURN"), require = 0)
    private void ae2ts$delivery(ServerLevel level, IPatternDetails pattern, KeyCounter[] inputs, int copies,
                                @Coerce Object policy, Set<AEKey> keys, IActionSource source,
                                CallbackInfoReturnable<Object> cir) {
        PlannerDelivery.lightning(this, level, cir.getReturnValue());
    }
}
