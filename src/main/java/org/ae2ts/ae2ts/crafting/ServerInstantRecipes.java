package org.ae2ts.ae2ts.crafting;

import java.util.*;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import appeng.api.config.PowerUnit;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import org.ae2ts.ae2ts.machine.*;
import org.ae2ts.ae2ts.mixin.InstantRecipeManagerAccessor;

/** Server authority only. A reload swaps the source map, invalidating positive AND negative results. */
@net.neoforged.fml.common.EventBusSubscriber(modid="ae2ts")
public final class ServerInstantRecipes {
    public enum Kind { BUILDING, INTERNAL, EXTERNAL }
    public record Match(Kind kind,TierRecipeCatalog.Entry recipe) {}
    private static final Match BUILDING=new Match(Kind.BUILDING,null),EXTERNAL=new Match(Kind.EXTERNAL,null);
    private static final Map<RecipeManager,Index> INDEXES=new WeakHashMap<>();
    private static final class Index {
        final Map<ResourceLocation,RecipeHolder<?>> source;
        final Iterator<RecipeHolder<?>> pending;
        final Map<ResourceLocation,TierRecipeCatalog.Entry> nativeRecipes;
        final Map<AEKey,List<TierRecipeCatalog.Entry>> outputs=new HashMap<>();
        final Map<ResourceLocation,TierRecipeCatalog.Entry> entries=new HashMap<>();
        final Map<IPatternDetails,Match> matches=new LinkedHashMap<>(128,.75f,true){
            @Override protected boolean removeEldestEntry(Map.Entry<IPatternDetails,Match> e){return size()>4096;}
        };
        boolean ready;

        Index(Level level,Map<ResourceLocation,RecipeHolder<?>> source){
            this.source=source;pending=source.values().iterator();nativeRecipes=TierRecipeCatalog.byId(level);
            // These recipes have already been decoded and checked by our machine catalog.
            // A positive match does not need to wait for every unrelated mod's recipe.
            for(var entry:TierRecipeCatalog.all(level))add(entry);
        }
        void add(TierRecipeCatalog.Entry entry){
            entries.put(entry.id(),entry);
            for(var out:entry.outputs())outputs.computeIfAbsent(out.what(),k->new ArrayList<>()).add(entry);
        }
    }
    private static Index index(Level level){
        var manager=level.getRecipeManager();var source=((InstantRecipeManagerAccessor)manager).ae2ts$instantRecipes();
        var index=INDEXES.get(manager);
        if(index==null||index.source!=source){index=new Index(level,source);INDEXES.put(manager,index);}
        return index;
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event){
        // Shared 1 ms preparation budget across dimensions; no synchronous full-pack scan on click.
        long deadline=System.nanoTime()+1_000_000L;
        for(var level:event.getServer().getAllLevels()){
            // Build only after a final-step audit requested this manager. Intermediate
            // instant steps never initiate or wait for recipe indexing.
            var index=INDEXES.get(level.getRecipeManager());if(index==null)continue;
            index=index(level);int budget=32;
            while(!index.ready&&budget-->0&&System.nanoTime()<deadline){
                if(!index.pending.hasNext()){index.ready=true;break;}
                var holder=index.pending.next();
                if(index.nativeRecipes.containsKey(holder.id()))continue;
                try{var entry=compile(level,holder,index.nativeRecipes);if(entry!=null)index.add(entry);}
                catch(RuntimeException|LinkageError unsupported){/* Unsupported semantics stay native. */}
            }

        }
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event){INDEXES.clear();}
    public static Match match(Level level,IPatternDetails pattern){
        if(!(level instanceof ServerLevel))return EXTERNAL;
        var index=index(level);
        var cached=index.matches.get(pattern);if(cached!=null)return cached;
        Match result=EXTERNAL;
        if(!pattern.getOutputs().isEmpty())for(var entry:index.outputs.getOrDefault(pattern.getPrimaryOutput().what(),List.of())){
            if(!index.ready&&!index.nativeRecipes.containsKey(entry.id()))continue;
            if(TierNetworkWork.matches(pattern,entry)){result=new Match(Kind.INTERNAL,entry);break;}
        }
        if(!index.ready&&result==EXTERNAL)return BUILDING;
        index.matches.put(pattern,result);return result;
    }
    public static boolean finalStep(org.ae2ts.ae2ts.crafting.amount.ExactCpuJob job,IPatternDetails pattern){
        return pattern.getOutputs().stream().anyMatch(s->s.what().equals(job.output));
    }
    public static Map<ResourceLocation,TierRecipeCatalog.Entry> entries(Level level){return Collections.unmodifiableMap(index(level).entries);}
    public static Map<ResourceLocation,TierRecipeCatalog.Entry> legacyEntries(Level level,TierNetworkWork work){
        if(!work.hasContents())return Map.of();
        var result=new HashMap<ResourceLocation,TierRecipeCatalog.Entry>();var nativeRecipes=TierRecipeCatalog.byId(level);
        for(var task:work.taskViews(0,Integer.MAX_VALUE)){
            var holder=level.getRecipeManager().byKey(task.recipe()).orElse(null);if(holder==null)continue;
            try{var entry=compile(level,holder,nativeRecipes);if(entry!=null)result.put(entry.id(),entry);}catch(RuntimeException|LinkageError unsupported){}
        }
        return result;
    }
    public static boolean samePatternInputs(IPatternDetails pattern,KeyCounter actual){
        try{
            var expected=new KeyCounter();
            for(var in:pattern.getInputs()){
                if(in.getRemainingKey(in.getPossibleInputs()[0].what())!=null)return false;
                var stack=in.getPossibleInputs()[0];long n=Math.multiplyExact(stack.amount(),in.getMultiplier());
                Math.addExact(expected.get(stack.what()),n);expected.add(stack.what(),n);
            }
            return expected.keySet().equals(actual.keySet())&&expected.keySet().stream().allMatch(k->expected.get(k)==actual.get(k));
        }catch(RuntimeException unsupported){return false;}
    }

