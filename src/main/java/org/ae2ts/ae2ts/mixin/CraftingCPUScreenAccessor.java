package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.me.crafting.CraftingCPUScreen;
import net.minecraft.client.gui.components.Button;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import java.util.List;
import appeng.menu.me.crafting.CraftingStatusEntry;

@Mixin(value = CraftingCPUScreen.class, remap = false)
public interface CraftingCPUScreenAccessor {
    @Accessor("suspend")
    Button ae2ts$getSuspendButton();
    @Invoker("getVisualEntries")
    List<CraftingStatusEntry> ae2ts$getVisualEntries();
}
