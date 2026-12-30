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
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.engraver.TimeEngravingRecipe;
import org.ae2ts.ae2ts.factory.FactoryRecipe;
import org.ae2ts.ae2ts.injector.TimeInjectionRecipe;
import org.ae2ts.ae2ts.machine.BatchRecipe;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.transform.TimeTransformRecipe;

/** A whole, single-output server recipe, inverted once. Never infer quantities from a JEI display stack. */
public record MolecularRecipe(ResourceLocation id, int required, List<GenericStack> materials) {
    private static final Map<RecipeManager, Index> INDEX = new WeakHashMap<>();

    private record Index(Collection<RecipeHolder<?>> source, Map<Item, List<RecipeHolder<?>>> byItem,
                         Map<Item, List<MolecularRecipe>> resolved) {}

    public static List<MolecularRecipe> forItem(Level level, Item item) {
        if (level == null || level.isClientSide || item == null) return List.of();
        var manager = level.getRecipeManager();
        // RecipeManager replaces its immutable by-name map on reload, even for edits under the same ID.
        var source = manager.getRecipes();
        var index = INDEX.get(manager);
        if (index == null || index.source != source) {
            var items = new IdentityHashMap<Item, List<RecipeHolder<?>>>();
            for (var holder : source) {
                var recipe = holder.value();
                if (!(recipe instanceof CraftingRecipe || recipe instanceof AbstractCookingRecipe
                        || recipe instanceof StonecutterRecipe || recipe instanceof SmithingTransformRecipe
                        || recipe instanceof BatchRecipe || recipe instanceof FactoryRecipe || recipe instanceof HollowRecipe
                        || recipe instanceof TimeEngravingRecipe || recipe instanceof TimeInjectionRecipe
                        || recipe instanceof TransformRecipe || recipe instanceof TimeTransformRecipe
                        || recipe instanceof ChargerRecipe || recipe instanceof InscriberRecipe)) continue;
                try {
                    var out = recipe.getResultItem(level.registryAccess());
                    if (!out.isEmpty()) items.computeIfAbsent(out.getItem(), k -> new ArrayList<>()).add(holder);
                } catch (RuntimeException dynamic) {
                    // Some custom recipes cannot resolve a display result without a live machine.
                }
            }
            index = new Index(source, items, new IdentityHashMap<>());
            INDEX.put(manager, index);
        }
        var candidates = index.byItem.get(item);
        if (candidates == null) return List.of();
        return index.resolved.computeIfAbsent(item, k -> {
            var result = new ArrayList<MolecularRecipe>();
            for (var holder : candidates) {
                try {
                    var inverse = invert(level, holder);
                    if (inverse != null) result.add(inverse);
                } catch (RuntimeException unsupported) {
                    // Never offer a partial list of ingredients for a broken or dynamic recipe.
                }
            }
            result.sort(Comparator.comparing(MolecularRecipe::id));
            return List.copyOf(result);
        });
    }

    private static ItemStack representative(Ingredient ingredient) {
        if (ingredient.isEmpty()) return ItemStack.EMPTY;
        // A tag represents one choice, not one refund per matching item.
        return Arrays.stream(ingredient.getItems()).filter(s -> !s.isEmpty() && ingredient.test(s))
                .min(Comparator.comparing(s -> BuiltInRegistries.ITEM.getKey(s.getItem())))
                .orElseThrow().copyWithCount(1);
    }

    private static MolecularRecipe invert(Level level, RecipeHolder<?> holder) {
        Recipe<?> recipe = holder.value();
        var out = recipe.getResultItem(level.registryAccess());
        long required = out.getCount();
        var parts = new LinkedHashMap<AEItemKey, Long>();
        if (recipe instanceof BatchRecipe batch) {
            for (var part : batch.inputs()) add(parts, representative(part.ingredient()), part.count());
        } else if (recipe instanceof FactoryRecipe || recipe instanceof HollowRecipe) {
            var outputs = recipe instanceof FactoryRecipe f ? f.outputs() : ((HollowRecipe)recipe).outputs();
            if (outputs.size() != 1 || !(outputs.getFirst().what() instanceof AEItemKey)) return null;
            required = outputs.getFirst().amount();
            var inputs = recipe instanceof FactoryRecipe f ? f.inputs() : ((HollowRecipe)recipe).inputs();
            for (var input : inputs) {
                if (input.what() == TimeKey.INSTANCE) continue;
                if (!(input.what() instanceof AEItemKey key)) return null;
                parts.merge(key, input.amount(), Math::addExact);
            }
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
        if (required <= 0 || required > MolecularUnweaver.CAPACITY || parts.isEmpty() || parts.size() > 64) return null;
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
