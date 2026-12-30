package org.ae2ts.ae2ts.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=appeng.menu.me.crafting.CraftAmountMenu.class,remap=false)
public class MemoryOrderOriginMixin {
 @Inject(method="open",at=@At("HEAD"))
 private static void origin(net.minecraft.server.level.ServerPlayer player,appeng.menu.locator.MenuHostLocator locator,appeng.api.stacks.AEKey key,int amount,CallbackInfo ci){org.ae2ts.ae2ts.crafting.memory.MemoryOrderAssist.capture(player);}
}
