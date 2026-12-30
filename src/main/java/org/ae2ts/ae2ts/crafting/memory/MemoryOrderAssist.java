package org.ae2ts.ae2ts.crafting.memory;

import java.util.*;
import appeng.api.stacks.*;
import appeng.api.crafting.*;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.menu.me.crafting.CraftConfirmMenu;
import appeng.menu.me.crafting.CraftingPlanSummary;
import net.minecraft.server.level.ServerPlayer;
import org.ae2ts.ae2ts.crafting.amount.*;

/** Per-player terminal assistance, never published to the network crafting service. */
public final class MemoryOrderAssist {
 private static final Map<ServerPlayer,appeng.menu.AEBaseMenu> ORIGINS=new WeakHashMap<>();
 public record Prepared(ExactCraftingPlan plan,Map<AEItemKey,Long> requirements,Map<AEKey,Long> prerequisites){}
 private static final Map<CraftConfirmMenu,Prepared> PLANS=new WeakHashMap<>();
 public static void capture(ServerPlayer p){if(MemoryCrafting.supported(p.containerMenu))ORIGINS.put(p,(appeng.menu.AEBaseMenu)p.containerMenu);else ORIGINS.remove(p);}
 public static Prepared prepared(CraftConfirmMenu menu){return PLANS.get(menu);}
 public static void discard(CraftConfirmMenu menu){PLANS.remove(menu);}
 private static long quantity(ExactCount count){
  return count.asLong().orElseThrow(()->new ArithmeticException("Memory ingredient exceeds the terminal quantity limit"));
 }

