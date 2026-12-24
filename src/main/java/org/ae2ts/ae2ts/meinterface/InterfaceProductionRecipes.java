package org.ae2ts.ae2ts.meinterface;
import java.util.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.*;
public final class InterfaceProductionRecipes {
 private static final DeferredRegister<RecipeType<?>> TYPES=DeferredRegister.create(Registries.RECIPE_TYPE,"ae2ts");
 private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS=DeferredRegister.create(Registries.RECIPE_SERIALIZER,"ae2ts");
 public static final DeferredHolder<RecipeType<?>,RecipeType<InterfaceProductionRecipe>> TYPE=TYPES.register("interface_production",()->new RecipeType<>(){});
 public static final DeferredHolder<RecipeSerializer<?>,InterfaceProductionRecipe.Serializer> SERIALIZER=SERIALIZERS.register("interface_production",InterfaceProductionRecipe.Serializer::new);
 public static void register(net.neoforged.bus.api.IEventBus bus){TYPES.register(bus);SERIALIZERS.register(bus);}
 private record Cached(long tick,List<RecipeHolder<InterfaceProductionRecipe>> recipes){}
 private static final Map<RecipeManager,Cached> CACHE=new WeakHashMap<>();
 public static synchronized List<RecipeHolder<InterfaceProductionRecipe>> all(Level l){var manager=l.getRecipeManager();var cached=CACHE.get(manager);if(cached!=null&&cached.tick()==l.getGameTime())return cached.recipes();var recipes= l.getRecipeManager().getAllRecipesFor(TYPE.get()).stream().sorted(Comparator.<RecipeHolder<InterfaceProductionRecipe>>comparingInt(r->r.value().priority()).reversed().thenComparing(r->r.id().toString())).toList();CACHE.put(manager,new Cached(l.getGameTime(),recipes));return recipes;}
 public static InterfaceProductionRecipe find(TimeTechInterfaceHost host,String kind,BlockState target){var level=host.getBlockEntity().getLevel();if(level==null)return null;for(var h:all(level)){var r=h.value();if(r.kind().equals(kind)&&r.matchesHost(host)&&r.target(target))return r;}return null;}
 public static boolean due(InterfaceProductionRecipe r,long now){return r!=null&&Math.floorMod(now,r.interval())==0;}
}
