package org.ae2ts.ae2ts.mixin;

import appeng.menu.me.crafting.CraftingStatusEntry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.ae2ts.ae2ts.crafting.amount.ExactStatusEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=CraftingStatusEntry.class,remap=false)
public abstract class ExactStatusCodecMixin {
    @Inject(method="write",at=@At("HEAD"),cancellable=true)
    private static void writeExact(RegistryFriendlyByteBuf b,CraftingStatusEntry e,CallbackInfo ci){
        if(e instanceof ExactStatusEntry exact){exact.writeExact(b);ci.cancel();}
    }
    @Inject(method="read",at=@At("HEAD"),cancellable=true)
    private static void readExact(RegistryFriendlyByteBuf b,CallbackInfoReturnable<CraftingStatusEntry> cir){
        int i=b.readerIndex();long marker=b.readVarLong();
        if(marker==-1)cir.setReturnValue(ExactStatusEntry.readExact(b));else b.readerIndex(i);
    }
}
