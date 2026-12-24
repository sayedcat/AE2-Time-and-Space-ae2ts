package org.ae2ts.ae2ts.mixin;
import appeng.api.stacks.AEKey;
import org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=appeng.me.service.CraftingService.class,remap=false)
public abstract class DraconicInjectorCraftingServiceMixin {
    @ModifyVariable(method="getCraftingFor",at=@At("HEAD"),argsOnly=true)
    private AEKey target(AEKey key){return InjectorPatternMatching.plain(key);}
}
