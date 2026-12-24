package org.ae2ts.ae2ts.meinterface;

import appeng.api.stacks.AEItemKey;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import java.util.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.ReplaceBlockConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(modid="ae2ts")
public final class TimeDimensionOres extends SimpleJsonResourceReloadListener {
    private static final Map<ServerLevel, List<AEItemKey>> CACHE = new WeakHashMap<>();
    private static Map<ResourceLocation, Set<AEItemKey>> declared = Map.of();

    public TimeDimensionOres() { super(new Gson(), "ae2ts_dimension_ores"); }
    @SubscribeEvent public static void reload(AddReloadListenerEvent event) { event.addListener(new TimeDimensionOres()); }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) { CACHE.clear(); declared = Map.of(); }

    public static List<AEItemKey> ores(ServerLevel level) {
        return CACHE.computeIfAbsent(level, world -> {
            var result = new LinkedHashSet<AEItemKey>();
            var generator = world.getChunkSource().getGenerator();
            var placed = Collections.newSetFromMap(new IdentityHashMap<PlacedFeature, Boolean>());
            var configured = Collections.newSetFromMap(new IdentityHashMap<ConfiguredFeature<?, ?>, Boolean>());
            for (var biome : generator.getBiomeSource().possibleBiomes())
                for (var step : generator.getBiomeGenerationSettings(biome).features())
                    for (var feature : step) if (placed.add(feature.value()))
                        feature.value().getFeatures().forEach(value -> {
                            if (configured.add(value)) collect(value, world.registryAccess(), result);
                        });
            result.addAll(declared.getOrDefault(world.dimension().location(), Set.of()));
            return result.stream().sorted(Comparator.comparing(key -> key.getId().toString())).toList();
        });
    }

    private static void add(BlockState state, Set<AEItemKey> out) {
        if (state.is(Tags.Blocks.ORES) && state.getBlock().asItem() != Items.AIR)
            out.add(AEItemKey.of(state.getBlock()));
    }

    private static void collect(ConfiguredFeature<?, ?> feature, RegistryAccess registries, Set<AEItemKey> out) {
        if (feature.config() instanceof OreConfiguration ore) {
            ore.targetStates.forEach(target -> add(target.state, out));
        } else if (feature.config() instanceof ReplaceBlockConfiguration ore) {
            ore.targetStates.forEach(target -> add(target.state, out));
        } else {
            // Custom features can expose target blockstates through their own registered codec.
            // Only tagged ore states are selected; unrelated stone/decorations are not minerals.
            try {
                ConfiguredFeature.DIRECT_CODEC.encodeStart(RegistryOps.create(JsonOps.INSTANCE, registries), feature)
                        .result().ifPresent(json -> collectStates(json, out));
            } catch (RuntimeException error) {
                com.mojang.logging.LogUtils.getLogger().debug("Cannot inspect ore feature {}", feature.feature(), error);
            }
        }
    }

    private static void collectStates(JsonElement value, Set<AEItemKey> out) {
        if (value.isJsonArray()) value.getAsJsonArray().forEach(child -> collectStates(child, out));
        else if (value.isJsonObject()) {
            var json = value.getAsJsonObject();
            if (json.has("Name") && json.get("Name").isJsonPrimitive()) {
                var id = ResourceLocation.tryParse(json.get("Name").getAsString());
                if (id != null && BuiltInRegistries.BLOCK.containsKey(id))
                    add(BuiltInRegistries.BLOCK.get(id).defaultBlockState(), out);
            }
            json.entrySet().forEach(entry -> collectStates(entry.getValue(), out));
        }
    }

    @Override protected void apply(Map<ResourceLocation, JsonElement> resources, ResourceManager manager, ProfilerFiller profiler) {
        var next = new HashMap<ResourceLocation, Set<AEItemKey>>();
        resources.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            try {
                var json = entry.getValue().getAsJsonObject();
                var dimension = ResourceLocation.parse(json.get("dimension").getAsString());
                var ores = new LinkedHashSet<AEItemKey>();
                for (var element : json.getAsJsonArray("ores")) {
                    var id = ResourceLocation.parse(element.getAsString());
                    if (!BuiltInRegistries.BLOCK.containsKey(id) || BuiltInRegistries.BLOCK.get(id).asItem() == Items.AIR)
                        throw new IllegalArgumentException("Missing ore block item: " + id);
                    ores.add(AEItemKey.of(BuiltInRegistries.BLOCK.get(id)));
                }
                next.computeIfAbsent(dimension, key -> new LinkedHashSet<>()).addAll(ores);
            } catch (RuntimeException error) {
                com.mojang.logging.LogUtils.getLogger().warn("Invalid AE2TS dimension ores {}: {}", entry.getKey(), error.toString());
            }
        });
        declared = next;
        CACHE.clear();
    }
}
