package org.ae2ts.ae2ts.mixin;

import appeng.menu.me.items.PatternEncodingTermMenu;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.compat.faa.TimeForgeAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=PatternEncodingTermMenu.class,remap=false)
public abstract class ForbiddenForgePatternEncodingMixin {
    @org.spongepowered.asm.mixin.Unique private java.util.List<appeng.api.stacks.GenericStack> ae2ts$preview;
    @org.spongepowered.asm.mixin.Unique private long ae2ts$previewTick;
    @Inject(method="broadcastChanges",at=@At("HEAD"))
    private void preview(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
        var menu=(PatternEncodingTermMenu)(Object)this;
        if(menu.getPlayer().level().isClientSide)return;
        var snapshot=new java.util.ArrayList<appeng.api.stacks.GenericStack>();
        for(var slot:menu.getProcessingInputSlots())snapshot.add(appeng.api.stacks.GenericStack.fromItemStack(slot.getItem()));
        for(var slot:menu.getProcessingOutputSlots())snapshot.add(appeng.api.stacks.GenericStack.fromItemStack(slot.getItem()));
        long now=menu.getPlayer().level().getGameTime();
        if(!snapshot.equals(ae2ts$preview)){ae2ts$preview=snapshot;ae2ts$previewTick=now;return;}
        // A JEI transfer writes slots through several packets; wait until the whole transfer settles.
        if(now-ae2ts$previewTick>=2)TimeForgeAccess.completeSlots(menu);
    }
    @Inject(method="encodeProcessingPattern",at=@At("RETURN"),cancellable=true)
    private void essences(CallbackInfoReturnable<ItemStack> cir){
        cir.setReturnValue(TimeForgeAccess.completePattern(((PatternEncodingTermMenu)(Object)this).getPlayer().level(),cir.getReturnValue()));
    }
}
