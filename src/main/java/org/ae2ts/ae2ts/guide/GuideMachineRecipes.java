package org.ae2ts.ae2ts.guide;

import guideme.compiler.tags.RecipeTypeMappingSupplier;
import guideme.document.block.*;
import guideme.document.LytSize;
import guideme.render.GuiAssets;
import net.minecraft.world.item.crafting.Ingredient;
import java.util.Arrays;
import org.ae2ts.ae2ts.machine.BatchRegistration;
import org.ae2ts.ae2ts.engraver.TimeEngraverRegistration;

/** Read real machine recipe inputs and counts; guide content never duplicates recipes. */
public final class GuideMachineRecipes implements RecipeTypeMappingSupplier {
    private static LytHBox row(LytBlock inputs, net.minecraft.world.item.ItemStack result){
        var row=new LytHBox();row.setGap(32);row.setAlignItems(AlignItems.CENTER);
        row.append(inputs);row.append(new LytGuiSprite(GuiAssets.ARROW,new LytSize(24,17)));
        row.append(new LytSlot(result));return row;
    }
    @Override public void collect(RecipeTypeMappings mappings){
        mappings.add(BatchRegistration.TYPE.get(),holder->{
            var recipe=holder.value();int columns=Math.min(3,recipe.inputs().size());
            var grid=new LytSlotGrid(columns,(recipe.inputs().size()+columns-1)/columns);grid.setRenderEmptySlots(false);
            for(int i=0;i<recipe.inputs().size();i++){
                var input=recipe.inputs().get(i);
                var counted=Ingredient.of(Arrays.stream(input.ingredient().getItems()).map(stack->stack.copyWithCount(input.count())));
                grid.setIngredient(i%columns,i/columns,counted);
            }
            return row(grid,recipe.result());
        });
        mappings.add(TimeEngraverRegistration.RECIPE_TYPE.get(),holder->{
            var recipe=holder.value();return row(new LytSlot(recipe.ingredient()),recipe.result());
        });
    }
}
