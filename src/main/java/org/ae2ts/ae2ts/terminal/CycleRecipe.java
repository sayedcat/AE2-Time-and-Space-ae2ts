package org.ae2ts.ae2ts.terminal;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.parts.encoding.EncodingMode;
import appeng.parts.encoding.PatternEncodingLogic;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.RecipeMatcher;

/** Resolve the server recipe once, then verify each proposed grid against it before touching the menu. */
record CycleRecipe(List<Ingredient> ingredients, Predicate<AEItemKey[]> check) {
    boolean accepts(AEItemKey[] keys) { return check.test(keys); }

    Set<AEItemKey> alternatives(AEItemKey current) {
        var options = new LinkedHashSet<AEItemKey>();
        options.add(current);
        var original = current.toStack();
        for (var ingredient : ingredients) {
            if (ingredient.isEmpty() || !ingredient.test(original)) continue;
            for (var item : ingredient.getItems()) {
                if (!item.isEmpty() && ingredient.test(item)) options.add(AEItemKey.of(item));
            }
        }
        return options;
    }

    static CycleRecipe resolve(Level level, PatternEncodingLogic logic, AEItemKey[] keys, long[] counts) {
        var recipes = level.getRecipeManager();
        var mode = logic.getMode();
        if (mode == EncodingMode.STONECUTTING) {
            if (keys[0] == null || logic.getStonecuttingRecipeId() == null) return null;
            var selected = recipes.byKey(logic.getStonecuttingRecipeId()).orElse(null);
            if (selected == null || !(selected.value() instanceof StonecutterRecipe recipe)) return null;
            return verified(level,recipe,keys,k -> new SingleRecipeInput(k[0].toStack()),null,1);
        }
        if (mode == EncodingMode.SMITHING_TABLE) {
            if (keys[0] == null || keys[1] == null || keys[2] == null) return null;
            Function<AEItemKey[],SmithingRecipeInput> layout = k ->
                    new SmithingRecipeInput(k[0].toStack(),k[1].toStack(),k[2].toStack());
            var match = recipes.getRecipeFor(RecipeType.SMITHING,layout.apply(keys),level).orElse(null);
            return match == null ? null : verified(level,match.value(),keys,layout,null,1);
        }
        if (mode == EncodingMode.CRAFTING) {
            var match = recipes.getRecipeFor(RecipeType.CRAFTING,grid(keys),level).orElse(null);
            if (match == null) return null;
            var recipe = verified(level,match.value(),keys,CycleRecipe::grid,null,1);
            if (recipe == null) return null;
            // An overlapping higher priority recipe must not take over after re-opening the draft.
            return new CycleRecipe(recipe.ingredients, next -> recipe.accepts(next)
                    && recipes.getRecipeFor(RecipeType.CRAFTING,grid(next),level)
                        .map(holder -> holder.id().equals(match.id())).orElse(false));
        }
        var outputs = logic.getEncodedOutputInv();
        var output = outputs.getStack(0);
        if (mode != EncodingMode.PROCESSING || output == null || !(output.what() instanceof AEItemKey)
                || output.amount() <= 0) return null;
        for (int i=1; i<outputs.size(); i++) if (outputs.getStack(i) != null) return null;
        return processing(level,keys,counts,output);
    }

    private static CraftingInput grid(AEItemKey[] keys) {
        var items = new ArrayList<ItemStack>(9);
        for (int i=0; i<9; i++) items.add(keys[i] == null ? ItemStack.EMPTY : keys[i].toStack());
        return CraftingInput.of(3,3,items);
    }

    private static <I extends RecipeInput> CycleRecipe verified(Level level, Recipe<I> recipe,
            AEItemKey[] keys, Function<AEItemKey[],I> layout, GenericStack output, long batches) {
        var input = layout.apply(keys);
        if (!recipe.matches(input,level)) return null;
        var expected = recipe.assemble(input,level.registryAccess());
        if (expected.isEmpty() || recipe.getIngredients().isEmpty()) return null;
        if (output != null && (!output.what().equals(AEItemKey.of(expected))
                || output.amount() % expected.getCount() != 0 || output.amount()/expected.getCount() != batches)) return null;
        return new CycleRecipe(recipe.getIngredients(), next -> {
            var changed = layout.apply(next);
            return recipe.matches(changed,level)
                    && ItemStack.matches(expected,recipe.assemble(changed,level.registryAccess()));
        });
    }

