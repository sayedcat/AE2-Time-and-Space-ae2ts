package org.ae2ts.ae2ts.crafting.memory;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.*;
import appeng.api.stacks.*;

/** Only server recipe identifiers are stored, never client-declared ingredients or outputs. */
public final class RecipeMemory {
 public static final String TAG="Ae2tsRecipeMemory";
 public static void prune(ServerPlayer player,appeng.api.networking.crafting.ICraftingService service){
  var remove=new HashSet<ResourceLocation>();for(var id:ids(player)){var r=player.level().getRecipeManager().byKey(id).orElse(null);if(r!=null&&!service.getCraftingFor(AEItemKey.of(r.value().getResultItem(player.registryAccess()))).isEmpty())remove.add(id);}
  if(remove.isEmpty())return;var list=new ListTag();ids(player).stream().filter(id->!remove.contains(id)).forEach(id->list.add(StringTag.valueOf(id.toString())));player.getPersistentData().put(TAG,list);MemoryNetwork.send(player);
 }
 public static List<ResourceLocation> ids(ServerPlayer player){var list=player.getPersistentData().getList(TAG,Tag.TAG_STRING);return list.stream().map(t->ResourceLocation.tryParse(t.getAsString())).filter(Objects::nonNull).limit(512).toList();}
 public static void toggle(ServerPlayer player,ResourceLocation id){
  var recipe=player.level().getRecipeManager().byKey(id).orElse(null);if(recipe==null||!(recipe.value() instanceof CraftingRecipe crafting)||!crafting.canCraftInDimensions(3,3))return;
  var ids=new ArrayList<>(ids(player));if(!ids.remove(id)){if(ids.size()>=512)return;var output=recipe.value().getResultItem(player.registryAccess());ids.removeIf(old->player.level().getRecipeManager().byKey(old).map(r->net.minecraft.world.item.ItemStack.isSameItemSameComponents(output,r.value().getResultItem(player.registryAccess()))).orElse(false));ids.add(id);}var list=new ListTag();ids.forEach(r->list.add(StringTag.valueOf(r.toString())));player.getPersistentData().put(TAG,list);
 }
 public static Map<AEItemKey,RecipeHolder<CraftingRecipe>> recipes(ServerPlayer player){
  var result=new LinkedHashMap<AEItemKey,RecipeHolder<CraftingRecipe>>();
  for(var id:ids(player)){var holder=player.level().getRecipeManager().byKey(id).orElse(null);if(holder!=null&&holder.value() instanceof CraftingRecipe recipe&&recipe.canCraftInDimensions(3,3)){
   var stack=recipe.getResultItem(player.registryAccess());if(!stack.isEmpty())result.put(AEItemKey.of(stack),new RecipeHolder<>(id,recipe));
  }}return result;
 }
 private RecipeMemory(){}
}
