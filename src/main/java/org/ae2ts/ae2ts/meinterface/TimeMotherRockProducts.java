package org.ae2ts.ae2ts.meinterface;

import appeng.api.stacks.AEItemKey;
import com.google.gson.*;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

@EventBusSubscriber(modid="ae2ts")
public final class TimeMotherRockProducts extends SimpleJsonResourceReloadListener {
    private static Map<Block, AEItemKey> products = Map.of();
    public TimeMotherRockProducts() { super(new Gson(), "ae2ts_mother_rocks"); }
    @SubscribeEvent public static void reload(AddReloadListenerEvent event) { event.addListener(new TimeMotherRockProducts()); }
    public static AEItemKey product(Block block) { return products.get(block); }
    @Override protected void apply(Map<ResourceLocation, JsonElement> resources, ResourceManager manager, ProfilerFiller profiler) {
        var next = new HashMap<Block, AEItemKey>();
        resources.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            try {
                var json = entry.getValue().getAsJsonObject();
                var item = ResourceLocation.parse(json.get("product").getAsString());
                boolean optional=json.has("optional")&&json.get("optional").getAsBoolean();
                if (!BuiltInRegistries.ITEM.containsKey(item)){
                    if(optional)return;
                    throw new IllegalArgumentException("Missing product");
                }
                var value = BuiltInRegistries.ITEM.get(item);
                if (value == Items.AIR) throw new IllegalArgumentException("Empty product");
                var ids=new ArrayList<ResourceLocation>();
                if(json.has("blocks"))for(var block:json.getAsJsonArray("blocks"))ids.add(ResourceLocation.parse(block.getAsString()));
                else ids.add(ResourceLocation.parse(json.get("block").getAsString()));
                var blocks=new ArrayList<Block>();
                for(var id:ids){
                    if(!BuiltInRegistries.BLOCK.containsKey(id)){
                        if(optional)continue;
                        throw new IllegalArgumentException("Missing block: "+id);
                    }
                    blocks.add(BuiltInRegistries.BLOCK.get(id));
                }
                for(var block:blocks)next.put(block,AEItemKey.of(value));
            } catch (RuntimeException error) {
                com.mojang.logging.LogUtils.getLogger().warn("Invalid AE2TS mother rock {}: {}", entry.getKey(), error.toString());
            }
        });
        products = Map.copyOf(next);
    }
}