    private static CycleRecipe processing(Level level, AEItemKey[] keys, long[] counts, GenericStack output) {
        int first = -1, used = 0;
        for (int i=0; i<keys.length; i++) if (keys[i] != null) {
            if (first < 0) first = i;
            used++;
        }
        if (used == 0 || used > 9) return null;
        if (used == 1) {
            for (var type : List.<RecipeType<? extends Recipe<SingleRecipeInput>>>of(
                    RecipeType.SMELTING,RecipeType.BLASTING,RecipeType.SMOKING,RecipeType.CAMPFIRE_COOKING,
                    RecipeType.STONECUTTING)) {
                var single = singleInput(level,type,keys,first,counts[first],output);
                if (single != null) return single;
            }
        }
        // A processing draft does not retain its JEI recipe id. Try an intact 3x3 grid first.
        boolean uniform = true;
        for (int i=0; i<keys.length; i++)
            if (keys[i] != null && (i >= 9 || counts[i] != counts[first])) uniform = false;
        if (uniform) {
            var direct = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid(keys),level).orElse(null);
            if (direct != null) {
                var rule = verified(level,direct.value(),keys,CycleRecipe::grid,output,counts[first]);
                if (rule != null) return rule;
            }
        }
        // JEI may merge equal inputs. Reconstruct at most nine cells and keep a reverse
        // mapping so the displayed slot counts, order and batch multiplier never change.
        for (var holder : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            var recipe = holder.value();
            if (!(recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe)) continue;
            var result = recipe.getResultItem(level.registryAccess());
            if (result.isEmpty() || !output.what().equals(AEItemKey.of(result))
                    || output.amount()%result.getCount()!=0) continue;
            long batches = output.amount()/result.getCount();
            var layout = compactLayout(recipe,keys,counts,batches);
            if (layout == null) continue;
            var rule = verified(level,recipe,keys,layout,output,batches);
            if (rule != null) return rule;
        }
        return null;
    }

    private static <T extends Recipe<SingleRecipeInput>> CycleRecipe singleInput(Level level, RecipeType<T> type,
            AEItemKey[] keys, int slot, long batches, GenericStack output) {
        Function<AEItemKey[],SingleRecipeInput> layout = k -> new SingleRecipeInput(k[slot].toStack());
        for (var holder : level.getRecipeManager().getRecipesFor(type,layout.apply(keys),level)) {
            var rule = verified(level,holder.value(),keys,layout,output,batches);
            if (rule != null) return rule;
        }
        return null;
    }

    private static Function<AEItemKey[],CraftingInput> compactLayout(CraftingRecipe recipe,
            AEItemKey[] keys, long[] counts, long batches) {
        var cells = recipe.getIngredients();
        if (cells.isEmpty() || cells.size()>9) return null;
        var tests = cells.stream().filter(ingredient -> !ingredient.isEmpty()).toList();
        var inputs = new ArrayList<ItemStack>();
        var sources = new int[9];
        for (int i=0; i<keys.length; i++) {
            if (keys[i] == null) continue;
            if (counts[i]%batches!=0 || counts[i]/batches > tests.size()-inputs.size()) return null;
            for (int n=0; n<counts[i]/batches; n++) {
                sources[inputs.size()] = i;
                inputs.add(keys[i].toStack());
            }
        }
        var matches = RecipeMatcher.findMatches(inputs,tests);
        if (matches == null) return null;
        int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        int[] slots = new int[9];
        Arrays.fill(slots,-1);
        for (int i=0, test=0; i<cells.size(); i++) {
            if (cells.get(i).isEmpty()) continue;
            for (int j=0; j<matches.length; j++)
                if (matches[j]==test) slots[i/width*3+i%width] = sources[j];
            test++;
        }
        return changed -> {
            var mapped = new AEItemKey[9];
            for (int i=0; i<slots.length; i++) if (slots[i]>=0) mapped[i] = changed[slots[i]];
            return grid(mapped);
        };
    }
}
