package org.ae2ts.ae2ts.mixin;
import appeng.api.stacks.*;
import org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=appeng.crafting.CraftingCalculation.class,remap=false)
public abstract class DraconicInjectorRequestMixin {
    @ModifyVariable(method="<init>",at=@At("HEAD"),argsOnly=true)
    private static GenericStack target(GenericStack stack){return InjectorPatternMatching.plain(stack);}
}
