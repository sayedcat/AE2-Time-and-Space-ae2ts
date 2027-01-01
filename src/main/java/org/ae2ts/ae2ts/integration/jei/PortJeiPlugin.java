package org.ae2ts.ae2ts.integration.jei;

import appeng.api.stacks.*;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.ae2ts.ae2ts.port.*;

@JeiPlugin
public final class PortJeiPlugin implements IModPlugin, IGhostIngredientHandler<PortScreen> {
    @Override public ResourceLocation getPluginUid() { return ResourceLocation.parse("ae2ts:port_samples"); }

    @Override public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(PortScreen.class, this);
    }

    private static GenericStack convert(Object ingredient) {
        if (ingredient instanceof ItemStack item) return GenericStack.fromItemStack(item);
        if (ingredient instanceof FluidStack fluid && !fluid.isEmpty())
            return new GenericStack(AEFluidKey.of(fluid), fluid.getAmount());
        return PortRegistration.MEK ? PortChemicals.generic(ingredient) : null;
    }

    @Override public <I> List<Target<I>> getTargetsTyped(PortScreen screen, ITypedIngredient<I> ingredient, boolean start) {
        if (!screen.canConfigure()) return List.of();
        var sample = convert(ingredient.getIngredient());
        if (sample == null) return List.of();
        var targets = new ArrayList<Target<I>>();
        for (int i = 0; i < MEAssemblyEntity.PAGE_SIZE; i++) {
            int slot = i;
            targets.add(new Target<>() {
                @Override public Rect2i getArea() { return screen.configArea(slot); }
                @Override public void accept(I ignored) { screen.ghost(slot, sample); }
            });
        }
        return targets;
    }
    @Override public void onComplete() {}
}
