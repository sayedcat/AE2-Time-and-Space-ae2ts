package org.ae2ts.ae2ts.hollow;

import appeng.api.stacks.*;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import appeng.recipes.game.CraftingUnitTransformRecipe;
import appeng.recipes.game.StorageCellDisassemblyRecipe;
import appeng.core.definitions.AEBlocks;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.factory.FactoryRecipe;
import org.ae2ts.ae2ts.port.PortChemicals;
import org.ae2ts.ae2ts.port.PortRegistration;
import org.ae2ts.ae2ts.substance.TimeKey;

/** Keep old item path IDs intact. Fluid and chemical registries may use the same names as items. */
public final class MolecularResources {
    private static final boolean NEO_ECO = net.neoforged.fml.ModList.get().isLoaded("neoecoae");
    private static final String FLUID = "fluid/", CHEMICAL = "chemical/";
    private static final boolean CREATE = net.neoforged.fml.ModList.get().isLoaded("create");
    private static final Map<RecipeManager,Index> INDEX = new WeakHashMap<>();

    public static ResourceLocation id(AEKey key) {
        if (key instanceof AEItemKey) return key.getId();
        String prefix;
        if (key instanceof AEFluidKey fluid && fluid.equals(fluid.dropSecondary())) prefix = FLUID;
        else if (PortRegistration.MEK && PortChemicals.isChemical(key)) prefix = CHEMICAL;
        else return null;
        var name = key.getId();
        return ResourceLocation.fromNamespaceAndPath("ae2ts", prefix + name.getNamespace() + "/" + name.getPath());
    }

    public static AEKey key(ResourceLocation id) {
        if (id == null) return null;
        String path = id.getPath();
        if (id.getNamespace().equals("ae2ts") && (path.startsWith(FLUID) || path.startsWith(CHEMICAL))) {
            var parts = path.split("/", 3);
            if (parts.length != 3) return null;
            var name = ResourceLocation.tryBuild(parts[1], parts[2]);
            if (name == null) return null;
            if (path.startsWith(FLUID))
                return BuiltInRegistries.FLUID.getOptional(name).map(AEFluidKey::of).orElse(null);
            return PortRegistration.MEK ? MekMolecularRecipes.key(name) : null;
        }
        return BuiltInRegistries.ITEM.getOptional(id).map(AEItemKey::of).orElse(null);
    }

    public static List<MolecularRecipe> recipes(Level level, AEKey key) {
        if (level == null || level.isClientSide || key == null || id(key) == null) return List.of();
        var manager = level.getRecipeManager();
        var source = manager.getRecipes();
        var index = INDEX.get(manager);
        if (index == null || index.source != source) {
            index = new Index(level, source);
            INDEX.put(manager, index);
        }
        // Item path selection has always been by item ID, independent of durability or upgrades.
        return index.lookup(level, key instanceof AEItemKey item ? AEItemKey.of(item.getItem()) : key);
    }

    static GenericStack item(ItemStack stack) {
        if (stack.isEmpty()) throw new IllegalArgumentException("Missing item");
        return new GenericStack(AEItemKey.of(stack), stack.getCount());
    }

    static GenericStack fluid(FluidStack stack) {
        if (stack.isEmpty()) throw new IllegalArgumentException("Missing fluid");
        return new GenericStack(AEFluidKey.of(stack), stack.getAmount());
    }

    static GenericStack fluid(SizedFluidIngredient input) {
        // A tag may include both a source fluid and its flowing variant. Pick one valid source.
        var key = Arrays.stream(input.getFluids()).filter(input::test)
                .filter(s -> !s.isEmpty() && s.getFluid().isSource(s.getFluid().defaultFluidState()))
                .map(AEFluidKey::of).min(Comparator.comparing(AEKey::getId)).orElseThrow();
        return new GenericStack(key, input.amount());
    }

    /** One index per server recipe snapshot, shared by all controllers and all three resource kinds. */
    static final class Index {
        private final Collection<RecipeHolder<?>> source;
        private final Map<Item,List<RecipeHolder<?>>> deferred = new IdentityHashMap<>();
        private final Map<AEKey,List<MolecularRecipe>> paths = new HashMap<>();

        Index(Level level, Collection<RecipeHolder<?>> source) {
            this.source = source;
            for (var holder : source) {
                try {
                    index(level, holder);
                } catch (RuntimeException unsupported) {
                    // An unbound tag or a dynamic recipe cannot provide a complete batch.
                }
            }
            paths.replaceAll((key, options) -> sorted(options));
        }

