package org.ae2ts.ae2ts.mixin;

import java.util.List;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.compat.TimeCellComponents;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets="com.sts15.enderdrives.items.AbstractEnderDiskItem",remap=false)
public abstract class EnderTimeCellDisassemblyMixin {
    @WrapOperation(method="use",at=@At(value="INVOKE",target="Lappeng/recipes/game/StorageCellDisassemblyRecipe;getDisassemblyResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/Item;)Ljava/util/List;"))
    private List<ItemStack> ae2ts$refund(Level level,Item item,Operation<List<ItemStack>> original,Level ignored,Player player,InteractionHand hand){
        return TimeCellComponents.disassembly(player.getItemInHand(hand),original.call(level,item));
    }
}
