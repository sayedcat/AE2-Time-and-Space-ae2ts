package org.ae2ts.ae2ts.mixin;
import appeng.api.stacks.*;
import appeng.crafting.pattern.AECraftingPattern;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=AECraftingPattern.class,remap=false)
public abstract class DraconicInjectorCraftingPatternMixin {
    @Inject(method="isItemValid",at=@At("HEAD"),cancellable=true)
    private void valid(int slot,AEItemKey key,Level level,CallbackInfoReturnable<Boolean> cir){
        var inputs=((AECraftingPattern)(Object)this).getSparseInputs();
        if(slot>=0&&slot<inputs.size()&&inputs.get(slot)!=null&&InjectorPatternMatching.same(key,inputs.get(slot).what()))cir.setReturnValue(true);
    }
}
