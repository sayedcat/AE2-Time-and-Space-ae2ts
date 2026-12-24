package org.ae2ts.ae2ts.mixin;

import appeng.menu.AEBaseMenu;
import appeng.menu.implementations.MenuTypeBuilder;
import appeng.menu.locator.MenuHostLocator;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MenuTypeBuilder.class)
public abstract class TerminalPartitionClientLocatorMixin {
    @Inject(method="fromNetwork",at=@At("RETURN"))
    private void rememberLocator(int id,Inventory inv,RegistryFriendlyByteBuf data,CallbackInfoReturnable<AEBaseMenu> cir,@Local MenuHostLocator locator){
        cir.getReturnValue().setLocator(locator);
    }
}
