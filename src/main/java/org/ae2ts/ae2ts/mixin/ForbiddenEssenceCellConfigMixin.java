package org.ae2ts.ae2ts.mixin;

import appeng.api.stacks.AEKeyType;
import appeng.items.contents.CellConfig;
import org.ae2ts.ae2ts.compat.faa.EssenceKeyType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import java.util.HashSet;
import java.util.Set;

@Mixin(value = CellConfig.class, remap = false)
public abstract class ForbiddenEssenceCellConfigMixin {
    @ModifyVariable(method = {
            "create(Ljava/util/Set;Lnet/minecraft/world/item/ItemStack;)Lappeng/util/ConfigInventory;",
            "create(Ljava/util/Set;Lnet/minecraft/world/item/ItemStack;I)Lappeng/util/ConfigInventory;"
    }, at = @At("HEAD"), argsOnly = true)
    private static Set<AEKeyType> allowEssencePartition(Set<AEKeyType> types) {
        if (!types.contains(AEKeyType.items())) return types;
        var expanded = new HashSet<>(types);
        expanded.add(EssenceKeyType.INSTANCE);
        return Set.copyOf(expanded);
    }
}
