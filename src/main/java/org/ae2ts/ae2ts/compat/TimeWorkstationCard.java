package org.ae2ts.ae2ts.compat;

import java.lang.reflect.Proxy;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import appeng.api.stacks.GenericStack;
import org.ae2ts.ae2ts.machine.*;

public final class TimeWorkstationCard {
 public static void register(){
  if(!net.neoforged.fml.ModList.get().isLoaded("neoecoae"))return;
  try{
   var modules=Class.forName("cn.dancingsnow.neoecoae.api.workstation.ECOWorkstationModules");
   var module=Class.forName(modules.getName()+"$Module");
   var types=Set.of(id("batch"),id("time_injection"),id("time_engraving"));
   Object description=module.getConstructors()[0].newInstance(id("time_tech"),id("time_integration_work_card"),types,
    Component.translatable("item.ae2ts.time_integration_work_card"),Component.literal("Time Tech"),0xD9C373,id("textures/item/time_integration_work_card.png"),null,id("block/time_workstation_off"),id("block/time_workstation_on"));
   modules.getMethod("register",int.class,module).invoke(null,100,description);
   var adapters=Class.forName("cn.dancingsnow.neoecoae.api.workstation.ECOWorkstationRecipeAdapters");
   var adapter=Class.forName(adapters.getName()+"$Adapter");
   for(var type:types){
    Object proxy=Proxy.newProxyInstance(adapter.getClassLoader(),new Class<?>[]{adapter},(p,m,args)->{
     if(m.getName().equals("adapt"))return adapt(type,(RecipeHolder<?>)args[0]);
     if(m.getName().equals("toString"))return "AE2TS time recipe adapter";
     if(m.getName().equals("hashCode"))return System.identityHashCode(p);
     if(m.getName().equals("equals"))return p==args[0];return null;
    });
    adapters.getMethod("register",ResourceLocation.class,int.class,ResourceLocation.class,adapter).invoke(null,id("workstation/"+type.getPath()),100,type,proxy);
   }
  }catch(ReflectiveOperationException|LinkageError e){throw new IllegalStateException("Unsupported ECO workstation extension API",e);}
 }
 private static Object adapt(ResourceLocation type,RecipeHolder<?> holder)throws ReflectiveOperationException{
  List<SizedIngredient> inputs;net.minecraft.world.item.ItemStack output;int ticks,tier;double fe;long time=0;
  var recipe=holder.value();
  if(recipe instanceof BatchRecipe b){inputs=b.inputs().stream().map(i->new SizedIngredient(i.ingredient(),i.count())).toList();output=b.result().copy();ticks=b.ticks();tier=MachineTier.level(b.machine());fe=b.energy();time=b.time();}
  else if(recipe instanceof org.ae2ts.ae2ts.injector.TimeInjectionRecipe b){inputs=List.of(new SizedIngredient(b.ingredient(),1));output=b.result().copy();ticks=b.ticks();tier=1;fe=org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity.TASK_ENERGY_FE;}
  else if(recipe instanceof org.ae2ts.ae2ts.engraver.TimeEngravingRecipe b){inputs=List.of(new SizedIngredient(b.ingredient(),1));output=b.result().copy();ticks=b.ticks();tier=2;fe=org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity.TASK_ENERGY_FE;}
  else throw new IllegalArgumentException("Unsupported time recipe");
  int duration=MachineTier.duration(ticks,tier,3);
  long energy=(long)Math.ceil(MachineRecipeEnergy.reducedFE(fe));
  var displayClass=Class.forName("cn.dancingsnow.neoecoae.recipe.IntegratedWorkingStationRecipe");
  Object display=Arrays.stream(displayClass.getConstructors()).filter(c->c.getParameterCount()==6).findFirst().orElseThrow().newInstance(inputs,new net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient(net.neoforged.neoforge.fluids.crafting.FluidIngredient.empty(),1),output,FluidStack.EMPTY,0,duration);
  var extra=time==0?List.<GenericStack>of():List.of(new GenericStack(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,time));
  var result=Class.forName("cn.dancingsnow.neoecoae.recipe.LargeWorkstationRecipe");
  return Arrays.stream(result.getConstructors()).filter(c->c.getParameterCount()==10).findFirst().orElseThrow().newInstance(holder.id(),display,0L,extra,type,List.of(),List.of(),duration,energy,false);
 }
 public static boolean consumer(Object host){
  if(!host.getClass().getName().equals("cn.dancingsnow.neoecoae.blocks.entity.ECOLargeIntegratedWorkingStationBlockEntity"))return false;
  try{Object module=org.ae2ts.ae2ts.crafting.MachineReflection.call(host,"getInstalledModuleDescription");return module!=null&&id("time_tech").equals(org.ae2ts.ae2ts.crafting.MachineReflection.call(module,"id"));}catch(IllegalStateException e){return false;}
 }
 private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("ae2ts",path);}
 private TimeWorkstationCard(){}
}
