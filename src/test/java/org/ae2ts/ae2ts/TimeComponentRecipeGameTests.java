package org.ae2ts.ae2ts;

import java.util.*;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import Item.ModItem;
import appeng.api.crafting.PatternDetailsHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.TimeComponentRecipes;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TimeComponentRecipeGameTests {
    @GameTest(template="empty",timeoutTicks=300,batch="time_component_recipes")
    public static void allLoadedCraftingRecipesAcceptOriginalTimeAndMixedInputs(GameTestHelper h) {
        var level=h.getLevel();var resources=level.getServer().getResourceManager();
        var counts=new TreeMap<String,Integer>();int checked=0,aliases=0,machines=0,portable=0;
        for(var entry:resources.listResources("recipe",p->p.getPath().endsWith(".json")).entrySet()) {
            var path=entry.getKey();var id=ResourceLocation.fromNamespaceAndPath(path.getNamespace(),path.getPath().substring(7,path.getPath().length()-5));
            JsonElement json;
            try(var reader=entry.getValue().openAsReader()){json=JsonParser.parseReader(reader);}catch(java.io.IOException e){throw new IllegalStateException(e);}
            var expanded=TimeComponentRecipes.expand(Map.of(id,json));
            var live=level.getRecipeManager().byKey(id).orElse(null);
            if(live==null)continue; // Original conditions remain authoritative.
            var portableResult=live.value().getResultItem(level.registryAccess());
            boolean portableRecipe=portableResult.getItem() instanceof appeng.items.tools.powered.AbstractPortableCell
                    ||BuiltInRegistries.ITEM.getKey(portableResult.getItem()).getPath().contains("portable");
            if(portableRecipe&&live.value() instanceof CraftingRecipe actual) {
                h.assertTrue(expanded.size()==1&&expanded.get(id).equals(json),"Portable recipe remains original: "+id);
                var baseline=(CraftingRecipe)Recipe.CODEC.parse(level.registryAccess().createSerializationContext(JsonOps.INSTANCE),json).getOrThrow();
                if(actual instanceof appeng.recipes.game.StorageCellUpgradeRecipe upgrade){
                    var aliasId=ResourceLocation.fromNamespaceAndPath("ae2ts","compat/time_components/"+id.getNamespace()+"/"+id.getPath());
                    h.assertTrue(level.getRecipeManager().byKey(aliasId).isEmpty(),"Portable time upgrade alias absent: "+id);
                    var replacement=TimeComponentRecipes.replacement(BuiltInRegistries.ITEM.getKey(upgrade.getInputComponent()).toString());
                    if(replacement!=null)h.assertFalse(upgrade.matches(CraftingInput.of(2,1,List.of(new ItemStack(upgrade.getInputCell()),new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(replacement))))),level),"Portable upgrade rejects time input");
                }else if(actual instanceof ShapedRecipe||actual instanceof ShapelessRecipe){
                    int w=actual instanceof ShapedRecipe s?s.getWidth():3,ht=actual instanceof ShapedRecipe s?s.getHeight():3;
                    var original=new ArrayList<ItemStack>(Collections.nCopies(w*ht,ItemStack.EMPTY));var timed=new ArrayList<ItemStack>(original);boolean changed=false;
                    for(int i=0;i<baseline.getIngredients().size();i++){
                        var ingredient=baseline.getIngredients().get(i);if(ingredient.isEmpty())continue;var stack=ingredient.getItems()[0].copy();original.set(i,stack);timed.set(i,stack);
                        var replacement=TimeComponentRecipes.replacement(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());if(replacement!=null){timed.set(i,new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(replacement))));changed=true;}
                    }
                    h.assertTrue(actual.matches(CraftingInput.of(w,ht,original),level),"Portable original materials still craft: "+id);
                    if(changed)h.assertFalse(actual.matches(CraftingInput.of(w,ht,timed),level),"Portable time materials rejected: "+id);
                }
                portable++;continue;
            }
            if(id.getNamespace().equals("data_energistics")&&!expanded.get(id).equals(json)
                    &&json.getAsJsonObject().get("type").getAsString().equals("data_energistics:data_reassembler")) {
                var inputs=(List<?>)org.ae2ts.ae2ts.crafting.MachineReflection.call(live.value(),"getItemInputs");
                var originalItems=json.getAsJsonObject().getAsJsonObject("inputs").getAsJsonArray("items");
                for(int i=0;i<originalItems.size();i++) {
                    var entryJson=originalItems.get(i).getAsJsonObject();
                    if(!entryJson.has("item"))continue;
                    var replacement=TimeComponentRecipes.replacement(entryJson.get("item").getAsString());if(replacement==null)continue;
                    var entryValue=inputs.get(i);
                    var ingredient=(Ingredient)org.ae2ts.ae2ts.crafting.MachineReflection.call(entryValue,"ingredient");
                    int count=((Number)org.ae2ts.ae2ts.crafting.MachineReflection.call(entryValue,"count")).intValue();
                    h.assertTrue(count==(entryJson.has("count")?entryJson.get("count").getAsInt():1),"Data machine counted input preserved: "+id);
                    h.assertTrue(ingredient.test(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(replacement))))
                            &&ingredient.test(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(entryJson.get("item").getAsString())))),"Data machine accepts both components: "+id);
                    h.assertFalse(ingredient.test(ModItem.TIME_STORAGE_COMPONENT_LONG_MAX.toStack()),"Data machine rejects wrong tier");
                }
                var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),level.registryAccess());
                try {
                    Recipe.STREAM_CODEC.encode(buffer,live.value());var received=Recipe.STREAM_CODEC.decode(buffer);
                    var receivedInputs=(List<?>)org.ae2ts.ae2ts.crafting.MachineReflection.call(received,"getItemInputs");
                    h.assertTrue(receivedInputs.size()==inputs.size(),"Data machine client input size unchanged");
                    for(int i=0;i<inputs.size();i++) {
                        var beforeIngredient=(Ingredient)org.ae2ts.ae2ts.crafting.MachineReflection.call(inputs.get(i),"ingredient");
                        var afterIngredient=(Ingredient)org.ae2ts.ae2ts.crafting.MachineReflection.call(receivedInputs.get(i),"ingredient");
                        for(var stack:beforeIngredient.getItems())h.assertTrue(afterIngredient.test(stack),"Data machine client codec retains alternatives: "+id);
                        h.assertTrue(org.ae2ts.ae2ts.crafting.MachineReflection.call(inputs.get(i),"count").equals(
                                org.ae2ts.ae2ts.crafting.MachineReflection.call(receivedInputs.get(i),"count")),"Data machine client count unchanged");
                    }
                }finally{buffer.release();}
                machines++;continue;
            }
            if(expanded.size()>1) {
                var aliasId=expanded.keySet().stream().filter(k->!k.equals(id)).findFirst().orElseThrow();
                var alias=level.getRecipeManager().byKey(aliasId).orElseThrow();
                var original=(appeng.recipes.game.StorageCellUpgradeRecipe)live.value();
                var upgraded=(appeng.recipes.game.StorageCellUpgradeRecipe)alias.value();
                var cell=new ItemStack(original.getInputCell());
                var marker=new net.minecraft.nbt.CompoundTag();marker.putString("component_test","keep-stored-cell-data");
                cell.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(marker));
                var input=CraftingInput.of(2,1,List.of(cell,new ItemStack(upgraded.getInputComponent())));
                h.assertTrue(upgraded.matches(input,level),"Upgrade accepts time component: "+id);
                var output=upgraded.assemble(input,level.registryAccess());
                h.assertTrue(ItemStack.matches(output,org.ae2ts.ae2ts.compat.TimeCellComponents.upgraded(cell.transmuteCopy(original.getResultCell(),1),new ItemStack(upgraded.getInputComponent()))),"Upgrade preserves cell components and records new component: "+id);
                h.assertTrue(upgraded.getRemainingItems(input).getFirst().is(original.getResultComponent()),"Original old component returned: "+id);
                var wrong=CraftingInput.of(2,1,List.of(cell,ModItem.TIME_STORAGE_COMPONENT_LONG_MAX.toStack()));
                h.assertFalse(upgraded.matches(wrong,level),"Unmapped tier rejected by upgrade");aliases++;continue;
            }
            if(expanded.get(id).equals(json)||!(live.value() instanceof CraftingRecipe recipe))continue;
            @SuppressWarnings("unchecked") var holder=(RecipeHolder<CraftingRecipe>)(Object)live;
            var baseline=(CraftingRecipe)Recipe.CODEC.parse(level.registryAccess().createSerializationContext(JsonOps.INSTANCE),json).getOrThrow();
            h.assertTrue(ItemStack.matches(recipe.getResultItem(level.registryAccess()),baseline.getResultItem(level.registryAccess())),"Output unchanged: "+id);
            int width=recipe instanceof ShapedRecipe shaped?shaped.getWidth():3;
            int height=recipe instanceof ShapedRecipe shaped?shaped.getHeight():3;
            var all=new ArrayList<ItemStack>(Collections.nCopies(width*height,ItemStack.EMPTY));
            var originals=new ArrayList<ItemStack>(Collections.nCopies(width*height,ItemStack.EMPTY));
            var replaced=new ArrayList<Integer>();
            for(int i=0;i<baseline.getIngredients().size();i++) {
                var old=baseline.getIngredients().get(i);if(old.isEmpty())continue;
                var item=old.getItems()[0].copy();originals.set(i,item);all.set(i,item.copy());
                var replacement=TimeComponentRecipes.replacement(BuiltInRegistries.ITEM.getKey(item.getItem()).toString());
                if(replacement!=null) {
                    var time=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(replacement)));
                    h.assertTrue(recipe.getIngredients().get(i).test(time),"Ingredient includes same-tier time component: "+id);
                    all.set(i,time);replaced.add(i);
                    h.assertFalse(recipe.getIngredients().get(i).test(ModItem.TIME_STORAGE_COMPONENT_LONG_MAX.toStack()),"Wrong tier rejected: "+id);
                }
            }
            if(replaced.isEmpty())continue;
            var oldInput=CraftingInput.of(width,height,originals);var input=CraftingInput.of(width,height,all);
            h.assertTrue(recipe.matches(oldInput,level)&&recipe.matches(input,level),"Both original and time crafting accepted: "+id);
            var expected=baseline.assemble(oldInput,level.registryAccess());
            expected=org.ae2ts.ae2ts.compat.TimeCellComponents.assembled(input,expected);
            expected=org.ae2ts.ae2ts.compat.CraftingComponentOrigins.assemble(input,expected,level.registryAccess());
            h.assertTrue(ItemStack.matches(expected,recipe.assemble(input,level.registryAccess())),"Actual crafted stack unchanged: "+id);
            var mixed=new ArrayList<>(originals);mixed.set(replaced.getFirst(),all.get(replaced.getFirst()));
            h.assertTrue(recipe.matches(CraftingInput.of(width,height,mixed),level),"Mixed original/time components accepted: "+id);
            // Test the same recipe packet ingredients used by a client/JEI, not just server matching.
            var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),level.registryAccess());
            try {
                Recipe.STREAM_CODEC.encode(buffer,recipe);var received=(CraftingRecipe)Recipe.STREAM_CODEC.decode(buffer);
                h.assertTrue(received.matches(input,level),"Client recipe sync includes time alternative: "+id);
            }finally{buffer.release();}
            // Encode with substitution so AE selects the added alternative from the live recipe.
            var grid=new ItemStack[9];Arrays.fill(grid,ItemStack.EMPTY);
            for(int y=0;y<height;y++)for(int x=0;x<width;x++)grid[y*3+x]=all.get(y*width+x);
            var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeCraftingPattern(holder,grid,expected,true,false),level);
            h.assertTrue(pattern!=null,"AE encodes actual time-component recipe: "+id);
            checked++;counts.merge(id.getNamespace(),1,Integer::sum);
        }
        h.assertTrue(counts.getOrDefault("ae2",0)>=20&&aliases>=10&&portable>=10,"Native recipes, portable exclusions and NBT-safe upgrades actually checked");
        if(net.neoforged.fml.ModList.get().isLoaded("data_energistics"))h.assertTrue(counts.getOrDefault("data_energistics",0)>0&&machines>=5,"Real data crafting and counted machine recipes checked");
        System.out.println("TIME_COMPONENT_CRAFTING recipes="+checked+" upgrades="+aliases+" machines="+machines+" portable_excluded="+portable+" owners="+counts);
        h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=100,batch="time_component_boundaries")
    public static void transformationKeepsOutputsConditionsCountsAndExcludedItems(GameTestHelper h) {
        for(var prefix:List.of("ae2:cell_component_","megacells:cell_component_","enderdrives:ender_storage_component_",
                "ae2omnicells:omni_cell_component_","ae2omnicells:complex_omni_cell_component_","ae2omnicells:quantum_omni_cell_component_",
                "appflux:core_","appgen:generating_component_","data_energistics:data_storage_component_","ae2_gvt:graviton_cell_component_"))
            for(var tier:List.of("1k","4k","16k","64k","256k","1m","4m","16m","64m","256m"))
                h.assertTrue(("ae2ts:time_storage_component_"+tier).equals(TimeComponentRecipes.replacement(prefix+tier)),"Explicit family-tier mapping: "+prefix+tier);
        for(var item:List.of("ae2:spatial_cell_component_2","megacells:bulk_cell_component","megacells:radioactive_cell_component",
                "advanced_ae:quantum_storage_component","minecraft:core_1k","ae2:cell_component_2k"))
            h.assertTrue(TimeComponentRecipes.replacement(item)==null,"No guessed capacity for special components: "+item);
        var id=ResourceLocation.parse("data_energistics:test_counted");
        var json=JsonParser.parseString("{\"type\":\"data_energistics:data_reassembler\",\"neoforge:conditions\":[{\"type\":\"neoforge:mod_loaded\",\"modid\":\"data_energistics\"}],\"inputs\":{\"items\":[{\"item\":\"data_energistics:data_storage_component_256k\",\"count\":3}],\"fluids\":[{\"fluid\":\"minecraft:water\",\"amount\":1000}]},\"outputs\":{\"items\":[{\"id\":\"data_energistics:data_storage_component_1m\"}]},\"duration\":90}");
        var saved=json.deepCopy();var map=TimeComponentRecipes.expand(Map.of(id,json));var value=map.get(id).getAsJsonObject();
        h.assertTrue(json.equals(saved),"Resource JSON never mutated");
        var counted=value.getAsJsonObject("inputs").getAsJsonArray("items").get(0).getAsJsonObject();
        h.assertTrue(counted.get("count").getAsInt()==3&&counted.getAsJsonArray("ingredient").size()==2,"Machine ingredient alternatives retain count three");
        for(var name:List.of("outputs","neoforge:conditions","duration"))h.assertTrue(value.get(name).equals(saved.getAsJsonObject().get(name)),"Non-input field unchanged: "+name);
        h.assertTrue(value.getAsJsonObject("inputs").get("fluids").equals(saved.getAsJsonObject().getAsJsonObject("inputs").get("fluids")),"Fluid amount unchanged");
        h.assertTrue(TimeComponentRecipes.expand(map).equals(map),"Repeated reload transformation is idempotent");
        h.assertTrue(TimeComponentRecipes.expand(Map.of(ResourceLocation.parse("other:test"),json)).get(ResourceLocation.parse("other:test")).equals(json),"Unrequested namespace unchanged");
        h.succeed();
    }
}
