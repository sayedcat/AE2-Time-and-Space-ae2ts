package org.ae2ts.ae2ts.spatial;

import appeng.api.config.*;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IGrid;
import appeng.api.stacks.*;
import appeng.crafting.execution.*;
import appeng.crafting.inv.ListCraftingInventory;
import appeng.me.service.CraftingService;
import java.util.*;
import net.minecraft.world.item.crafting.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.mixin.*;

public final class SpatialBatchDispatch {
    private static final Map<ExecutingCraftingJob,Scan> SCANS=new WeakHashMap<>();
    private static final class Scan {
        final List<IPatternDetails> patterns;
        int cursor;
        Scan(Map<IPatternDetails,?> tasks){patterns=new ArrayList<>(tasks.keySet());}
    }
    public record Batch(KeyCounter[] slots,KeyCounter consumed,KeyCounter outputs,KeyCounter containers,long copies,double cpuPower){}
    public static boolean eligible(IPatternDetails pattern,net.minecraft.world.level.Level level){
        var encoded=pattern.getDefinition().get(appeng.api.ids.AEComponents.ENCODED_CRAFTING_PATTERN);
        if(encoded==null)return false;
        var holder=level.getRecipeManager().byKey(encoded.recipeId());
        if(holder.isEmpty())return false;
        var recipe=holder.get().value();
        // Recipes with custom assembly/remaining-item callbacks retain ordinary one-copy dispatch.
        return recipe.getClass()==ShapedRecipe.class||recipe.getClass()==ShapelessRecipe.class;
    }
    public static Batch plan(IPatternDetails pattern,ListCraftingInventory source,net.minecraft.world.level.Level level,long max){
        if(max<2||!eligible(pattern,level))return null;
        var scratch=new org.ae2ts.ae2ts.crafting.CraftingInputSnapshot(source);
        var out=new KeyCounter();var containers=new KeyCounter();
        var slots=CraftingCpuHelper.extractPatternInputs(pattern,scratch,level,out,containers);
        if(slots==null)return null;
        var consumed=new KeyCounter();for(var slot:slots)consumed.addAll(slot);
        long copies=max;
        for(var input:consumed){if(input.getLongValue()<=0)return null;copies=Math.min(copies,source.list.get(input.getKey())/input.getLongValue());}
        for(var output:out)copies=Math.min(copies,Long.MAX_VALUE/output.getLongValue());
        for(var output:containers)copies=Math.min(copies,Long.MAX_VALUE/output.getLongValue());
        return copies<2?null:new Batch(slots,consumed,out,containers,copies,CraftingCpuHelper.calculatePatternPower(slots));
    }
    public static void nativeTick(CraftingCpuLogic logic,CraftingService service){
        if(logic.isJobSuspended()||logic.getLastLink()==null||logic.getLastLink().isCanceled()||ExactCpuJob.get(logic)!=null)return;
        var access=(CraftingCpuLogicAccessor)logic;var job=access.ae2ts$getJob();if(job==null)return;
        var cpu=access.ae2ts$getCluster();var level=cpu.getLevel();var grid=cpu.getGrid();
        if(grid==null||!cpu.isActive())return;
        var array=((org.ae2ts.ae2ts.block.TimeArrayCpuBridge)(Object)cpu).ae2ts$arrayHost();
        if(array!=null&&array.operationBudget()==0)return;
        var jobAccess=(ExecutingCraftingJobAccessor)job;
        var tasks=jobAccess.ae2ts$getTasks();
        var scan=SCANS.computeIfAbsent(job,ignored->new Scan(tasks));
        // Native dispatch also removes tasks. Keep a snapshot while it remains useful,
        // and probe live progress so removals never invalidate this bounded traversal.
        if(scan.patterns.size()>Math.max(64,(long)tasks.size()*2)){
            scan=new Scan(tasks);SCANS.put(job,scan);
        }
        for(int probes=0;probes<Math.min(64,scan.patterns.size());probes++){
            if(access.ae2ts$getJob()!=job)break;
            if(array!=null&&array.operationBudget()==0)break;
            var pattern=scan.patterns.get(scan.cursor++);
            if(scan.cursor==scan.patterns.size())scan.cursor=0;
            var value=tasks.get(pattern);if(value==null)continue;
            long remaining=((CraftingTaskProgressAccessor)value).ae2ts$getValue();
            if(remaining<2)continue;
            for(var provider:service.getProviders(pattern)){
                if(!(provider instanceof SpatialCraftingEngine engine)||engine.isBusy())continue;
                long maximum=org.ae2ts.ae2ts.crafting.AdaptiveBatchDispatch.request(cpu,engine,pattern,Math.min(remaining,engine.room()),level.getGameTime());
                for(var out:pattern.getOutputs())maximum=Math.min(maximum,(Long.MAX_VALUE-jobAccess.ae2ts$getWaitingFor().list.get(out.what()))/out.amount());
                var batch=plan(pattern,logic.getInventory(),level,maximum);
                if(batch==null)continue;
                for(var out:batch.containers())maximum=Math.min(maximum,(Long.MAX_VALUE-jobAccess.ae2ts$getWaitingFor().list.get(out.getKey()))/out.getLongValue());
                if(maximum<2)continue;
                if(maximum<batch.copies())batch=new Batch(batch.slots(),batch.consumed(),batch.outputs(),batch.containers(),maximum,batch.cpuPower());
                long accepted=dispatch(engine,pattern,batch,grid);
                if(accepted==batch.copies())org.ae2ts.ae2ts.crafting.AdaptiveBatchDispatch.feedback(cpu,engine,pattern,batch.copies(),accepted,level.getGameTime());
                if(accepted==0)continue;
                if(array!=null)array.usedOperations(1);
                for(var in:batch.consumed())logic.getInventory().extract(in.getKey(),in.getLongValue()*accepted,Actionable.MODULATE);
                for(var out:batch.outputs())jobAccess.ae2ts$getWaitingFor().insert(out.getKey(),out.getLongValue()*accepted,Actionable.MODULATE);
                for(var out:batch.containers()){
                    long count=out.getLongValue()*accepted;
                    jobAccess.ae2ts$getWaitingFor().insert(out.getKey(),count,Actionable.MODULATE);
                    ((ElapsedTimeTrackerAccessor)jobAccess.ae2ts$getTimeTracker()).ae2ts$addMaxItems(count,out.getKey().getType());
                }
                var progress=(CraftingTaskProgressAccessor)value;progress.ae2ts$setValue(remaining-accepted);
                if(remaining==accepted)tasks.remove(pattern);
                for(var in:batch.consumed())access.ae2ts$postChange(in.getKey());
                cpu.markDirty();break;
            }
        }
    }
    private static long dispatch(SpatialCraftingEngine engine,IPatternDetails pattern,Batch batch,IGrid grid){
        double available=grid.getEnergyService().extractAEPower((100+batch.cpuPower())*batch.copies(),Actionable.SIMULATE,PowerMultiplier.CONFIG);
        long copies=Math.min(batch.copies(),(long)Math.floor(available/(100+batch.cpuPower())));
        if(copies<2)return 0;
        long accepted=engine.pushCopies(pattern,batch.slots(),copies);
        if(accepted>0)grid.getEnergyService().extractAEPower(batch.cpuPower()*accepted,Actionable.MODULATE,PowerMultiplier.CONFIG);
        return accepted;
    }
    public static boolean exactPush(Object logic,ExactCpuJob job,IGrid grid,IPatternDetails pattern){
        var providers=((CraftingService)grid.getCraftingService()).getProviders(pattern);
        boolean spatial=false;for(var provider:providers)if(provider instanceof SpatialCraftingEngine){spatial=true;break;}
        if(!spatial)return false;
        if(!eligible(pattern,ExactCpuJob.level(logic)))return false;
        var source=new ListCraftingInventory(k->{});
        job.inventory.forEach((key,n)->source.list.set(key,n.max(ExactCount.ZERO).transferAmount(Long.MAX_VALUE)));
        var storage=grid.getStorageService().getInventory();
        var cpu=ExactCpuJob.cpu(logic);
        var actionSource=ExactCpuJob.source(logic);
        for(var key:job.infinite){
            long held=source.list.get(key),room=Long.MAX_VALUE-held;
            if(room>0)source.list.set(key,held+storage.extract(key,room,Actionable.SIMULATE,actionSource));
        }
        var count=job.tasks.getOrDefault(pattern,ExactCount.ZERO);if(count.signum()<=0)return false;
        for(var provider:providers){
            if(!(provider instanceof SpatialCraftingEngine engine)||engine.isBusy())continue;
            long requested=org.ae2ts.ae2ts.crafting.AdaptiveBatchDispatch.request(cpu,engine,pattern,Math.min(count.transferAmount(job.copyAllowance()),engine.room()),ExactCpuJob.level(logic).getGameTime());
            var batch=plan(pattern,source,ExactCpuJob.level(logic),requested);
            if(batch==null)continue;
            double power=100+batch.cpuPower();
            long copies=Math.min(batch.copies(),(long)Math.floor(grid.getEnergyService().extractAEPower(power*batch.copies(),Actionable.SIMULATE,PowerMultiplier.CONFIG)/power));
            if(copies<2)continue;
            batch=new Batch(batch.slots(),batch.consumed(),batch.outputs(),batch.containers(),copies,batch.cpuPower());
            var drawn=new KeyCounter();boolean enough=true;
            for(var in:batch.consumed())if(job.infinite.contains(in.getKey())){
                long required=in.getLongValue()*copies;
                long held=job.inventory.getOrDefault(in.getKey(),ExactCount.ZERO).transferAmount(required);
                long need=required-held;
                long taken=need==0?0:storage.extract(in.getKey(),need,Actionable.MODULATE,actionSource);
                drawn.add(in.getKey(),taken);
                if(taken!=need){enough=false;break;}
            }
            long accepted=enough?dispatch(engine,pattern,batch,grid):0;
            if(enough&&accepted>0)org.ae2ts.ae2ts.crafting.AdaptiveBatchDispatch.feedback(cpu,engine,pattern,copies,accepted,ExactCpuJob.level(logic).getGameTime());
            for(var in:batch.consumed()){
                long required=in.getLongValue()*accepted;
                long held=job.inventory.getOrDefault(in.getKey(),ExactCount.ZERO).transferAmount(required);
                if(held>0)ExactCpuJob.add(job.inventory,in.getKey(),ExactCount.of(-held));
                long unused=drawn.get(in.getKey())-(required-held);
                if(unused>0){
                    long returned=storage.insert(in.getKey(),unused,Actionable.MODULATE,actionSource);
                    if(returned<unused)ExactCpuJob.add(job.inventory,in.getKey(),ExactCount.of(unused-returned));
                }
            }
            if(!drawn.isEmpty()){
                for(var in:drawn)ExactCpuJob.changed(logic,in.getKey());
                ExactCpuJob.dirty(logic);
            }
            if(accepted==0)return false;
            for(var out:batch.outputs())ExactCpuJob.add(job.waiting,out.getKey(),ExactCount.of(out.getLongValue()).multiply(accepted));
            for(var out:batch.containers())ExactCpuJob.add(job.waiting,out.getKey(),ExactCount.of(out.getLongValue()).multiply(accepted));
            ExactCpuJob.add(job.tasks,pattern,ExactCount.of(-accepted));
            for(var in:batch.consumed())ExactCpuJob.changed(logic,in.getKey());
            for(var out:batch.outputs())ExactCpuJob.changed(logic,out.getKey());
            ExactCpuJob.dirty(logic);job.revision++;return true;
        }
        return false;
    }
    private SpatialBatchDispatch(){}
}
