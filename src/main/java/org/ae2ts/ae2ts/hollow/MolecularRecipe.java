package org.ae2ts.ae2ts.hollow;

import java.util.*;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.recipes.handlers.ChargerRecipe;
import appeng.recipes.handlers.InscriberProcessType;
import appeng.recipes.handlers.InscriberRecipe;
import appeng.recipes.transform.TransformRecipe;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.engraver.TimeEngravingRecipe;
import org.ae2ts.ae2ts.injector.TimeInjectionRecipe;
import org.ae2ts.ae2ts.machine.BatchRecipe;
import org.ae2ts.ae2ts.transform.TimeTransformRecipe;

/** A whole, single-output server recipe, inverted once. Never infer quantities from a JEI display stack. */
public record MolecularRecipe(ResourceLocation id, int required, List<GenericStack> materials) {
    public static List<MolecularRecipe> forItem(Level level, Item item) {
        return item == null ? List.of() : MolecularResources.recipes(level, AEItemKey.of(item));
    }

    static boolean handles(Recipe<?> recipe) {
        return recipe instanceof CraftingRecipe || recipe instanceof AbstractCookingRecipe
                || recipe instanceof StonecutterRecipe || recipe instanceof SmithingTransformRecipe
                || recipe instanceof BatchRecipe || recipe instanceof TimeEngravingRecipe
                || recipe instanceof TimeInjectionRecipe || recipe instanceof TransformRecipe
                || recipe instanceof TimeTransformRecipe || recipe instanceof ChargerRecipe
                || recipe instanceof InscriberRecipe;
    }

    static boolean placeholder(ItemStack stack) {
        return stack.is(Items.BARRIER) && stack.getHoverName().getString().startsWith("Empty Tag: ");
    }

    static ItemStack representative(Ingredient ingredient) {
        if (ingredient.isEmpty()) return ItemStack.EMPTY;
        // Some machines enumerate ingredients before tag binding. Refresh only a stale vanilla tag view,
        // without mutating the recipe or losing a custom ingredient's matching rules.
        if (!ingredient.isCustom() && Arrays.stream(ingredient.getItems()).anyMatch(MolecularRecipe::placeholder))
            ingredient = Ingredient.fromValues(Arrays.stream(ingredient.getValues()));
        // A tag represents one choice, not one refund per matching item.
        return Arrays.stream(ingredient.getItems()).filter(s -> !s.isEmpty() && !placeholder(s)).filter(ingredient::test)
                .min(Comparator.comparing(s -> BuiltInRegistries.ITEM.getKey(s.getItem())))
                .orElseThrow().copyWithCount(1);
    }

    static MolecularRecipe invert(Level level, RecipeHolder<?> holder) {
        Recipe<?> recipe = holder.value();
        var out = recipe.getResultItem(level.registryAccess());
        long required = out.getCount();
        var parts = new LinkedHashMap<AEItemKey, Long>();
        if (recipe instanceof BatchRecipe batch) {
            for (var part : batch.inputs()) add(parts, representative(part.ingredient()), part.count());
        } else if (recipe instanceof TransformRecipe transform) {
            for (var part : transform.getIngredients()) add(parts, representative(part), 1);
        } else if (recipe instanceof TimeTransformRecipe display) {
            if (required != 1) return null;
            add(parts, representative(display.ingredient()), 1);
        } else if (recipe instanceof CraftingRecipe craft) {
            if (craft.isSpecial()) return null;
            var stacks = craft.getIngredients().stream().map(MolecularRecipe::representative).toList();
            if (stacks.isEmpty() || stacks.size() > 64) return null;
            int width = craft instanceof ShapedRecipe shaped ? shaped.getWidth() : Math.min(3, stacks.size());
            int height = Math.ceilDiv(stacks.size(), width);
            var grid = new ArrayList<>(stacks);
            while (grid.size() < width * height) grid.add(ItemStack.EMPTY);
            var input = CraftingInput.of(width, height, grid);
            if (!craft.matches(input, level) || !ItemStack.matches(craft.assemble(input, level.registryAccess()), out))
                return null;
            var remainders = craft.getRemainingItems(input);
            for (int i = 0; i < input.size(); i++) {
                var stack = input.getItem(i);
                var left = remainders.get(i);
                // A returned tool is not an ingredient. Do not recreate a filled container from an empty one.
                if (!left.isEmpty()) {
                    if (!left.is(stack.getItem())) return null;
                    continue;
                }
                if (!stack.isEmpty()) add(parts, stack, 1);
            }
        } else if (recipe instanceof SmithingTransformRecipe smith) {
            var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            var json = Recipe.CODEC.encodeStart(ops, smith).getOrThrow().getAsJsonObject();
            for (String key : List.of("template", "base", "addition"))
                add(parts, representative(Ingredient.CODEC_NONEMPTY.parse(ops, json.get(key)).getOrThrow()), 1);
        } else if (recipe instanceof InscriberRecipe press) {
            add(parts, representative(press.getMiddleInput()), 1);
            if (press.getProcessType() == InscriberProcessType.PRESS) {
                if (!press.getTopOptional().isEmpty()) add(parts, representative(press.getTopOptional()), 1);
                if (!press.getBottomOptional().isEmpty()) add(parts, representative(press.getBottomOptional()), 1);
            }
        } else if (recipe instanceof ChargerRecipe charger) {
            add(parts, representative(charger.getIngredient()), 1);
        } else {
            if (recipe.getIngredients().size() != 1) return null;
            add(parts, representative(recipe.getIngredients().getFirst()), 1);
        }
        if (required <= 0 || required > MolecularUnweaver.MAX_RECIPE_INPUT || parts.isEmpty() || parts.size() > 64) return null;
        var outputs = new ArrayList<GenericStack>();
        for (var part : parts.entrySet()) {
            if (part.getValue() <= 0 || part.getKey().getItem() == out.getItem()) return null;
            outputs.add(new GenericStack(part.getKey(), part.getValue()));
        }
        return new MolecularRecipe(holder.id(), (int)required, List.copyOf(outputs));
    }

    private static void add(Map<AEItemKey, Long> parts, ItemStack stack, long amount) {
        if (stack.isEmpty()) throw new IllegalArgumentException("Missing ingredient");
        parts.merge(AEItemKey.of(stack), amount, Math::addExact);
    }
}
