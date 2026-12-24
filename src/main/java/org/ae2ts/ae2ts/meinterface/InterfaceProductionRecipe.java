package org.ae2ts.ae2ts.meinterface;
import java.util.*;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import appeng.api.stacks.AEItemKey;

public record InterfaceProductionRecipe(String kind,List<String> targets,int tier,String form,
        long timeMb,long amount,long markerPerItem,int interval,List<String> results,int priority)
        implements Recipe<SingleRecipeInput> {
 public static final MapCodec<InterfaceProductionRecipe> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
  Codec.STRING.fieldOf("kind").forGetter(InterfaceProductionRecipe::kind),
  Codec.STRING.listOf().optionalFieldOf("targets",List.of()).forGetter(InterfaceProductionRecipe::targets),
  Codec.intRange(0,2).fieldOf("tier").forGetter(InterfaceProductionRecipe::tier),
  Codec.STRING.optionalFieldOf("form","both").forGetter(InterfaceProductionRecipe::form),
  Codec.LONG.validate(v->v>=0?DataResult.success(v):DataResult.error(()->"Negative value")).fieldOf("time_mb").forGetter(InterfaceProductionRecipe::timeMb),
  Codec.LONG.validate(v->v>=1&&v<=Integer.MAX_VALUE?DataResult.success(v):DataResult.error(()->"Invalid amount")).fieldOf("amount").forGetter(InterfaceProductionRecipe::amount),
  Codec.LONG.validate(v->v>=0?DataResult.success(v):DataResult.error(()->"Negative value")).optionalFieldOf("marker_per_item",0L).forGetter(InterfaceProductionRecipe::markerPerItem),
  Codec.intRange(1,1200000).optionalFieldOf("interval_ticks",10).forGetter(InterfaceProductionRecipe::interval),
  Codec.STRING.listOf().optionalFieldOf("results",List.of()).forGetter(InterfaceProductionRecipe::results),
  Codec.INT.optionalFieldOf("priority",0).forGetter(InterfaceProductionRecipe::priority)
 ).apply(i,InterfaceProductionRecipe::new));
 public InterfaceProductionRecipe {
  targets=List.copyOf(targets);results=List.copyOf(results);
  if(!Set.of("mother","crop","spawner","condenser","ores","collapse_time").contains(kind)||!Set.of("both","block","part").contains(form)
      ||results.size()>20||targets.size()>4096||markerPerItem>0&&!kind.equals("mother")||tier<0||tier>2||timeMb<0||amount<1||amount>Integer.MAX_VALUE||markerPerItem<0||markerPerItem>Long.MAX_VALUE/amount||interval<1||interval>1200000)
   throw new IllegalArgumentException("Invalid interface production recipe");
  for(var id:targets)ResourceLocation.parse(id.startsWith("#")?id.substring(1):id);
  for(var id:results)ResourceLocation.parse(id);
 }
 public boolean matchesHost(TimeTechInterfaceHost host){return tier==(host.timeLogic().units()==8192?2:host.timeLogic().units()==4096?1:0)
   &&(form.equals("both")||form.equals(host instanceof TimeTechInterfacePart?"part":"block"));}
 public boolean target(BlockState state){return targets.isEmpty()||targets.stream().anyMatch(id->id.startsWith("#")
  ?state.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,ResourceLocation.parse(id.substring(1))))
  :BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(ResourceLocation.parse(id)));}
 public List<AEItemKey> products(List<AEItemKey> fallback){return results.isEmpty()?fallback:results.stream().map(ResourceLocation::parse)
   .filter(BuiltInRegistries.ITEM::containsKey).map(BuiltInRegistries.ITEM::get).filter(i->i!=Items.AIR).map(AEItemKey::of).distinct().toList();}
 @Override public boolean matches(SingleRecipeInput in,Level l){return false;}
 @Override public ItemStack assemble(SingleRecipeInput in,HolderLookup.Provider r){return getResultItem(r);}
 @Override public ItemStack getResultItem(HolderLookup.Provider r){return results.isEmpty()?ItemStack.EMPTY:new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(results.getFirst())));}
 @Override public boolean canCraftInDimensions(int w,int h){return true;}
 @Override public boolean isSpecial(){return true;}
 @Override public RecipeSerializer<?> getSerializer(){return InterfaceProductionRecipes.SERIALIZER.get();}
 @Override public RecipeType<?> getType(){return InterfaceProductionRecipes.TYPE.get();}
 public static final class Serializer implements RecipeSerializer<InterfaceProductionRecipe>{
  public MapCodec<InterfaceProductionRecipe> codec(){return CODEC;}
  public StreamCodec<RegistryFriendlyByteBuf,InterfaceProductionRecipe> streamCodec(){return new StreamCodec<>(){
   public InterfaceProductionRecipe decode(RegistryFriendlyByteBuf b){return new InterfaceProductionRecipe(b.readUtf(),b.readList(buf->buf.readUtf()),b.readVarInt(),b.readUtf(),b.readVarLong(),b.readVarLong(),b.readVarLong(),b.readVarInt(),b.readList(buf->buf.readUtf()),b.readInt());}
   public void encode(RegistryFriendlyByteBuf b,InterfaceProductionRecipe r){b.writeUtf(r.kind);b.writeCollection(r.targets,(buf,v)->buf.writeUtf(v));b.writeVarInt(r.tier);b.writeUtf(r.form);b.writeVarLong(r.timeMb);b.writeVarLong(r.amount);b.writeVarLong(r.markerPerItem);b.writeVarInt(r.interval);b.writeCollection(r.results,(buf,v)->buf.writeUtf(v));b.writeInt(r.priority);}
  };}
 }
}