        private void index(Level level, RecipeHolder<?> holder) {
            var recipe = holder.value();
            var id = holder.id();
            if (CREATE && CreateMolecularRecipes.index(this, holder, level)) return;
            if (PortRegistration.MEK && MekMolecularRecipes.index(this, holder)) return;
            if (NEO_ECO && CoolingRecipes.index(this, holder)) return;
            if (recipe instanceof FactoryRecipe f) {
                if (f.outputs().size() == 1) add(id, f.outputs().getFirst(), f.inputs());
            } else if (recipe instanceof HollowRecipe h) {
                if (h.outputs().size() == 1) add(id, h.outputs().getFirst(), h.inputs());
            } else if (recipe instanceof StorageCellDisassemblyRecipe cell) {
                add(id, new GenericStack(AEItemKey.of(cell.getStorageCell()), 1),
                        cell.getCellDisassemblyItems().stream().map(MolecularResources::item).toList());
            } else if (recipe instanceof CraftingUnitTransformRecipe upgrade) {
                add(id, item(new ItemStack(upgrade.getUpgradedBlock())), List.of(
                        item(AEBlocks.CRAFTING_UNIT.stack()), item(new ItemStack(upgrade.getUpgradeItem()))));
            } else if (MolecularRecipe.handles(recipe)) {
                // Replaying crafting grids is expensive. Only resolve those outputs actually queried.
                var out = recipe.getResultItem(level.registryAccess());
                if (!out.isEmpty()) deferred.computeIfAbsent(out.getItem(), k -> new ArrayList<>()).add(holder);
            } else {
                MachineMolecularRecipes.index(this, level, holder);
            }
        }

        private static List<MolecularRecipe> sorted(List<MolecularRecipe> paths) {
            paths.sort(Comparator.comparing(MolecularRecipe::id));
            return List.copyOf(paths);
        }

        List<MolecularRecipe> lookup(Level level, AEKey key) {
            if (key instanceof AEItemKey item) {
                var candidates = deferred.remove(item.getItem());
                if (candidates != null) {
                    var options = new ArrayList<>(paths.getOrDefault(key, List.of()));
                    for (var holder : candidates) {
                        try {
                            var inverse = MolecularRecipe.invert(level, holder);
                            if (inverse != null) options.add(inverse);
                        } catch (RuntimeException unsupported) {
                            // Never offer a partial list of ingredients.
                        }
                    }
                    paths.put(key, sorted(options));
                }
            }
            return paths.getOrDefault(key, List.of());
        }

        void add(ResourceLocation recipe, GenericStack target, List<GenericStack> inputs) {
            if (target == null || target.amount() <= 0 || target.amount() > MolecularUnweaver.MAX_RECIPE_INPUT) return;
            var key = target.what();
            var targetId = id(key);
            // The selection and stored order identify a target by registry name, not custom components.
            if (targetId == null || key instanceof AEItemKey item && !item.equals(AEItemKey.of(item.getItem()))) return;
            var parts = new LinkedHashMap<AEKey,Long>();
            for (var input : inputs) {
                if (input == null || input.amount() <= 0) return;
                if (input.what() == TimeKey.INSTANCE) continue;
                if (input.what() instanceof AEItemKey item && item.getItem() == net.minecraft.world.item.Items.BARRIER
                        && MolecularRecipe.placeholder(item.toStack())) return;
                var partId = id(input.what());
                if (partId == null || partId.equals(targetId)) return;
                parts.merge(input.what(), input.amount(), Math::addExact);
            }
            if (parts.isEmpty() || parts.size() > 64) return;
            var materials = parts.entrySet().stream().map(e -> new GenericStack(e.getKey(), e.getValue())).toList();
            paths.computeIfAbsent(key, k -> new ArrayList<>()).add(new MolecularRecipe(recipe, (int)target.amount(), materials));
        }
    }

    private static final class CoolingRecipes {
        static boolean index(Index index, RecipeHolder<?> holder) {
            if (!(holder.value() instanceof cn.dancingsnow.neoecoae.recipe.CoolingRecipe recipe)) return false;
            index.add(holder.id(), fluid(recipe.output()), List.of(fluid(recipe.input())));
            return true;
        }
    }

    private MolecularResources() {}
}