 /** Combine the terminal-only steps with the active planner's presentation, never its CPU submission. */
 public static CraftingPlanSummary summary(CraftConfirmMenu menu, ICraftingPlan nativePlan, CraftingPlanSummary original) {
  discard(menu);
  if(nativePlan==null || !nativePlan.simulation())return original;
  var exact=original instanceof ExactPlanSummary summary ? summary : null;
  boolean timed=exact!=null && exact.timePlanning();
  try {
   var prepared=prepare(menu,nativePlan,timed);
   if(prepared==null)return original;
   var grid=PlanningPatterns.grid(menu);
   if(grid==null)return original;
   var graph=timed ? PlanCycleGraph.from(prepared.plan(),grid.getCraftingService()::getCraftingFor)
                   : PlanCycleGraph.from(prepared.plan());
   var expression=exact!=null ? exact.expression() : Long.toString(nativePlan.finalOutput().amount());
   var combined=ExactPlanSummary.from(prepared.plan(),expression,graph);
   if(timed)combined.asTimePlan();
   if(exact!=null && exact.instantCompletion())combined.asInstantCompletion();
   for(var row:combined.getEntries()){
    if(row instanceof ExactPlanSummary.Entry entry)entry.memoryCrafting=prepared.requirements().containsKey(row.getWhat());
   }
   combined.validatePacketSize(menu.getLevel().registryAccess());
   PLANS.put(menu,prepared);
   PlannerDebug.note(menu,"记忆辅助可补齐 "+prepared.requirements().size()+" 种中间材料");
   menu.setAutoStart(false);
   return combined;
  } catch(IllegalArgumentException | ArithmeticException failure) {
   org.slf4j.LoggerFactory.getLogger("ae2ts.memory").debug("Memory assistance unavailable",failure);
   return original;
  }
 }
 private static Prepared prepare(CraftConfirmMenu menu,ICraftingPlan nativePlan,boolean timed){
  if(!(menu.getPlayer() instanceof ServerPlayer player))return null;
  var origin=ORIGINS.get(player);if(origin==null||!MemoryCrafting.supported(origin)||origin.getTarget()!=menu.getTarget())return null;
  var terminal=(appeng.helpers.ICraftingGridMenu)origin;var node=terminal.getGridNode();if(node==null||!node.isActive())return null;
  var service=node.getGrid().getCraftingService();RecipeMemory.prune(player,service);
  if(service.getCraftingFor(nativePlan.finalOutput().what()).isEmpty())return null;
  var recipes=RecipeMemory.recipes(player);if(recipes.isEmpty())return null;
  var memories=new LinkedHashMap<AEKey,List<IPatternDetails>>();var definitions=new HashMap<AEItemKey,AEItemKey>();
  for(var entry:recipes.entrySet()){
   var ingredients=appeng.util.CraftingRecipeUtil.ensure3by3CraftingMatrix(entry.getValue().value());var stacks=new net.minecraft.world.item.ItemStack[9];
   for(int i=0;i<9;i++)stacks[i]=ingredients.get(i).isEmpty()?net.minecraft.world.item.ItemStack.EMPTY:ingredients.get(i).getItems()[0].copyWithCount(1);
   var encoded=PatternDetailsHelper.encodeCraftingPattern(entry.getValue(),stacks,entry.getKey().toStack(entry.getValue().value().getResultItem(player.registryAccess()).getCount()),true,false);
   var pattern=PatternDetailsHelper.decodePattern(encoded,player.level());if(pattern==null)continue;
   memories.put(entry.getKey(),List.of(pattern));definitions.put(pattern.getDefinition(),entry.getKey());
  }
  var source=new ExactCraftingPlanner.Source(){
   public long available(AEKey key){
    var source=origin.getActionSource();
    return org.ae2ts.ae2ts.storage.TimeCraftingAccess.call(key,source,()->
      node.getGrid().getStorageService().getInventory().extract(key,Long.MAX_VALUE,appeng.api.config.Actionable.SIMULATE,source));
   }
   public List<IPatternDetails> patterns(AEKey key){var real=List.copyOf(service.getCraftingFor(key));return real.isEmpty()?memories.getOrDefault(key,List.of()):real;}
   public boolean canEmit(AEKey key){return service.canEmitFor(key);}
   public net.minecraft.world.level.Level level(){return player.level();}
  };
  if(!timed || !TimePlanning.available(node.getGrid())){
   // AE has already chosen the network recipes. Only fill the actual missing intermediates.
   return assistNative(nativePlan,memories,source,service);
  }
  var exact=new ExactCraftingPlanner(source,timed).plan(nativePlan.finalOutput().what(),ExactCount.of(nativePlan.finalOutput().amount()));
  if(exact.simulation())return null;
  var needs=new LinkedHashMap<AEItemKey,Long>();
  exact.tasks().forEach((pattern,times)->{
   var key=definitions.get(pattern.getDefinition());
   if(key!=null)needs.merge(key,quantity(times.multiply(pattern.getPrimaryOutput().amount())),Math::addExact);
  });
  if(needs.isEmpty())return null;
  var reserved=new HashMap<AEKey,Long>();var prerequisites=new LinkedHashMap<AEKey,Long>();
  var manualOnly=new ExactCraftingPlanner.Source(){
   public long available(AEKey key){return Math.max(0,source.available(key)-reserved.getOrDefault(key,0L));}
   public List<IPatternDetails> patterns(AEKey key){return memories.getOrDefault(key,List.of());}
   public boolean canEmit(AEKey key){return false;}
   public net.minecraft.world.level.Level level(){return player.level();}
  };
  for(var need:needs.entrySet()){
   var manual=new ExactCraftingPlanner(manualOnly).plan(need.getKey(),ExactCount.of(need.getValue()));
   manual.used().forEach((key,n)->reserved.merge(key,quantity(n),Math::addExact));
   manual.missing().forEach((key,n)->prerequisites.merge(key,quantity(n),Math::addExact));
  }
  for(var key:prerequisites.keySet())if(service.getCraftingFor(key).isEmpty())return null;
  return new Prepared(exact,Collections.unmodifiableMap(new LinkedHashMap<>(needs)),Map.copyOf(prerequisites));
 }
 /** Count private terminal operations only. Never search or replace the network recipe tree. */
 private static Prepared assistNative(ICraftingPlan nativePlan,Map<AEKey,List<IPatternDetails>> memories,
                                      ExactCraftingPlanner.Source stock,appeng.api.networking.crafting.ICraftingService service){
  var original=ExactPlanBridge.fromAePlan(nativePlan);
  if(original.missing().isEmpty() || !memories.keySet().containsAll(original.missing().keySet()))return null;
  var needs=new LinkedHashMap<AEItemKey,Long>();
  var prerequisites=new LinkedHashMap<AEKey,Long>();
  var used=new LinkedHashMap<>(original.used());
  var tasks=new LinkedHashMap<>(original.tasks());
  var surplus=new HashMap<AEKey,Long>();
  var path=new HashSet<AEKey>();
  class Terminal {
   int remaining=4096;
   long free(AEKey key){
    return Math.max(0,stock.available(key)-quantity(used.getOrDefault(key,ExactCount.ZERO)));
   }
   boolean supply(AEKey key,long amount,boolean root){
    if(--remaining<0||path.size()>=32||path.contains(key))return false;
    long extra=Math.min(amount,surplus.getOrDefault(key,0L));
    if(extra>0){surplus.merge(key,-extra,Long::sum);amount-=extra;}
    if(!root){
     long held=Math.min(amount,free(key));
     if(held>0){used.merge(key,ExactCount.of(held),ExactCount::add);amount-=held;}
    }
    if(amount==0)return true;
    var recipes=memories.get(key);
    if(recipes==null){
     if(service.getCraftingFor(key).isEmpty())return false;
     prerequisites.merge(key,amount,Math::addExact);
     return true;
    }
    if(!(key instanceof AEItemKey item))return false;
    var pattern=recipes.getFirst();
    long batch=pattern.getPrimaryOutput().amount();
    long times=Math.ceilDiv(amount,batch),produced=Math.multiplyExact(times,batch);
    path.add(key);
    for(var input:pattern.getInputs()){
     GenericStack choice=null;
     int best=0;
     for(var candidate:input.getPossibleInputs()){
      var ingredient=candidate.what();
      if(!input.isValid(ingredient,stock.level()))continue;
      int rank=surplus.getOrDefault(ingredient,0L)>0 || free(ingredient)>0 ? 3
              : memories.containsKey(ingredient) ? 2 : service.getCraftingFor(ingredient).isEmpty() ? 0 : 1;
      if(rank>best){choice=candidate;best=rank;}
      if(best==3)break;
     }
     if(choice==null||!supply(choice.what(),Math.multiplyExact(times,
             Math.multiplyExact(input.getMultiplier(),choice.amount())),false))return false;
    }
    path.remove(key);
    if(produced>amount)surplus.merge(key,produced-amount,Math::addExact);
    needs.merge(item,produced,Math::addExact);
    tasks.merge(pattern,ExactCount.of(times),ExactCount::add);
    return true;
   }
  }
  var terminal=new Terminal();
  for(var entry:original.missing().entrySet())
   if(!terminal.supply(entry.getKey(),quantity(entry.getValue()),true))return null;
  var combined=new ExactCraftingPlan(original.output(),original.amount(),original.bytes(),used,Map.of(),
          original.emitted(),tasks,Map.of(),original.multiplePaths());
  return new Prepared(combined,Collections.unmodifiableMap(needs),Map.copyOf(prerequisites));
 }

