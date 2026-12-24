package org.ae2ts.ae2ts.mixin;
import appeng.api.stacks.AEKey;
import org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=appeng.crafting.CraftingTreeNode.class,remap=false)
public abstract class DraconicInjectorTreeMixin {
    @ModifyVariable(method="<init>",at=@At("HEAD"),argsOnly=true)
    private static AEKey target(AEKey key){return InjectorPatternMatching.plain(key);}
}
