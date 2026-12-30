package org.ae2ts.ae2ts.spatial;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern;
import appeng.crafting.execution.*;
import appeng.crafting.inv.ListCraftingInventory;
import appeng.me.service.CraftingService;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.block.AccessPortBlockEntity;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.mixin.*;

/** Server-side material conversion; quantities are arithmetic, never an operation loop bound. */
public final class EquivalentMatter {
    private static final int MAX_STEPS=512;
    private EquivalentMatter(){}
    public record Step(KeyCounter inputs,KeyCounter products){}
    public static SpatialCraftingEngine route(IGrid grid,IPatternDetails pattern){
        if(!SpatialPatternRules.supports(pattern))return null;
        for(var provider:((CraftingService)grid.getCraftingService()).getProviders(pattern))
            if(provider instanceof SpatialCraftingEngine engine&&engine.instantReady(false)
                    &&engine.getAvailablePatterns().contains(pattern))return engine;
        return null;
    }
    public static boolean available(IGrid grid){
        if(grid==null)return false;
        for(var port:grid.getMachines(AccessPortBlockEntity.class))
            if(port.spatial()!=null&&port.spatial().instantReady(false))return true;
        return false;
    }
    public static Step prepare(IPatternDetails details,Map<AEKey,ExactCount> inventory,Set<AEKey> infinite,Level level){
        if(!SpatialPatternRules.supports(details))return null;
        var scratch=new ListCraftingInventory(k->{});
        inventory.forEach((key,n)->scratch.list.set(key,ExactCpuJob.display(n)));
        for(var key:infinite)scratch.list.set(key,Long.MAX_VALUE);
        var expected=new KeyCounter();var remainders=new KeyCounter();
        var slots=CraftingCpuHelper.extractPatternInputs(details,scratch,level,expected,remainders);
        if(slots==null)return null;
        var consumed=new KeyCounter();for(var slot:slots)consumed.addAll(slot);
        if(consumed.isEmpty())return null;
        var items=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));
        try {
            var pattern=(IMolecularAssemblerSupportedPattern)details;
            pattern.fillCraftingGrid(slots,(index,stack)->items.set(index,stack.copy()));
            for(var slot:slots){slot.removeZeros();if(!slot.isEmpty())return null;}
            var input=CraftingInput.ofPositioned(3,3,items).input();
            net.minecraft.resources.ResourceLocation id=null;
            var def=details.getDefinition();
            var craft=def.get(appeng.api.ids.AEComponents.ENCODED_CRAFTING_PATTERN);
            var stone=def.get(appeng.api.ids.AEComponents.ENCODED_STONECUTTING_PATTERN);
            var smith=def.get(appeng.api.ids.AEComponents.ENCODED_SMITHING_TABLE_PATTERN);
            if(craft!=null)id=craft.recipeId();else if(stone!=null)id=stone.recipeId();else if(smith!=null)id=smith.recipeId();
            var recipe=id==null?null:level.getRecipeManager().byKey(id).map(RecipeHolder::value).orElse(null);
            if(recipe==null)return null;
            if(recipe instanceof CraftingRecipe r&&consumed.keySet().stream().allMatch(k->k instanceof AEItemKey)&&!r.matches(input,level))return null;
            var result=pattern.assemble(input,level);
            // AE's ordinary crafting pattern may return its cached output. Validate against the live recipe as well.
            if(recipe instanceof CraftingRecipe r&&consumed.keySet().stream().allMatch(k->k instanceof AEItemKey))result=r.assemble(input,level.registryAccess());
            var key=AEItemKey.of(result);
            if(key==null||!key.equals(details.getPrimaryOutput().what())||result.getCount()!=details.getPrimaryOutput().amount())return null;
            var products=new KeyCounter();products.add(key,result.getCount());
            for(var stack:pattern.getRemainingItems(input))if(!stack.isEmpty())products.add(AEItemKey.of(stack),stack.getCount());
            // Conversion applies this validated material equation; item quantities never invoke recipe callbacks in a loop.
            return new Step(consumed,products);
        }catch(IllegalArgumentException|IndexOutOfBoundsException invalid){return null;}
    }
    public static ExactCount copies(Step step,Map<AEKey,ExactCount> inventory,Set<AEKey> infinite,ExactCount requested){
        var count=requested;
        for(var in:step.inputs()){
            long cost=in.getLongValue();if(cost<=0)return ExactCount.ZERO;
            if(infinite.contains(in.getKey()))continue;
            var held=inventory.getOrDefault(in.getKey(),ExactCount.ZERO);
            if(held.compareTo(ExactCount.of(cost))<0)return ExactCount.ZERO;
            long net=cost-step.products().get(in.getKey());
            if(net>0)count=count.min(held.subtract(cost).divideFloor(net).add(1));
        }
        return count;
    }
    public static Map<AEKey,ExactCount> apply(Step step,Map<AEKey,ExactCount> inventory,Set<AEKey> infinite,ExactCount copies){
        var result=new LinkedHashMap<>(inventory);
        // Apply net deltas so reusable seeds do not temporarily become a negative inventory.
        var keys=new LinkedHashSet<>(step.inputs().keySet());keys.addAll(step.products().keySet());
        for(var key:keys){
            long input=step.inputs().get(key),output=step.products().get(key);
            if(infinite.contains(key)){if(output>0)ExactCpuJob.add(result,key,copies.multiply(output));}
            else ExactCpuJob.add(result,key,copies.multiply(output-input));
        }
        return result;
    }
    private static Set<AEKey> liveInfinite(IGrid grid,IActionSource source,Set<AEKey> keys){
        var result=new HashSet<AEKey>();var storage=grid.getStorageService().getInventory();
        for(var key:keys)if(storage.extract(key,Long.MAX_VALUE,Actionable.SIMULATE,source)==Long.MAX_VALUE)result.add(key);
        return result;
    }
    public static boolean assemblyAvailable(IGrid grid){
        if(grid==null)return false;
        for(var port:grid.getMachines(AccessPortBlockEntity.class))
            if(port.spatial()!=null&&port.spatial().instantReady(false)&&port.spatial().capacity().assemblers()>=8)return true;
        return false;
    }
    public static boolean canComplete(IGrid grid,ExactCraftingPlan plan){
        return plan!=null&&!plan.simulation()&&!plan.tasks().isEmpty()&&plan.emitted().isEmpty()
                &&plan.tasks().keySet().stream().allMatch(p->route(grid,p)!=null);
    }
    public static boolean order(IGrid grid,IActionSource source,Level level,AEKey output,ExactCount amount){
        if(amount.signum()<=0||!TimePlanning.available(grid)||!available(grid))return false;
        try {
            var snapshot=ExactCraftingPlanner.snapshot(grid,source,level,output);
            while(!snapshot.step()) { }
            var plan=new ExactCraftingPlanner(new ExactCraftingPlanner.Source(){
                public long available(AEKey key){return snapshot.available(key);}
                public List<IPatternDetails> patterns(AEKey key){return snapshot.patterns(key).stream().filter(p->route(grid,p)!=null).toList();}
                public boolean canEmit(AEKey key){return false;}
                public Level level(){return level;}
                public boolean isValid(IPatternDetails.IInput in,AEKey key){return snapshot.isValid(in,key);}
                public AEKey remaining(IPatternDetails.IInput in,AEKey key){return snapshot.remaining(in,key);}
                public AEKey fuzzyInput(IPatternDetails.IInput in){return snapshot.fuzzyInput(in);}
            }).plan(output,amount);
            return settle(grid,source,level,plan);
        }catch(IllegalArgumentException unsupported){return false;}
    }

    /** Execute only the displayed steps. A spatial array is a provider, not a planning CPU. */
    public static boolean settle(IGrid grid,IActionSource source,Level level,ExactCraftingPlan plan){
        if(!canComplete(grid,plan))return false;
        var output=plan.output();
        var amount=plan.amount();
        try {
            var engine=route(grid,plan.tasks().keySet().iterator().next());if(engine==null)return false;
            var providers=new LinkedHashMap<IPatternDetails,SpatialCraftingEngine>();
            var journal=PlannerDebug.settlement(source);
            var stock=new LinkedHashMap<>(plan.used());for(var key:plan.infiniteKeys())stock.remove(key);
            var tasks=new LinkedHashMap<>(plan.tasks());var infinite=liveInfinite(grid,source,plan.infiniteKeys());
            if(!infinite.containsAll(plan.infiniteKeys()))return false;
            int steps=0;
            var witness=plan.schedule().isEmpty()?null:new ExactSchedule.Cursor(plan.schedule());
            while(!tasks.isEmpty()&&steps<MAX_STEPS){
                boolean progressed=false;
                var next=witness==null?null:witness.pattern();
                if(witness!=null&&next==null)return false;
                for(var pattern:witness==null?new ArrayList<>(tasks.keySet()):List.of(next)){
                    if(steps++>=MAX_STEPS)break;
                    var provider=route(grid,pattern);if(provider==null)return false;
                    providers.put(pattern,provider);
                    var step=prepare(pattern,stock,infinite,level);if(step==null)continue;
                    var requested=tasks.getOrDefault(pattern,ExactCount.ZERO);if(witness!=null)requested=requested.min(witness.count());
                    var count=copies(step,stock,infinite,requested);if(count.isZero())continue;
                    stock=new LinkedHashMap<>(apply(step,stock,infinite,count));ExactCpuJob.add(tasks,pattern,count.multiply(-1));progressed=true;
                    if(journal!=null)journal.step(provider,pattern,count,step.inputs());
                    if(witness!=null)witness.dispatched(count);
                }
                if(!progressed)return false;
            }
            if(!tasks.isEmpty()||stock.getOrDefault(output,ExactCount.ZERO).compareTo(amount)<0||!engine.instantReady(true))return false;
            var durable=new LinkedHashMap<>(engine.equivalentReturns());
            stock.forEach((key,n)->ExactCpuJob.add(durable,key,n));
            var storage=grid.getStorageService().getInventory();var extracted=new KeyCounter();
            for(var entry:plan.used().entrySet())if(!infinite.contains(entry.getKey())&&entry.getValue().asLong().isEmpty())return false;
            for(var entry:plan.used().entrySet())if(!infinite.contains(entry.getKey())){
                long wanted=entry.getValue().asLong().orElseThrow();
                long got=storage.extract(entry.getKey(),wanted,Actionable.MODULATE,source);extracted.add(entry.getKey(),got);
                if(got!=wanted){
                    var refund=new LinkedHashMap<AEKey,ExactCount>();
                    for(var held:extracted){long accepted=storage.insert(held.getKey(),held.getLongValue(),Actionable.MODULATE,source);
                        if(accepted<held.getLongValue())refund.put(held.getKey(),ExactCount.of(held.getLongValue()-accepted));}
                    engine.retainEquivalent(refund);return false;
                }
            }
            engine.retainEquivalent(stock);engine.flushEquivalent();
            PlannerDebug.settled(source,plan,providers,journal);
            // Direct conversion has no CPU job to emit AE's usual owner notifications.
            // Keep the terminal's native pin and completion lifecycle for successful player orders.
            source.player().filter(p->p instanceof net.minecraft.server.level.ServerPlayer).ifPresent(p->{
                var player=(net.minecraft.server.level.ServerPlayer)p;
                var id=UUID.randomUUID();long displayed=ExactCpuJob.display(amount);
                player.connection.send(new appeng.core.network.clientbound.CraftingJobStatusPacket(id,output,displayed,displayed,
                        appeng.core.network.clientbound.CraftingJobStatusPacket.Status.STARTED));
                player.connection.send(new appeng.core.network.clientbound.CraftingJobStatusPacket(id,output,displayed,0,
                        appeng.core.network.clientbound.CraftingJobStatusPacket.Status.FINISHED));
            });
            return true;
        }catch(IllegalArgumentException unsupported){return false;}
    }
    public static boolean amount(appeng.menu.me.crafting.CraftAmountMenu menu,ExactCount amount,boolean missing){
        return amount(menu,amount,missing,amount.display());
    }
    public static boolean amount(appeng.menu.me.crafting.CraftAmountMenu menu,ExactCount amount,boolean missing,String expression){
        if(menu.isClientSide()||menu.getPlayer().containerMenu!=menu||!menu.isValidMenu()||!menu.stillValid(menu.getPlayer())||menu.getWhatToCraft()==null)return false;
        var host=menu.getTarget() instanceof appeng.api.networking.security.IActionHost actionHost?actionHost:null;
        var node=host==null?null:host.getActionableNode();if(node==null||!node.isActive())return false;
        var key=menu.getWhatToCraft().what();var grid=node.getGrid();
        if(!assemblyAvailable(grid)||!TimePlanning.available(grid))return false;
        var source=new appeng.me.helpers.PlayerSource(menu.getPlayer(),host);
        if(missing)amount=amount.subtract(Math.max(0,grid.getStorageService().getInventory().extract(key,Long.MAX_VALUE,Actionable.SIMULATE,source))).max(ExactCount.ZERO);
        if(amount.isZero())return false;
        var locator=menu.getLocator();if(locator==null)return false;
        appeng.menu.MenuOpener.open(appeng.menu.me.crafting.CraftConfirmMenu.TYPE,(net.minecraft.server.level.ServerPlayer)menu.getPlayer(),locator);
        if(menu.getPlayer().containerMenu instanceof appeng.menu.me.crafting.CraftConfirmMenu confirmation){
            confirmation.setAutoStart(false);
            ((ExactOrderConfirmation)confirmation).ae2ts$planExact(key,amount,expression);
            confirmation.broadcastChanges();
        }
        return true;
    }
    public static void nativeTick(CraftingCpuLogic logic,CraftingService service){
        var access=(CraftingCpuLogicAccessor)logic;var cpu=access.ae2ts$getCluster();var grid=cpu.getGrid();
        if(grid==null||!cpu.isActive()||logic.isJobSuspended()||logic.getLastLink()==null||logic.getLastLink().isCanceled()
                ||ExactCpuJob.get(logic)!=null||!available(grid))return;
        int steps=0;boolean progressed;
        do {
            progressed=false;var job=access.ae2ts$getJob();if(job==null)return;
            var data=(ExecutingCraftingJobAccessor)job;
            for(var entry:new ArrayList<>(data.ae2ts$getTasks().entrySet())){
                if(steps++>=MAX_STEPS||access.ae2ts$getJob()!=job)return;
                var pattern=entry.getKey();var provider=route(grid,pattern);if(provider==null)continue;
                var progress=(CraftingTaskProgressAccessor)entry.getValue();long pending=progress.ae2ts$getValue();if(pending<=0)continue;
                var stock=new LinkedHashMap<AEKey,ExactCount>();for(var in:logic.getInventory().list)stock.put(in.getKey(),ExactCount.of(in.getLongValue()));
                var step=prepare(pattern,stock,Set.of(),cpu.getLevel());if(step==null)continue;
                long count=copies(step,stock,Set.of(),ExactCount.of(pending)).transferAmount(Long.MAX_VALUE);
                var primary=pattern.getPrimaryOutput().what();
                if(step.inputs().get(primary)>0)count=Math.min(count,1);
                // Native inventories and monitoring remain long-valued. Exact jobs use the path below.
                for(var out:step.products())if(out.getLongValue()>0){
                    count=Math.min(count,(Long.MAX_VALUE-data.ae2ts$getWaitingFor().list.get(out.getKey()))/out.getLongValue());
                    count=Math.min(count,(Long.MAX_VALUE-logic.getInventory().list.get(out.getKey()))/out.getLongValue());
                }
                if(count<=0)continue;
                for(var in:step.inputs())if(!step.products().keySet().contains(in.getKey()))count=Math.min(count,logic.getInventory().list.get(in.getKey())/in.getLongValue());
                if(count<=0)continue;
                var after=apply(step,stock,Set.of(),ExactCount.of(count));
                // Returned same-key seeds require net accounting; add them as inventory returns before primary delivery.
                for(var key:stock.keySet())if(!key.equals(primary))logic.getInventory().list.set(key,after.getOrDefault(key,ExactCount.ZERO).asLong().orElseThrow());
                for(var out:step.products())if(!out.getKey().equals(primary)&&!stock.containsKey(out.getKey()))logic.getInventory().list.set(out.getKey(),after.get(out.getKey()).asLong().orElseThrow());
                if(stock.containsKey(primary))logic.getInventory().list.set(primary,stock.get(primary).subtract(ExactCount.of(step.inputs().get(primary)).multiply(count)).asLong().orElseThrow());
                logic.getInventory().list.removeZeros();
                progress.ae2ts$setValue(pending-count);if(pending==count)data.ae2ts$getTasks().remove(pattern);
                long produced=step.products().get(primary)*count;
                for(var out:step.products()){
                    long returns=out.getLongValue()-(out.getKey().equals(primary)?pattern.getPrimaryOutput().amount():0);
                    if(returns>0){
                        ((ElapsedTimeTrackerAccessor)data.ae2ts$getTimeTracker()).ae2ts$addMaxItems(returns*count,out.getKey().getType());
                        ((ElapsedTimeTrackerAccessor)data.ae2ts$getTimeTracker()).ae2ts$decrementItems(returns*count,out.getKey().getType());
                    }
                }
                data.ae2ts$getWaitingFor().insert(primary,produced,Actionable.MODULATE);
                PlannerDebug.spatial(logic.getLastLink().getCraftingID(),provider,pattern,ExactCount.of(count),step.inputs());
                long accepted=logic.insert(primary,produced,Actionable.MODULATE);long rest=produced-accepted;
                if(rest>0){long stored=grid.getStorageService().getInventory().insert(primary,rest,Actionable.MODULATE,cpu.getSrc());
                    if(stored<rest)logic.getInventory().insert(primary,rest-stored,Actionable.MODULATE);}
                for(var key:step.inputs().keySet())access.ae2ts$postChange(key);
                for(var key:step.products().keySet())access.ae2ts$postChange(key);
                cpu.markDirty();progressed=true;
            }
        }while(progressed&&steps<MAX_STEPS);
    }
    public static void exactTick(Object logic){
        var job=ExactCpuJob.get(logic);if(job==null||job.recovering||!ExactCpuJob.active(logic)
                ||(boolean)MachineReflection.call(logic,"isJobSuspended"))return;
        var link=(appeng.api.networking.crafting.ICraftingLink)MachineReflection.call(logic,"getLastLink");
        var grid=ExactCpuJob.grid(logic);if(link==null||link.isCanceled()||grid==null||!available(grid))return;
        if(job.ordered()){job.spatialOrderedTick(logic,MAX_STEPS);return;}
        var source=ExactCpuJob.source(logic);
        var infinite=liveInfinite(grid,source,job.infinite);int steps=0;boolean progressed;
        do {
            progressed=false;
            for(var pattern:new ArrayList<>(job.tasks.keySet())){
                if(steps++>=MAX_STEPS)return;
                var engine=route(grid,pattern);if(engine==null)continue;
                var step=prepare(pattern,job.inventory,infinite,ExactCpuJob.level(logic));if(step==null)continue;
                // A lost infinite source may never use its old display projection as real materials.
                if(step.inputs().keySet().stream().anyMatch(k->job.infinite.contains(k)&&!infinite.contains(k)))continue;
                var count=copies(step,job.inventory,infinite,job.tasks.get(pattern));if(count.isZero())continue;
                var after=apply(step,job.inventory,infinite,count);
                var remaining=job.remaining.subtract(count.multiply(step.products().get(job.output)).min(job.remaining));
                var left=job.tasks.get(pattern).subtract(count);
                PlannerDebug.spatial(link.getCraftingID(),engine,pattern,count,step.inputs());
                job.inventory.clear();job.inventory.putAll(after);if(left.isZero())job.tasks.remove(pattern);else job.tasks.put(pattern,left);
                job.remaining=remaining;job.revision++;progressed=true;ExactCpuJob.dirty(logic);
                for(var key:step.inputs().keySet())ExactCpuJob.changed(logic,key);
                for(var key:step.products().keySet())ExactCpuJob.changed(logic,key);
                if(remaining.isZero()){
                    MachineReflection.call(logic,"finishJob",true);ExactCpuJob.updateOutput(logic,null);return;
                }
                ExactCpuJob.updateOutput(logic,new GenericStack(job.output,ExactCpuJob.display(remaining)));
            }
        }while(progressed&&steps<MAX_STEPS);
    }
}
