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
import org.ae2ts.ae2ts.crafting.AdaptiveBatchDispatch;

public final class SpatialBatchDispatch {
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
        if(max<1||!eligible(pattern,level))return null;
        var scratch=new org.ae2ts.ae2ts.crafting.CraftingInputSnapshot(source);
        var out=new KeyCounter();var containers=new KeyCounter();
        var slots=CraftingCpuHelper.extractPatternInputs(pattern,scratch,level,out,containers);
        if(slots==null)return null;
        var consumed=new KeyCounter();for(var slot:slots)consumed.addAll(slot);
        long copies=max;
        for(var input:consumed){if(input.getLongValue()<=0)return null;copies=Math.min(copies,source.list.get(input.getKey())/input.getLongValue());}
        for(var output:out)copies=Math.min(copies,Long.MAX_VALUE/output.getLongValue());
        for(var output:containers)copies=Math.min(copies,Long.MAX_VALUE/output.getLongValue());
        return copies<1?null:new Batch(slots,consumed,out,containers,copies,CraftingCpuHelper.calculatePatternPower(slots));
    }
    private static long dispatch(appeng.api.networking.crafting.ICraftingCPU cpu,SpatialCraftingEngine engine,IPatternDetails pattern,Batch batch,IGrid grid){
        double available=grid.getEnergyService().extractAEPower((100+batch.cpuPower())*batch.copies(),Actionable.SIMULATE,PowerMultiplier.CONFIG);
        long copies=Math.min(batch.copies(),(long)Math.floor(available/(100+batch.cpuPower())));
        if(copies<1)return 0;
        long accepted=engine.pushCopies(pattern,batch.slots(),copies);
        AdaptiveBatchDispatch.feedback(cpu,engine,pattern,copies,accepted,engine.host().getLevel().getGameTime());
        if(accepted>0)grid.getEnergyService().extractAEPower(batch.cpuPower()*accepted,Actionable.MODULATE,PowerMultiplier.CONFIG);
        return accepted;
    }
    public static boolean exactPush(Object logic,ExactCpuJob job,IGrid grid,IPatternDetails pattern){
        var providers=com.google.common.collect.ImmutableList.copyOf(((CraftingService)grid.getCraftingService()).getProviders(pattern));
        if(providers.stream().noneMatch(SpatialCraftingEngine.class::isInstance))return false;
        if(!eligible(pattern,ExactCpuJob.level(logic)))return false;
        var source=new ListCraftingInventory(k->{});
        job.inventory.forEach((key,n)->source.list.set(key,n.max(ExactCount.ZERO).transferAmount(Long.MAX_VALUE)));
        var storage=grid.getStorageService().getInventory();
        var cpu=ExactCpuJob.cpu(logic);
        var link=(appeng.api.networking.crafting.ICraftingLink)org.ae2ts.ae2ts.crafting.MachineReflection.call(logic,"getLastLink");
        if(link==null||link.isCanceled())return false;
        var id=link.getCraftingID();
        var actionSource=ExactCpuJob.source(logic);
        for(var key:job.infinite){
            long held=source.list.get(key),room=Long.MAX_VALUE-held;
            if(room>0)source.list.set(key,held+storage.extract(key,room,Actionable.SIMULATE,actionSource));
        }
        var count=job.tasks.getOrDefault(pattern,ExactCount.ZERO);if(count.signum()<=0)return false;
        for(var provider:providers){
            if(!(provider instanceof SpatialCraftingEngine engine))continue;
            if(engine.isBusy()){PlannerDebug.route(id,engine,pattern,0,0,"空间阵列忙");continue;}
            long requested=AdaptiveBatchDispatch.request(cpu,engine,pattern,Math.min(count.transferAmount(job.copyAllowance()),engine.room()),ExactCpuJob.level(logic).getGameTime());
            var batch=plan(pattern,source,ExactCpuJob.level(logic),requested);
            if(batch==null){
                PlannerDebug.route(id,engine,pattern,0,0,requested==0?"空间阵列无额度":"等待材料");
                continue;
            }
            double power=100+batch.cpuPower();
            long copies=Math.min(batch.copies(),(long)Math.floor(grid.getEnergyService().extractAEPower(power*batch.copies(),Actionable.SIMULATE,PowerMultiplier.CONFIG)/power));
            if(copies<1){PlannerDebug.route(id,engine,pattern,0,0,"AE 能量不足");continue;}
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
            var prepared=batch;
            long accepted=enough?copies-PlannerDelivery.observe(id,engine,pattern,prepared.slots(),copies,
                    ()->copies-dispatch(cpu,engine,pattern,prepared,grid)):0;
            PlannerDebug.route(id,engine,pattern,enough?copies:0,accepted,
                    !enough?"网络实抽不足":accepted==0?"空间阵列拒收":accepted<copies?"空间阵列部分接收":"空间阵列接收");
            if(accepted>0)PlannerDebug.dispatch(id,pattern,accepted);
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
            if(!enough)return false;
            if(accepted==0)continue;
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
