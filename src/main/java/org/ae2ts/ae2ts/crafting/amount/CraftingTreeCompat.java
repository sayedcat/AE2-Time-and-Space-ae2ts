package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.stacks.GenericStack;
import appeng.menu.me.crafting.CraftingPlanSummary;
import java.util.*;

/** Optional AE2CT display adapter. Never alters the executable plan or its quantities. */
public final class CraftingTreeCompat {
 private static final String API="com.neuvillette.ae2ct.api.";
 public static void attach(ExactPlanSummary summary){
  if(!net.neoforged.fml.ModList.get().isLoaded("ae2ct")||!nativeTreeSafe(summary))return;
  try{
   var loader=CraftingPlanSummary.class.getClassLoader();var view=Class.forName(API+"ICraftingPlanSummary",false,loader);
   var helper=Class.forName(API+"RecipeHelper",false,loader);var recipe=Class.forName(API+"RecipeHelper$Recipe",false,loader);
   var constructor=recipe.getConstructor(List.class,List.class,Long.class);var graph=summary.cycles();var recipes=new ArrayList<Object>();
   for(var r:graph.recipes()){
    if(r.executions().equals("0"))continue;
    var inputs=new ArrayList<GenericStack>();var outputs=new ArrayList<GenericStack>();
    for(var in:r.inputs())if(!in.alternative())inputs.add(new GenericStack(graph.materials().get(in.material()),Long.parseLong(in.amount())));
    for(var out:r.outputs())outputs.add(new GenericStack(graph.materials().get(out.material()),Long.parseLong(out.amount())));
    recipes.add(constructor.newInstance(inputs,outputs,Long.valueOf(r.executions())));
   }
   var data=helper.getConstructor(GenericStack.class,List.class).newInstance(new GenericStack(summary.target(),ExactCount.of(OrderAmount.parse(summary.expression())).asLong().orElseThrow()),recipes);
   view.getMethod("setJob",helper).invoke(summary,data);
  }catch(ReflectiveOperationException|IllegalArgumentException failure){
   org.slf4j.LoggerFactory.getLogger("AE2TS/AE2CT").warn("Cannot attach optional crafting tree display",failure);
  }
 }
 public static boolean nativeTreeSafe(ExactPlanSummary summary){
  if(summary.target()==null||summary.cycles().cyclic()||summary.cycles().truncated())return false;
  try{
   if(ExactCount.of(OrderAmount.parse(summary.expression())).asLong().orElseThrow()<=0)return false;
   for(var row:summary.getEntries()){row.getMissingAmount();row.getStoredAmount();row.getCraftAmount();}
   for(var r:summary.cycles().recipes()){
    if(r.executions().equals("0"))continue;
    long times=Long.parseLong(r.executions());if(times<=0)return false;
    for(var in:r.inputs()){if(in.alternative())return false;Math.multiplyExact(Long.parseLong(in.amount()),times);}
    for(var out:r.outputs())Math.multiplyExact(Long.parseLong(out.amount()),times);
   }return true;
  }catch(RuntimeException unsafe){return false;}
 }
 private CraftingTreeCompat(){}
}
