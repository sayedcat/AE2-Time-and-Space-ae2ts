package org.ae2ts.ae2ts.mixin;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
@Pseudo @Mixin(targets="mysticmods.roots.blockentity.GroveCrafterBlockEntity",remap=false)
public interface RootsGroveTimeAccess {
    @Accessor("storedItems") List<ItemStack> ae2ts$stored();
    @Invoker("revalidateRecipe") void ae2ts$revalidate();
}
