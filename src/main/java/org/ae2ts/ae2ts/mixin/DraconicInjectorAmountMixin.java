package org.ae2ts.ae2ts.mixin;
import appeng.api.stacks.AEKey;
import org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import appeng.api.stacks.KeyCounter;
import com.llamalad7.mixinextras.injector.wrapoperation.*;

@Mixin(value=appeng.menu.me.crafting.CraftAmountMenu.class,remap=false)
public abstract class DraconicInjectorAmountMixin {
    @ModifyVariable(method="setWhatToCraft",at=@At("HEAD"),argsOnly=true)
    private AEKey target(AEKey key){return InjectorPatternMatching.plain(key);}
    @WrapOperation(method="confirm",at=@At(value="INVOKE",target="Lappeng/api/stacks/KeyCounter;get(Lappeng/api/stacks/AEKey;)J"))
    private long stored(KeyCounter items,AEKey key,Operation<Long> original){
        if(!InjectorPatternMatching.injector(key))return original.call(items,key);
        long n=0;for(var entry:items)if(InjectorPatternMatching.same(key,entry.getKey())&&entry.getLongValue()>0){
            if(Long.MAX_VALUE-n<entry.getLongValue())return Long.MAX_VALUE;n+=entry.getLongValue();
        }return n;
    }
}
