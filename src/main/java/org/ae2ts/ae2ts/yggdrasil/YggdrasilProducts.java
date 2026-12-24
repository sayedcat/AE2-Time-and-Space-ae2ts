package org.ae2ts.ae2ts.yggdrasil;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyTypes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluids;
import org.ae2ts.ae2ts.substance.TimeKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(modid="ae2ts")
public final class YggdrasilProducts {
    private static List<AEItemKey> cached;
    private static List<AEKey> resources;
    private YggdrasilProducts(){}
    @SubscribeEvent public static void tagsUpdated(TagsUpdatedEvent event){invalidate();}
    @SubscribeEvent public static void stopped(ServerStoppedEvent event){invalidate();}
    private static synchronized void invalidate(){cached=null;resources=null;}
    private static boolean category(ResourceLocation id){
        String path=id.getPath();
        if(id.getNamespace().equals("minecraft"))return path.equals("logs")||path.equals("leaves")||path.equals("coals");
        if(id.getNamespace().equals("ae2"))return path.equals("paint_balls")||path.equals("lumen_paint_balls");
        if(!id.getNamespace().equals("c"))return false;
        for(String root:List.of("ores","ingots","logs","leaves","foods","dusts","gems",
                "coals","circuits","nuggets","mushroom","mushrooms","crops","animal_food","animal_foods","pellets"))
            if(path.equals(root)||path.startsWith(root+"/"))return true;
        return false;
    }
    public static synchronized List<AEItemKey> items(){
        if(cached==null)cached=BuiltInRegistries.ITEM.holders()
                .filter(holder->holder.tags().anyMatch(tag->category(tag.location()))
                        ||holder.value().getDefaultInstance().has(DataComponents.FOOD)
                        ||BuiltInRegistries.ITEM.getKey(holder.value()).equals(ResourceLocation.parse("ae2:singularity")))
                .map(holder->AEItemKey.of(holder.value())).filter(java.util.Objects::nonNull)
                .distinct().sorted(java.util.Comparator.comparing(key->key.getId().toString())).toList();
        return cached;
    }
    public static synchronized List<AEKey> resources(HolderLookup.Provider registries){
        if(resources==null){
            var result=new ArrayList<AEKey>(items());
            BuiltInRegistries.FLUID.stream()
                    .filter(fluid->fluid!=Fluids.EMPTY&&fluid.isSource(fluid.defaultFluidState()))
                    .map(AEFluidKey::of).filter(java.util.Objects::nonNull).forEach(result::add);
            result.add(TimeKey.INSTANCE);
            mekanismChemicals(result,registries);
            // Use the installed addon's registered codec, without linking its implementation classes.
            var high=new CompoundTag();high.putString("tier","high_voltage");
            optional(result,registries,"ae2lt:lightning",high,"ae2lt:high_voltage_lightning");
            var extreme=new CompoundTag();extreme.putString("tier","extreme_high_voltage");
            optional(result,registries,"ae2lt:lightning",extreme,"ae2lt:extreme_high_voltage_lightning");
            var data=new CompoundTag();data.putString("resource","data_energistics:data_flow");
            optional(result,registries,"data_energistics:digitalization",data,"data_energistics:data_flow");
            optional(result,registries,"data_energistics:data_flow",new CompoundTag(),"data_energistics:data_flow");
            resources=result.stream().distinct().sorted(java.util.Comparator
                    .comparing((AEKey key)->key.getType().getId().toString())
                    .thenComparing(key->key.getId().toString())).toList();
        }
        return resources;
    }
    private static void optional(List<AEKey> result,HolderLookup.Provider registries,String typeId,
                                 CompoundTag data,String keyId){
        for(var type:AEKeyTypes.getAll())if(type.getId().equals(ResourceLocation.parse(typeId))){
            var key=type.loadKeyFromTag(registries,data);
            if(key!=null&&key.getType()==type&&key.getId().equals(ResourceLocation.parse(keyId)))result.add(key);
            return;
        }
    }
    private static void mekanismChemicals(List<AEKey> result,HolderLookup.Provider registries){
        var type=AEKeyTypes.getAll().stream()
                .filter(candidate->candidate.getId().equals(ResourceLocation.parse("appmek:chemical")))
                .findFirst().orElse(null);
        if(type==null)return;
        var registryKey=net.minecraft.resources.ResourceKey.<Object>createRegistryKey(
                ResourceLocation.parse("mekanism:chemical"));
        registries.lookup(registryKey).ifPresent(chemicals->
                chemicals.listElementIds()
                        .filter(key->!key.location().equals(ResourceLocation.parse("mekanism:empty")))
                        .forEach(key->{
                    var data=new CompoundTag();data.putString("id",key.location().toString());
                    var chemical=type.loadKeyFromTag(registries,data);
                    if(chemical!=null&&chemical.getType()==type&&chemical.getId().equals(key.location()))
                        result.add(chemical);
                }));
    }
}
