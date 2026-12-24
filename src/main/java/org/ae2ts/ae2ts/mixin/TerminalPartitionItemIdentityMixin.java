package org.ae2ts.ae2ts.mixin;

import appeng.menu.AEBaseMenu;
import appeng.menu.locator.ItemMenuHostLocator;
import appeng.menu.locator.MenuHostLocator;
import appeng.menu.me.common.MEStorageMenu;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AEBaseMenu.class)
public abstract class TerminalPartitionItemIdentityMixin {
    @Inject(method="setLocator",at=@At("HEAD"))
    private void terminalIdentity(MenuHostLocator locator,CallbackInfo ci){
        var menu=(AEBaseMenu)(Object)this;
        if(!(menu instanceof MEStorageMenu)||menu.isClientSide()||!(locator instanceof ItemMenuHostLocator item))return;
        var stack=item.locateItem(menu.getPlayer());if(stack.isEmpty())return;
        var data=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        if(!data.hasUUID("ae2ts:partition_terminal")){
            data.putUUID("ae2ts:partition_terminal",java.util.UUID.randomUUID());stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));menu.getPlayer().getInventory().setChanged();
        }
    }
}