    private static TierRecipeCatalog.Entry compile(Level level,RecipeHolder<?> holder,Map<ResourceLocation,TierRecipeCatalog.Entry> nativeRecipes){
        var recipe=holder.value();
        // Keep native crafting's assemble/remainders and machine templates authoritative.
        if(recipe instanceof CraftingRecipe||recipe instanceof SmithingRecipe||recipe instanceof StonecutterRecipe
                )return null;
        var nativeEntry=nativeRecipes.get(holder.id());if(nativeEntry!=null)return nativeEntry;


        var inputs=new ArrayList<TierRecipeCatalog.Input>();var outputs=new ArrayList<GenericStack>();
        double energy=0;long time=0;var fees=new ArrayList<GenericStack>();
        if(recipe instanceof appeng.recipes.handlers.InscriberRecipe inscriber){
            // Non-consuming templates remain a live-machine condition; never assume installed.
            if(inscriber.getProcessType()!=appeng.recipes.handlers.InscriberProcessType.PRESS)return null;
            inputs.add(itemIngredient(inscriber.getMiddleInput(),1));
            if(!inscriber.getTopOptional().isEmpty())inputs.add(itemIngredient(inscriber.getTopOptional(),1));
            if(!inscriber.getBottomOptional().isEmpty())inputs.add(itemIngredient(inscriber.getBottomOptional(),1));
            var output=inscriber.getResultItem(level.registryAccess());if(output.isEmpty())return null;
            outputs.add(new GenericStack(AEItemKey.of(output),output.getCount()));
        }else if(recipe instanceof AbstractCookingRecipe cooking){
            for(var ingredient:cooking.getIngredients())inputs.add(itemIngredient(ingredient,1));
            var output=cooking.getResultItem(level.registryAccess());if(output.isEmpty())return null;
            outputs.add(new GenericStack(AEItemKey.of(output),output.getCount()));
        }else{
            var encoded=Recipe.CODEC.encodeStart(level.registryAccess().createSerializationContext(JsonOps.INSTANCE),recipe).result();
            if(encoded.isEmpty()||!encoded.get().isJsonObject())return null;
            var json=encoded.get().getAsJsonObject();
            var serializerId=net.minecraft.core.registries.BuiltInRegistries.RECIPE_SERIALIZER.getKey(recipe.getSerializer());
            if(json.has("lightningCost")||json.has("lightningTier")){
                if(serializerId==null||!Set.of("ae2lt:overload_processing","ae2lt:lightning_simulation","ae2lt:lightning_assembly").contains(serializerId.toString()))return null;
                long cost=exactLong(json,"lightningCost",1);if(cost<=0)return null;
                String tier=json.has("lightningTier")?json.get("lightningTier").getAsString():"high_voltage";
                String field=switch(tier){case "high_voltage"->"HIGH_VOLTAGE";case "extreme_high_voltage"->"EXTREME_HIGH_VOLTAGE";default->throw new IllegalArgumentException();};
                try{fees.add(new GenericStack((AEKey)Class.forName("com.moakiee.ae2lt.me.key.LightningKey").getField(field).get(null),cost));}
                catch(ReflectiveOperationException unsupported){return null;}
            }
            if (!readMaterials(level,json,inputs,outputs)) return null;
            energy=number(json,"energy",number(json,"totalEnergy",number(json,"energy_required",number(json,"input_energy",0))));
            var serializer=net.minecraft.core.registries.BuiltInRegistries.RECIPE_SERIALIZER.getKey(recipe.getSerializer());
            if(serializer!=null&&Set.of("neoecoae","advanced_ae").contains(serializer.getNamespace()))energy=PowerUnit.AE.convertTo(PowerUnit.FE,energy);
            if(json.has("ae_energy"))energy=PowerUnit.AE.convertTo(PowerUnit.FE,number(json,"ae_energy",0));
            time=exactLong(json,"time_mb",0);
            if(time<0||energy<0||!Double.isFinite(energy))return null;
        }
        if(inputs.isEmpty()||outputs.isEmpty()||inputs.size()>64||outputs.size()>64)return null;
        // Tier 5 is only an internal arithmetic carrier; no physical machine tier is inferred.
        return new TierRecipeCatalog.Entry(holder.id(),5,List.copyOf(inputs),List.copyOf(outputs),1,PowerUnit.FE.convertTo(PowerUnit.AE,energy),time,true,fees);
    }
    /** Shared strict decoder for server machine recipes. The caller handles machine-specific costs. */
    public static boolean readMaterials(Level level,JsonObject json,List<TierRecipeCatalog.Input> inputs,List<GenericStack> outputs){
        // Reject unknown fields rather than silently discard research, pressure, catalyst,
        // probabilistic outputs, dynamic components or hidden consumables.
        for(var field:json.entrySet())if(!FIELDS.contains(field.getKey()))return false;
        for(String field:List.of("ingredients","inputs","input_items","item_inputs","inputItems","ingredient","input","input_a","input_b","input_c"))
            if(json.has(field))readInputs(level,json.get(field),inputs);
        for(String field:List.of("fluid_input","input_fluid","fluidInput","inputFluid","fluid_inputs"))
            if(json.has(field))readFluidInputs(level,json.get(field),inputs);
        for(String field:List.of("results","outputs","result","output","output_items","item_results","itemOutput"))
            if(json.has(field))readOutputs(level,json.get(field),outputs,false);
        for(String field:List.of("fluid_result","fluid_output","output_fluid","fluid_results","fluidOutput"))
            if(json.has(field))readOutputs(level,json.get(field),outputs,true);
        return true;
    }
    private static final Set<String> FIELDS=Set.of("type","group","category","priority","ingredients","inputs","input_items","item_inputs",
            "ingredient","input","input_a","input_b","input_c","fluid_input","input_fluid","fluidInput","fluid_inputs",
            "results","outputs","result","output","output_items","item_results","fluid_result","fluid_output","output_fluid","fluid_results",
            "energy","totalEnergy","energy_required","input_energy","ae_energy","time_mb","ticks","duration","processingTime","cookingtime","experience","show_notification",
            "inputItems","inputFluid","itemOutput","fluidOutput","processingTicks","lightningCost","lightningTier");
    private static double number(JsonObject o,String key,double fallback){return o.has(key)?o.get(key).getAsDouble():fallback;}
    private static long exactLong(JsonObject o,String key,long fallback){return o.has(key)?o.get(key).getAsBigDecimal().longValueExact():fallback;}
    private static TierRecipeCatalog.Input itemIngredient(Ingredient ingredient,long count){
        if(count<=0||ingredient.isEmpty())throw new IllegalArgumentException();
        var keys=Arrays.stream(ingredient.getItems()).map(AEItemKey::of).map(k->(AEKey)k).distinct().toList();
        // Crafting remainders require an explicit equation, not ingredient disappearance.
        for(var stack:ingredient.getItems())if(stack.hasCraftingRemainingItem())throw new IllegalArgumentException();
        return new TierRecipeCatalog.Input(keys,count);
    }
    private static void readInputs(Level level,JsonElement value,List<TierRecipeCatalog.Input> out){
        if(value.isJsonArray()){for(var child:value.getAsJsonArray())readInputs(level,child,out);return;}
        JsonElement ingredient=value;long count=1;
        if(value.isJsonObject()){
            var object=value.getAsJsonObject();
            if(object.has("fluid")||object.has("fluid_tag")){readFluidInputs(level,value,out);return;}
            if(object.has("ingredient")){
                for(var key:object.keySet())if(!Set.of("ingredient","count","amount").contains(key))throw new IllegalArgumentException();
                ingredient=object.get("ingredient");count=exactLong(object,"count",exactLong(object,"amount",1));
            }else{
                var copy=object.deepCopy();count=exactLong(copy,"count",exactLong(copy,"amount",1));copy.remove("count");copy.remove("amount");
                ingredient=copy;
            }
        }
        validateIngredient(ingredient);
        out.add(itemIngredient(Ingredient.CODEC.parse(level.registryAccess().createSerializationContext(JsonOps.INSTANCE),ingredient).getOrThrow(),count));
    }
    private static void validateIngredient(JsonElement value){
        if(value.isJsonArray()){for(var child:value.getAsJsonArray())validateIngredient(child);return;}
        if(!value.isJsonObject())throw new IllegalArgumentException();
        for(var key:value.getAsJsonObject().keySet())if(!Set.of("item","tag").contains(key))throw new IllegalArgumentException();
    }
    private static void readFluidInputs(Level level,JsonElement value,List<TierRecipeCatalog.Input> out){
        if(value.isJsonArray()){for(var child:value.getAsJsonArray())readFluidInputs(level,child,out);return;}
        var object=value.getAsJsonObject();if(object.entrySet().isEmpty())return;
        if(object.has("id")){
            for(var key:object.keySet())if(!Set.of("id","amount","components").contains(key))throw new IllegalArgumentException();
            var fluid=FluidStack.CODEC.parse(level.registryAccess().createSerializationContext(JsonOps.INSTANCE),object).getOrThrow();
            if(!fluid.isEmpty())out.add(new TierRecipeCatalog.Input(List.of(AEFluidKey.of(fluid)),fluid.getAmount()));return;
        }
        long amount=exactLong(object,"amount",0);if(amount<0)throw new IllegalArgumentException();
        for(var key:object.keySet())if(!Set.of("amount","ingredient","fluid","tag").contains(key))throw new IllegalArgumentException();
        var ingredient=object.has("ingredient")?object.get("ingredient"):object.deepCopy();
        if(ingredient.isJsonObject()){ingredient=ingredient.deepCopy();ingredient.getAsJsonObject().remove("amount");}
        if(!ingredient.isJsonObject())throw new IllegalArgumentException();
        for(var key:ingredient.getAsJsonObject().keySet())if(!Set.of("fluid","tag").contains(key))throw new IllegalArgumentException();
        var parsed=FluidIngredient.CODEC.parse(level.registryAccess().createSerializationContext(JsonOps.INSTANCE),ingredient).getOrThrow();
        if(amount==0){if(!parsed.isEmpty())throw new IllegalArgumentException();return;}
        var keys=Arrays.stream(parsed.getStacks()).map(AEFluidKey::of).map(k->(AEKey)k).distinct().toList();
        if(keys.isEmpty())throw new IllegalArgumentException();out.add(new TierRecipeCatalog.Input(keys,amount));
    }
    private static void readOutputs(Level level,JsonElement value,List<GenericStack> out,boolean fluid){
        if(value.isJsonArray()){for(var child:value.getAsJsonArray())readOutputs(level,child,out,fluid);return;}
        if(value.isJsonObject()&&value.getAsJsonObject().entrySet().isEmpty())return;
        if(value.isJsonObject()&&value.getAsJsonObject().has("#t")){
            for(var key:value.getAsJsonObject().keySet())if(!Set.of("#t","#","id","components").contains(key))throw new IllegalArgumentException();
            var stack=GenericStack.CODEC.parse(level.registryAccess().createSerializationContext(JsonOps.INSTANCE),value).getOrThrow();
            if(stack.amount()<=0)throw new IllegalArgumentException();out.add(stack);return;
        }
        if(fluid){
            if(!value.isJsonObject())throw new IllegalArgumentException();
            for(var key:value.getAsJsonObject().keySet())if(!Set.of("id","amount","components").contains(key))throw new IllegalArgumentException();
            var stack=FluidStack.CODEC.parse(level.registryAccess().createSerializationContext(JsonOps.INSTANCE),value).getOrThrow();if(!stack.isEmpty())out.add(new GenericStack(AEFluidKey.of(stack),stack.getAmount()));return;
        }
        if(value.isJsonObject())for(var key:value.getAsJsonObject().keySet())if(!Set.of("id","count","components").contains(key))throw new IllegalArgumentException();
        long count=1;var item=value;
        if(value.isJsonObject()){var copy=value.getAsJsonObject().deepCopy();count=exactLong(copy,"count",1);copy.addProperty("count",1);item=copy;}
        var stack=ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(JsonOps.INSTANCE),item).getOrThrow();
        if(stack.isEmpty()||count<=0)throw new IllegalArgumentException();out.add(new GenericStack(AEItemKey.of(stack),count));
    }
    private ServerInstantRecipes(){}
}
