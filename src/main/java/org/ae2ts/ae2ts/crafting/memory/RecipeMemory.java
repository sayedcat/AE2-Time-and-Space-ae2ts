package org.ae2ts.ae2ts.crafting.memory;

import appeng.api.networking.crafting.ICraftingService;
import appeng.api.stacks.AEItemKey;
import appeng.util.CraftingRecipeUtil;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** Static recipes keep their ingredient alternatives. A component-dependent result needs a verified grid. */
public final class RecipeMemory {
    public static final String TAG = "Ae2tsRecipeMemory";
    static final int LIMIT = 512;

    public record Route(RecipeHolder<CraftingRecipe> holder, ItemStack output, List<ItemStack> grid) {
        public boolean exact() { return !grid.isEmpty(); }

        public ItemStack[] patternInputs() {
            if (exact()) return grid.stream().map(ItemStack::copy).toArray(ItemStack[]::new);
            return CraftingRecipeUtil.ensure3by3CraftingMatrix(holder.value()).stream()
                    .map(i -> i.isEmpty() ? ItemStack.EMPTY : i.getItems()[0].copyWithCount(1))
                    .toArray(ItemStack[]::new);
        }
    }

    // Client stacks are selectors only. Only the server recipe can determine the actual output.
    private static Route resolve(Level level, ResourceLocation id, ItemStack selected, List<ItemStack> samples) {
        var raw = level.getRecipeManager().byKey(id).orElse(null);
        if (raw == null || !(raw.value() instanceof CraftingRecipe recipe) || !recipe.canCraftInDimensions(3, 3)) return null;
        var holder = new RecipeHolder<>(id, recipe);
        var output = recipe.getResultItem(level.registryAccess());
        if (samples.isEmpty()) {
            if (output.isEmpty() || !selected.isEmpty() && !ItemStack.matches(selected, output)) return null;
            return new Route(holder, output.copy(), List.of());
        }
        if (samples.size() != 9 || selected.isEmpty()) return null;
        var grid = samples.stream().map(s -> s.copyWithCount(1)).toList();
        var input = CraftingInput.of(3, 3, grid.stream().map(ItemStack::copy).toList());
        if (!recipe.matches(input, level)) return null;
        var actual = recipe.assemble(input, level.registryAccess());
        if (actual.isEmpty() || !ItemStack.matches(actual, selected)) return null;
        return new Route(holder, actual.copy(), grid);
    }

    private record Entry(CompoundTag data, Route route) {}

    // The terminal queries craftables on every broadcast. Decode and validate a grid
    // only when its saved list or the active datapack recipes have changed.
    private record Snapshot(ListTag saved, RecipeManager manager, List<Entry> entries) {}
    private static final Map<ServerPlayer, Snapshot> CACHE = new WeakHashMap<>();

    private static List<Entry> entries(ServerPlayer player) {
        List<Entry> result = new ArrayList<>();
        if (!(player.getPersistentData().get(TAG) instanceof ListTag saved)) return result;
        var manager = player.level().getRecipeManager();
        var previous = CACHE.get(player);
        if (previous != null && previous.manager == manager && previous.saved.equals(saved))
            return new ArrayList<>(previous.entries);
        for (var tag : saved) {
            if (result.size() == LIMIT) break;
            CompoundTag data;
            if (tag instanceof StringTag) {
                data = new CompoundTag(); // Old saves contain only recipe ids.
                data.putString("id", tag.getAsString());
            } else if (tag instanceof CompoundTag compound) {
                data = compound;
            } else continue;
            var id = ResourceLocation.tryParse(data.getString("id"));
            if (id == null) continue;
            var grid = data.getList("grid", Tag.TAG_COMPOUND).stream()
                    .map(t -> ItemStack.parseOptional(player.registryAccess(), (CompoundTag)t)).toList();
            var output = ItemStack.parseOptional(player.registryAccess(), data.getCompound("output"));
            var route = data.contains("grid") && (grid.size() != 9 || output.isEmpty()) ? null
                    : resolve(player.level(), id, output, grid);
            // Keep temporarily unavailable datapack entries when another memory is edited.
            result.add(new Entry(data, route));
        }
        CACHE.put(player, new Snapshot(saved.copy(), manager, List.copyOf(result)));
        return result;
    }

    private static void save(ServerPlayer player, List<Entry> entries) {
        var list = new ListTag();
        for (var entry : entries) list.add(entry.data());
        player.getPersistentData().put(TAG, list);
    }

    public static Map<AEItemKey, Route> prune(ServerPlayer player, ICraftingService service) {
        var entries = entries(player);
        boolean removed = entries.removeIf(e -> e.route() != null
                && !service.getCraftingFor(AEItemKey.of(e.route().output())).isEmpty());
        var routes = routes(entries);
        if (removed) {
            save(player, entries);
            MemoryNetwork.send(player, routes);
        }
        return routes;
    }

    public static void toggle(ServerPlayer player, ResourceLocation id) {
        toggle(player, id, ItemStack.EMPTY, List.of());
    }

    public static void toggle(ServerPlayer player, ResourceLocation id, ItemStack selected, List<ItemStack> samples) {
        Route route;
        try {
            route = resolve(player.level(), id, selected, samples);
        } catch (RuntimeException invalidSelection) {
            org.slf4j.LoggerFactory.getLogger("ae2ts.recipe_memory").debug("Cannot resolve selection {}", id, invalidSelection);
            return;
        }
        if (route == null) return;
        var entries = entries(player);
        boolean remove = entries.removeIf(e -> e.route() != null && e.route().holder().id().equals(id)
                && ItemStack.isSameItemSameComponents(e.route().output(), route.output()));
        if (!remove) {
            entries.removeIf(e -> e.route() != null && (ItemStack.isSameItemSameComponents(e.route().output(), route.output())
                    || route.exact() && !e.route().exact() && e.route().holder().id().equals(id)));
            if (entries.size() >= LIMIT) return;
            var data = new CompoundTag();
            data.putString("id", id.toString());
            if (route.exact()) {
                var grid = new ListTag();
                for (var item : route.grid()) grid.add(item.saveOptional(player.registryAccess()));
                data.put("grid", grid);
                data.put("output", route.output().save(player.registryAccess()));
                if (data.sizeInBytes() > 8192) return;
            }
            entries.add(new Entry(data, route));
        }
        save(player, entries);
    }

    public static Map<AEItemKey, Route> recipes(ServerPlayer player) {
        return routes(entries(player));
    }

    private static Map<AEItemKey, Route> routes(List<Entry> entries) {
        var result = new LinkedHashMap<AEItemKey, Route>();
        for (var entry : entries) {
            if (entry.route() != null) result.put(AEItemKey.of(entry.route().output()), entry.route());
        }
        return result;
    }

    private RecipeMemory() {}
}