 public static boolean begin(CraftConfirmMenu menu){
  if(((PlanningPatternMenu)menu).ae2ts$patternsDirty())return false;
  var prepared=PLANS.remove(menu);if(prepared==null)return false;var player=(ServerPlayer)menu.getPlayer();var origin=ORIGINS.get(player);
  if(origin==null||!MemoryCrafting.supported(origin))return true;
  if(origin.getTarget()!=menu.getTarget()||!menu.isValidMenu()||!menu.stillValid(player)||player.containerMenu!=menu)return true;
  var target=prepared.plan.output();
  var amount=prepared.plan.amount();
  var locator=menu.getLocator();
  boolean explicit=((ExactOrderConfirmation)menu).ae2ts$currentExactPlan()!=null;
  String expression=menu.getPlan() instanceof ExactPlanSummary summary ? summary.expression() : amount.display();
  PlannerDebug.assist(menu,prepared.requirements,prepared.prerequisites.size());
  menu.getHost().returnToMainMenu(player,menu);
  if(!MemoryCrafting.supported(player.containerMenu)){PlannerDebug.assistanceStopped(player,null);return true;}
  var terminal=(appeng.menu.AEBaseMenu)player.containerMenu;
  Runnable finish=()->{
   if(locator==null){PlannerDebug.assistanceStopped(player,null);return;}appeng.menu.MenuOpener.open(CraftConfirmMenu.TYPE,player,locator);
   if(player.containerMenu instanceof CraftConfirmMenu confirm){
    PlannerDebug.resume(player,confirm);
    confirm.setAutoStart(true);
    long count=amount.asLong().orElse(Long.MAX_VALUE);
    if(explicit || count>Integer.MAX_VALUE){
     ((ExactOrderConfirmation)confirm).ae2ts$planExact(target,amount,expression);
    }else{
     confirm.planJob(target,Math.toIntExact(count),appeng.api.networking.crafting.CalculationStrategy.REPORT_MISSING_ITEMS);
    }
   }else PlannerDebug.assistanceStopped(player,null);
  };
  MemoryPrerequisites.begin(player,terminal,prepared.prerequisites,()->MemoryCrafting.assist(player,terminal,prepared.requirements,finish));return true;
 }
 private MemoryOrderAssist(){}
}
