package org.ae2ts.ae2ts.meinterface;

import java.util.*;
import appeng.api.stacks.AEItemKey;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import org.ae2ts.ae2ts.mixin.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/** Reads the sapling's actual registered tree providers; never grows a tree in the world. */
@EventBusSubscriber(modid="ae2ts")
public final class TimeSaplingProducts {
    private record Tree(List<BlockState> logs,List<BlockState> leaves){}
    private static final Map<Object,Map<Block,Tree>> CACHE=new WeakHashMap<>();
    @SubscribeEvent public static void tagsUpdated(TagsUpdatedEvent event){synchronized(CACHE){CACHE.clear();}}
    static boolean sapling(BlockState state){return state.getBlock() instanceof SaplingBlock||state.getBlock() instanceof AzaleaBlock||state.is(BlockTags.SAPLINGS);}
    static List<AEItemKey> products(ServerLevel level,BlockPos pos,BlockState state){
        var grower=state.getBlock() instanceof CropSaplingAccess access?access.ae2ts$treeGrower():state.getBlock() instanceof AzaleaBlock?net.minecraft.world.level.block.grower.TreeGrower.AZALEA:null;
        if(grower==null)return List.of();
        try{
            Tree tree;
            synchronized(CACHE){
                var trees=CACHE.computeIfAbsent(level.registryAccess(),ignored->new HashMap<>());
                tree=trees.computeIfAbsent(state.getBlock(),ignored->read(level,grower));
            }
            if(tree.logs.isEmpty()||tree.leaves.isEmpty())return List.of();
            var result=new LinkedHashSet<AEItemKey>();
            add(result,state.getBlock());result.add(AEItemKey.of(Items.STICK));
            for(var log:tree.logs)add(result,log.getBlock());
            for(var leaves:tree.leaves){
                add(result,leaves.getBlock());
                result.addAll(TimeCropProduction.lootProducts(level,pos,leaves,true));
            }
            var id=BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
            if(id.equals("integrateddynamics:menril_sapling"))optional(result,"integrateddynamics:crystalized_menril_chunk");
            if(id.equals("ars_nouveau:green_archwood_sapling"))optional(result,"ars_nouveau:mendosteen_pod");
            return List.copyOf(result);
        }catch(RuntimeException unsupported){
            com.mojang.logging.LogUtils.getLogger().debug("Cannot resolve sapling products for {}",state,unsupported);return List.of();
        }
    }
    private static Tree read(ServerLevel level,net.minecraft.world.level.block.grower.TreeGrower treeGrower){
        var grower=(CropTreeGrowerAccess)(Object)treeGrower;
        var logs=new LinkedHashSet<BlockState>();var leaves=new LinkedHashSet<BlockState>();
        for(var key:List.of(grower.ae2ts$tree(),grower.ae2ts$secondaryTree(),grower.ae2ts$megaTree(),grower.ae2ts$secondaryMegaTree(),grower.ae2ts$flowers(),grower.ae2ts$secondaryFlowers())){
            if(key.isEmpty())continue;
            var feature=level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(key.get());
            if(feature==null||!(feature.config() instanceof TreeConfiguration config))continue;
            var ops=level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            collect(net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.CODEC.encodeStart(ops,config.trunkProvider).getOrThrow(),logs);
            collect(net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.CODEC.encodeStart(ops,config.foliageProvider).getOrThrow(),leaves);
        }
        return new Tree(List.copyOf(logs),List.copyOf(leaves));
    }
    private static void collect(JsonElement json,Set<BlockState> out){
        if(json.isJsonArray()){for(var e:json.getAsJsonArray())collect(e,out);return;}
        if(!json.isJsonObject())return;
        var o=json.getAsJsonObject();
        if(o.has("type")&&o.get("type").getAsString().equals("ars_nouveau:an_stateprovider")&&o.has("key")){
            var id=ResourceLocation.fromNamespaceAndPath("ars_nouveau",o.get("key").getAsString());
            if(BuiltInRegistries.BLOCK.containsKey(id))out.add(BuiltInRegistries.BLOCK.get(id).defaultBlockState());
        }
        if(o.has("Name")){
            var id=ResourceLocation.parse(o.get("Name").getAsString());
            if(BuiltInRegistries.BLOCK.containsKey(id)){var block=BuiltInRegistries.BLOCK.get(id);if(block!=Blocks.AIR)out.add(block.defaultBlockState());}
        }
        for(var e:o.entrySet())collect(e.getValue(),out);
    }
    private static void add(Set<AEItemKey> result,Block block){if(block.asItem()!=Items.AIR)result.add(AEItemKey.of(block));}
    private static void optional(Set<AEItemKey> result,String name){var id=ResourceLocation.parse(name);if(BuiltInRegistries.ITEM.containsKey(id))result.add(AEItemKey.of(BuiltInRegistries.ITEM.get(id)));}
    private TimeSaplingProducts(){}
}
