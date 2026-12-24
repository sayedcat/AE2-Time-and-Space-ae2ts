package org.ae2ts.ae2ts.compat;

import com.google.gson.*;
import java.util.*;
import net.minecraft.resources.ResourceLocation;

public final class TimeComponentRecipes {
    private static volatile boolean loadedWithSubstitution=true;
    public static boolean configurationChanged(){return loadedWithSubstitution!=org.ae2ts.ae2ts.ServerConfig.timeComponentSubstitution();}
    private static final Set<String> OWNERS=Set.of("ae2","extendedae","extendedae_plus","enderdrives","appmek",
            "megacells","ae2omnicells","appflux","appgen","data_energistics","ae2_gvt");
    private static final List<String> PREFIXES=List.of("ae2:cell_component_","megacells:cell_component_",
            "enderdrives:ender_storage_component_","ae2omnicells:omni_cell_component_",
            "ae2omnicells:complex_omni_cell_component_","ae2omnicells:quantum_omni_cell_component_",
            "appflux:core_","appgen:generating_component_","data_energistics:data_storage_component_",
            "ae2_gvt:graviton_cell_component_");
    private static final Set<String> TIERS=Set.of("1k","4k","16k","64k","256k","1m","4m","16m","64m","256m");
    private TimeComponentRecipes() {}

    public static String replacement(String item) {
        for(var prefix:PREFIXES)if(item.startsWith(prefix)) {
            var tier=item.substring(prefix.length());
            if(TIERS.contains(tier))return "ae2ts:time_storage_component_"+tier;
        }
        return null;
    }

    public static Map<ResourceLocation,JsonElement> expand(Map<ResourceLocation,JsonElement> source) {
        loadedWithSubstitution=org.ae2ts.ae2ts.ServerConfig.timeComponentSubstitution();
        if(!loadedWithSubstitution)return source;
        var result=new LinkedHashMap<>(source);
        source.forEach((id,json)->{
            if(!OWNERS.contains(id.getNamespace())||!json.isJsonObject())return;
            var original=json.getAsJsonObject();
            if(!original.has("type")||!original.get("type").isJsonPrimitive())return;
            // Portable cells have independent dismantling paths; retain their original component recipes.
            if(portableCell(original.get("result"))||portableCell(original.get("input_cell"))
                    ||portableCell(original.get("result_cell")))return;
            if(original.has("outputs")&&original.get("outputs").isJsonObject()) {
                var items=original.getAsJsonObject("outputs").get("items");
                if(items!=null&&items.isJsonArray())for(var item:items.getAsJsonArray())if(portableCell(item))return;
            }
            var recipe=original.deepCopy();
            switch(recipe.get("type").getAsString()) {
                case "minecraft:crafting_shaped" -> {
                    if(recipe.has("key")&&recipe.get("key").isJsonObject()) {
                        var key=recipe.getAsJsonObject("key");
                        for(var name:List.copyOf(key.keySet()))key.add(name,ingredient(key.get(name)));
                    }
                }
                case "minecraft:crafting_shapeless" -> {
                    if(recipe.has("ingredients")&&recipe.get("ingredients").isJsonArray()) {
                        var inputs=recipe.getAsJsonArray("ingredients");
                        for(int i=0;i<inputs.size();i++)inputs.set(i,ingredient(inputs.get(i)));
                    }
                }
                case "data_energistics:data_reassembler" -> {
                    if(recipe.has("inputs")&&recipe.get("inputs").isJsonObject()) {
                        var inputs=recipe.getAsJsonObject("inputs");
                        if(inputs.has("items")&&inputs.get("items").isJsonArray()) {
                            var items=inputs.getAsJsonArray("items");
                            for(int i=0;i<items.size();i++)items.set(i,counted(items.get(i)));
                        }
                    }
                }
                case "ae2:storage_cell_upgrade" -> {
                    // AE's NBT-preserving upgrade serializer accepts a single item, not Ingredient.
                    // A second recipe retains its exact cell-copy and old-component return behavior.
                    if(recipe.has("input_component")&&recipe.get("input_component").isJsonPrimitive()) {
                        var item=replacement(recipe.get("input_component").getAsString());
                        if(item!=null) {
                            recipe.addProperty("input_component",item);
                            var alias=ResourceLocation.fromNamespaceAndPath("ae2ts","compat/time_components/"+id.getNamespace()+"/"+id.getPath());
                            result.putIfAbsent(alias,recipe);
                        }
                    }
                    return;
                }
                default -> {return;}
            }
            if(!recipe.equals(original))result.put(id,recipe);
        });
        return result;
    }

    private static boolean portableCell(JsonElement value) {
        if(value==null)return false;
        if(value.isJsonObject()) {
            var object=value.getAsJsonObject();
            return portableCell(object.has("id")?object.get("id"):object.get("item"));
        }
        if(!value.isJsonPrimitive()||!value.getAsJsonPrimitive().isString())return false;
        var id=ResourceLocation.tryParse(value.getAsString());
        if(id==null||!OWNERS.contains(id.getNamespace()))return false;
        var path=id.getPath();
        return (path.startsWith("portable_")&&path.contains("cell"))||path.endsWith("_portable_cell");
    }

    private static JsonElement counted(JsonElement value) {
        if(!value.isJsonObject())return value;
        var entry=value.getAsJsonObject();
        if(entry.has("ingredient")) {
            entry.add("ingredient",ingredient(entry.get("ingredient")));return entry;
        }
        if(!entry.has("item")||!entry.get("item").isJsonPrimitive())return entry;
        var alternative=replacement(entry.get("item").getAsString());
        if(alternative==null)return entry;
        var plain=new JsonObject();plain.add("item",entry.get("item"));
        var result=entry.deepCopy();result.remove("item");result.add("ingredient",ingredient(plain));return result;
    }

    private static JsonElement ingredient(JsonElement value) {
        if(value.isJsonArray()) {
            var result=new JsonArray();
            for(var entry:value.getAsJsonArray()) {
                var expanded=ingredient(entry);
                if(expanded.isJsonArray())for(var choice:expanded.getAsJsonArray()) {if(!result.contains(choice))result.add(choice);}
                else if(!result.contains(expanded))result.add(expanded);
            }
            return result;
        }
        // Component-bearing/custom ingredients have their own semantics; only plain item inputs expand.
        if(!value.isJsonObject())return value;
        var object=value.getAsJsonObject();
        if(object.size()!=1||!object.has("item")||!object.get("item").isJsonPrimitive())return value;
        var item=replacement(object.get("item").getAsString());if(item==null)return value;
        var result=new JsonArray();result.add(value);
        var alternative=new JsonObject();alternative.addProperty("item",item);result.add(alternative);return result;
    }
}
