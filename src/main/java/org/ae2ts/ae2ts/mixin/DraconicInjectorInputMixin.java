package org.ae2ts.ae2ts.mixin;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEKey;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets={"appeng.crafting.pattern.AEProcessingPattern$Input","appeng.crafting.pattern.AECraftingPattern$Input"},remap=false)
public abstract class DraconicInjectorInputMixin {
    @Inject(method="isValid",at=@At("HEAD"),cancellable=true)
    private void valid(AEKey key,Level level,CallbackInfoReturnable<Boolean> cir){
        var possible=((IPatternDetails.IInput)this).getPossibleInputs();
        if(possible.length>0&&InjectorPatternMatching.same(key,possible[0].what()))cir.setReturnValue(true);
    }
}
