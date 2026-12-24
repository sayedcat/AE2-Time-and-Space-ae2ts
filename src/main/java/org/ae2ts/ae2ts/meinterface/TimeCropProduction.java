package org.ae2ts.ae2ts.meinterface;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.stacks.AEItemKey;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.Vec3;
import org.ae2ts.ae2ts.substance.TimeKey;

public final class TimeCropProduction {
    private record Lease(Block crop, long until, boolean infinity) {}
    private final TimeTechInterfaceHost host;
    private final Map<BlockPos, Lease> leases = new HashMap<>();
    private long last = Long.MIN_VALUE;
    private int first;
    private static final Map<LootTable, LootTable> TABLES = new WeakHashMap<>();
    private static final Map<LootTable, LootTable> ENTITY_TABLES = new WeakHashMap<>();
    private static final Map<LootTable, LootTable> TREE_TABLES = new WeakHashMap<>();
    public TimeCropProduction(TimeTechInterfaceHost host) { this.host = host; }
    public void clear() { leases.clear(); last = Long.MIN_VALUE; }
    public void modeChanged() { leases.clear(); }

    private static IntegerProperty age(BlockState state) {
        for (var property : state.getProperties())
            if (property instanceof IntegerProperty value && (property.getName().equals("age") || property.getName().equals("growth"))) return value;
        return null;
    }
    public static boolean crop(BlockState state) {
        return TimeSaplingProducts.sapling(state)||state.getBlock() instanceof MushroomBlock
                ||state.getBlock() instanceof CropBlock || state.is(BlockTags.CROPS)
                || state.getBlock() instanceof NetherWartBlock || state.getBlock() instanceof CocoaBlock
                || state.getBlock() instanceof SweetBerryBushBlock || state.getBlock() instanceof StemBlock
                || state.getBlock() instanceof BushBlock && state.getBlock() instanceof BonemealableBlock && age(state) != null
                ||taggedPlant(state);
    }
    private static boolean taggedPlant(BlockState state){
        return state.getTags().anyMatch(tag->plantCategory(tag.location()))
                ||state.getBlock().asItem().builtInRegistryHolder().tags().anyMatch(tag->plantCategory(tag.location()));
    }
    private static boolean plantCategory(net.minecraft.resources.ResourceLocation id){
        if(!id.getNamespace().equals("c"))return false;
        for(var category:List.of("animal_food","animal_foods","crops","mushroom","mushrooms"))
            if(id.getPath().equals(category)||id.getPath().startsWith(category+"/"))return true;
        return false;
    }
    public void tick() {
        var rate = TimeInterfaceProductionRate.forHost(host);
        if (!(host.getBlockEntity().getLevel() instanceof ServerLevel level) || rate == null) return;
        long now = level.getGameTime();
        if (now == last) return;
        last = now;
        leases.entrySet().removeIf(e -> e.getValue().until() <= now || !level.hasChunkAt(e.getKey())
                || !level.getBlockState(e.getKey()).is(e.getValue().crop()));
        if (!host.getMainNode().isActive()) { leases.clear(); return; }
        var grid = host.getMainNode().getGrid();
        if (grid == null) return;
        var inventory = grid.getStorageService().getInventory();
        var source = host.timeLogic().source();
        var directions = host instanceof TimeTechInterfacePart part ? new Direction[]{part.getSide()}
                : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
        for (int i = 0; i < directions.length; i++) {
            var pos = host.getBlockEntity().getBlockPos().relative(directions[(first + i) % directions.length]);
            if (!level.hasChunkAt(pos)) continue;
            var state = level.getBlockState(pos);
            if (!crop(state)) continue;
            var recipe=InterfaceProductionRecipes.find(host,"crop",state);
            if(!InterfaceProductionRecipes.due(recipe,now))continue;
            var products = recipe.products(products(level, pos, state));
            if (host.infinityMode()) {
                if (TimeInfinityOreProduction.replenish(host, products))
                    leases.put(pos.immutable(), new Lease(state.getBlock(), now + recipe.interval(), true));
                continue;
            }
            var buffer = host.getReturnInventory();
            if (products.isEmpty() || !buffer.canReceiveBatch(products, recipe.amount())
                    || inventory.extract(TimeKey.INSTANCE, recipe.timeMb(), Actionable.SIMULATE, source) != recipe.timeMb()) continue;
            long paid = inventory.extract(TimeKey.INSTANCE, recipe.timeMb(), Actionable.MODULATE, source);
            if (paid != recipe.timeMb()) {
                if (paid > 0) {
                    long refund = inventory.insert(TimeKey.INSTANCE, paid, Actionable.MODULATE, source);
                    buffer.receive(TimeKey.INSTANCE, paid-refund, n -> n);
                }
                continue;
            }
            for (var key : products) buffer.receive(key, recipe.amount(), n -> n);
            leases.put(pos.immutable(), new Lease(state.getBlock(), now + recipe.interval(), false));
        }
        first = (first + 1) % directions.length;
    }
    public static boolean frozen(Level level, BlockPos pos) {
        if (level.isClientSide() || !crop(level.getBlockState(pos))) return false;
        for (var direction : Direction.values()) {
            var source = pos.relative(direction);
            if (!level.hasChunkAt(source)) continue;
            var be = level.getBlockEntity(source);
            if (direction.getAxis().isHorizontal() && be instanceof TimeTechInterfaceBlockEntity host
                    && host.cropProduction().hasLease(level, pos)) return true;
            if (be instanceof appeng.api.parts.IPartHost cable
                    && cable.getPart(direction.getOpposite()) instanceof TimeTechInterfacePart part
                    && part.adjacentPort().target().equals(pos)) {
                // Native growth may tick before the grid on a payment boundary.
                // The shared tick guard prevents charging twice in that game tick.
                part.cropProduction().tick();
                if (part.cropProduction().hasLease(level, pos)) return true;
            }
        }
        return false;
    }
    private boolean hasLease(Level level, BlockPos pos) {
        var lease = leases.get(pos);
        return TimeInterfaceProductionRate.forHost(host) != null && host.getMainNode().isActive()
                && InterfaceProductionRecipes.find(host,"crop",level.getBlockState(pos)) != null
                && lease != null && lease.until() > level.getGameTime() && level.getBlockState(pos).is(lease.crop())
                && lease.infinity() == host.infinityMode()
                && (!lease.infinity() || TimeInfinityOreProduction.eligible(host));
    }
    public static boolean blocksGrowth(Level level, BlockPos pos, BlockState next) {
        if (level.isClientSide() || !crop(next)) return false;
        var old = level.getBlockState(pos);
        var age = age(old);
        return old.is(next.getBlock()) && age != null && next.getValue(age) > old.getValue(age) && frozen(level, pos);
    }
    public static List<AEItemKey> products(ServerLevel level, BlockPos pos, BlockState state) {
        if (!crop(state)) return List.of();
        if(TimeSaplingProducts.sapling(state))return TimeSaplingProducts.products(level,pos,state);
        var mystical = MysticalCropProducts.products(state.getBlock());
        if (mystical != null) return mystical;
        return lootProducts(level,pos,state,false);
    }
    static List<AEItemKey> lootProducts(ServerLevel level,BlockPos pos,BlockState state,boolean tree){
        try {
            var mature = state;
            var age = age(state);
            if (age != null) mature = state.setValue(age, Collections.max(age.getPossibleValues()));
            var expanded = expandedTable(level, state.getBlock().getLootTable(),false,tree);
            var params = new LootParams.Builder(level).withParameter(LootContextParams.BLOCK_STATE, mature)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                    .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                    .withOptionalParameter(LootContextParams.BLOCK_ENTITY, level.getBlockEntity(pos)).create(LootContextParamSets.BLOCK);
            var result = new LinkedHashSet<AEItemKey>();
            expanded.getRandomItemsRaw(params, stack -> { if (!stack.isEmpty()) result.add(AEItemKey.of(stack)); });
            // Stems grow a separate fruit; their own mature loot only contains seeds.
            if (state.is(Blocks.MELON_STEM)) result.add(AEItemKey.of(net.minecraft.world.item.Items.MELON_SLICE));
            if (state.is(Blocks.PUMPKIN_STEM)) result.add(AEItemKey.of(net.minecraft.world.item.Items.PUMPKIN));
            return List.copyOf(result);
        } catch (RuntimeException unsupported) {
            com.mojang.logging.LogUtils.getLogger().debug("Cannot enumerate crop loot for {}", state, unsupported);
            // Unknown custom loot codecs cannot justify charging or freezing the plant.
            return List.of();
        }
    }
    /** Returns a cached table with conditional/weighted branches opened so a
     * production preview can include every possible product. */
    static LootTable expandedTable(ServerLevel level, net.minecraft.resources.ResourceKey<LootTable> key) {
        return expandedTable(level, key, false);
    }
    static LootTable expandedEntityTable(ServerLevel level, net.minecraft.resources.ResourceKey<LootTable> key) {
        return expandedTable(level, key, true);
    }
    private static LootTable expandedTable(ServerLevel level, net.minecraft.resources.ResourceKey<LootTable> key, boolean entity) {
        return expandedTable(level,key,entity,false);
    }
    private static LootTable expandedTable(ServerLevel level, net.minecraft.resources.ResourceKey<LootTable> key, boolean entity,boolean tree) {
        var cache = tree?TREE_TABLES:entity ? ENTITY_TABLES : TABLES;
        var table = level.getServer().reloadableRegistries().getLootTable(key);
        var expanded = cache.get(table);
        if (expanded != null) return expanded;
        var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var json = LootTable.DIRECT_CODEC.encodeStart(ops, table).getOrThrow();
        expand(json, level, new HashSet<>(), 0);
        if(tree)openTreeChances(json);
        if (entity) openEntityConditions(json); // Include conditions inside expanded nested tables as well.
        expanded = LootTable.DIRECT_CODEC.parse(ops, json).getOrThrow();
        cache.put(table, expanded);
        return expanded;
    }
    private static void openTreeChances(JsonElement json){
        if(json.isJsonArray()){for(var e:json.getAsJsonArray())openTreeChances(e);return;}
        if(!json.isJsonObject())return;
        var o=json.getAsJsonObject();
        if(o.has("condition")&&o.get("condition").getAsString().equals("minecraft:table_bonus")){
            var chances=o.getAsJsonArray("chances");
            for(int i=0;i<chances.size();i++)if(chances.get(i).getAsDouble()>0)chances.set(i,new JsonPrimitive(1));
        }
        for(var e:o.entrySet())openTreeChances(e.getValue());
    }
    /** Player-only and rare loot are possible products even without killing a player target.
     * Keep variant predicates, so e.g. a sheep's wool still respects its actual colour. */
    private static void openEntityConditions(JsonElement element) {
        if (element.isJsonArray()) { for (var e : element.getAsJsonArray()) openEntityConditions(e); return; }
        if (!element.isJsonObject()) return;
        var object = element.getAsJsonObject();
        if (object.has("condition") && Set.of("minecraft:killed_by_player", "minecraft:random_chance_with_enchanted_bonus")
                .contains(object.get("condition").getAsString())) {
            object.entrySet().clear();
            object.addProperty("condition", "minecraft:random_chance");
            object.addProperty("chance", 1);
        }
        for (var e : object.entrySet()) openEntityConditions(e.getValue());
    }
    private static void expand(JsonElement element, ServerLevel level, Set<String> visiting, int depth) {
        if (depth > 32) throw new IllegalArgumentException("Recursive crop loot");
        if (element.isJsonArray()) { for (var child : element.getAsJsonArray()) expand(child, level, visiting, depth+1); return; }
        if (!element.isJsonObject()) return;
        var object = element.getAsJsonObject();
        if (object.has("rolls")) { object.addProperty("rolls",1); object.addProperty("bonus_rolls",0); }
        if (object.has("type")) {
            String type = object.get("type").getAsString();
            if (type.equals("minecraft:alternatives") || type.equals("minecraft:sequence")) object.addProperty("type","minecraft:group");
            if (type.equals("minecraft:tag")) object.addProperty("expand",false);
            if (type.equals("minecraft:loot_table") && object.has("value") && object.get("value").isJsonPrimitive()) {
                String id = object.get("value").getAsString();
                if (!visiting.add(id)) throw new IllegalArgumentException("Recursive crop loot");
                var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                        net.minecraft.resources.ResourceLocation.parse(id));
                var nested = level.getServer().reloadableRegistries().getLootTable(key);
                var json = LootTable.DIRECT_CODEC.encodeStart(level.registryAccess().createSerializationContext(JsonOps.INSTANCE),nested).getOrThrow();
                expand(json,level,visiting,depth+1); object.add("value",json); visiting.remove(id);
            }
        }
        if (object.has("condition") && object.get("condition").getAsString().equals("minecraft:random_chance")) object.addProperty("chance",1);
        if (object.has("functions")) {
            var filtered = new JsonArray();
            for (var function : object.getAsJsonArray("functions")) {
                String name = function.getAsJsonObject().get("function").getAsString();
                if (!Set.of("minecraft:set_count","minecraft:apply_bonus","minecraft:explosion_decay","minecraft:limit_count").contains(name)) filtered.add(function);
            }
            object.add("functions",filtered);
        }
        for (var entry : object.entrySet()) expand(entry.getValue(), level, visiting, depth+1);
        if (object.has("pools")) {
            var pools = new JsonArray();
            for (var pool : object.getAsJsonArray("pools"))
                for (var entry : pool.getAsJsonObject().getAsJsonArray("entries"))
                    split(pool.getAsJsonObject(),entry.getAsJsonObject(),new JsonArray(),new JsonArray(),pools);
            object.add("pools",pools);
        }
    }
    private static void split(JsonObject pool, JsonObject entry, JsonArray inheritedConditions, JsonArray inheritedFunctions, JsonArray pools) {
        var conditions = inheritedConditions.deepCopy(); var functions = inheritedFunctions.deepCopy();
        if (entry.has("conditions")) conditions.addAll(entry.getAsJsonArray("conditions"));
        if (entry.has("functions")) functions.addAll(entry.getAsJsonArray("functions"));
        if (entry.has("children")) {
            for (var child : entry.getAsJsonArray("children")) split(pool,child.getAsJsonObject(),conditions,functions,pools);
        } else {
            var leaf = entry.deepCopy(); leaf.add("conditions",conditions); leaf.add("functions",functions);
            leaf.addProperty("weight",1); leaf.addProperty("quality",0);
            var entries = new JsonArray(); entries.add(leaf);
            var copy = pool.deepCopy(); copy.remove("name"); copy.add("entries",entries); pools.add(copy);
        }
    }
}
