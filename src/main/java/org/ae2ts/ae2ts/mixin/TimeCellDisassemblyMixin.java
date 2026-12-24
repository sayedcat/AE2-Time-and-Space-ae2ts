package org.ae2ts.ae2ts.mixin;

import java.util.List;
import appeng.items.storage.BasicStorageCell;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.compat.TimeCellComponents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BasicStorageCell.class)
public abstract class TimeCellDisassemblyMixin {
    @WrapOperation(method="disassembleDrive",at=@At(value="INVOKE",target="Lappeng/recipes/game/StorageCellDisassemblyRecipe;getDisassemblyResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/Item;)Ljava/util/List;"))
    private List<ItemStack> ae2ts$refund(Level level,Item item,Operation<List<ItemStack>> original,ItemStack cell,Level ignored,Player player){
        return TimeCellComponents.disassembly(cell,original.call(level,item));
    }
}
