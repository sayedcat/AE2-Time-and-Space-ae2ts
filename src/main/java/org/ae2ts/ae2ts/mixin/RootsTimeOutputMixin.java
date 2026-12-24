package org.ae2ts.ae2ts.mixin;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.compat.magic.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Pseudo @Mixin(targets="mysticmods.roots.blockentity.template.BaseBlockEntity",remap=false)
public abstract class RootsTimeOutputMixin {
    @Inject(method="outputAdjacent(Ljava/util/List;)Ljava/util/List;",at=@At("HEAD"),cancellable=true)
    private void output(List<ItemStack> stacks,CallbackInfoReturnable<List<ItemStack>> ci){
        if((Object)this instanceof TimeMagicHost h&&RootsTimeAdapter.routing(h)){
            for(var s:stacks)TimeMagicNative.capture(h,s);ci.setReturnValue(List.of());
        }
    }
}
