package org.ae2ts.ae2ts.compat;

import appeng.recipes.AERecipeTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public final class TimeCraftingEmbedding {
    public static boolean timeComponent(ItemStack stack){
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals("ae2ts")&&id.getPath().startsWith("time_storage_component_");
    }
    public static Block target(Level level,Block current,ItemStack held){
        if(!org.ae2ts.ae2ts.ServerConfig.timeComponentSubstitution())return null;
        if(!timeComponent(held))return null;
        var family=BuiltInRegistries.BLOCK.getKey(current);
        if(!java.util.Set.of("ae2","megacells","ae2omnicells").contains(family.getNamespace()))return null;
        String component=BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
        String omni=family.getPath().startsWith("complex_")?"complex_":family.getPath().startsWith("quantum_")?"quantum_":"omni_";
        for(var holder:level.getRecipeManager().getAllRecipesFor(AERecipeTypes.CRAFTING_UNIT_TRANSFORM)){
            var recipe=holder.value();var output=BuiltInRegistries.BLOCK.getKey(recipe.getUpgradedBlock());
            if(!output.getNamespace().equals(family.getNamespace()))continue;
            if(family.getNamespace().equals("ae2omnicells")&&!output.getPath().startsWith(omni))continue;
            if(component.equals(TimeComponentRecipes.replacement(BuiltInRegistries.ITEM.getKey(recipe.getUpgradeItem()).toString())))
                return recipe.getUpgradedBlock();
        }
        return null;
    }
    private TimeCraftingEmbedding(){}
}
