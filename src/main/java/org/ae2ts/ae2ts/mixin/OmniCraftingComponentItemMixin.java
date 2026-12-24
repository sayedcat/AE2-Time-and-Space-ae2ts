package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.compat.CraftingComponentOrigins;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo @Mixin(targets="com.wintercogs.ae2omnicells.common.items.OmniCraftingBlockItem",remap=false)
public abstract class OmniCraftingComponentItemMixin {
    @Inject(method="use",at=@At("HEAD"),cancellable=true)
    private void ae2ts$receipt(Level level,Player player,InteractionHand hand,CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir){
        if(!appeng.util.InteractionUtil.isInAlternateUseMode(player))return;
        var stack=player.getItemInHand(hand);var receipt=CraftingComponentOrigins.receipt(stack,level.registryAccess());if(receipt.isEmpty())return;
        if(!level.isClientSide()){int count=stack.getCount();player.setItemInHand(hand,ItemStack.EMPTY);for(var item:receipt)player.getInventory().placeItemBackInInventory(item.copyWithCount(item.getCount()*count));}
        cir.setReturnValue(InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide()));
    }
}
