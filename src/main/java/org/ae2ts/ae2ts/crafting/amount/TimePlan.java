package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.stacks.*;
import java.util.Map;

public record TimePlan(ICraftingPlan delegate,ExactCraftingPlan exact) implements ICraftingPlan {
    public boolean ordered(){return !exact.schedule().isEmpty();}
    public static appeng.api.networking.crafting.ICraftingSubmitResult submitOrdered(appeng.api.networking.IGrid grid,
            TimePlan plan,appeng.api.networking.crafting.ICraftingRequester requester,
            appeng.api.networking.crafting.ICraftingCPU target,boolean prioritizePower,
            appeng.api.networking.security.IActionSource source){
        var cpus=grid.getCraftingService().getCpus();
        if(plan.simulation())return appeng.crafting.execution.CraftingSubmitResult.INCOMPLETE_PLAN;
        if(target!=null){
            if(!cpus.contains(target))return appeng.crafting.execution.CraftingSubmitResult.CPU_OFFLINE;
            return ExactCpuJob.submit(target,grid,plan.exact(),source,requester);
        }
        var valid=new java.util.ArrayList<appeng.api.networking.crafting.ICraftingCPU>();
        int busy=0,small=0,excluded=0;
        for(var cpu:cpus){
            if(cpu.isBusy()){busy++;continue;}
            if(!InfiniteOrderSupport.fits(cpu.getAvailableStorage(),plan.exact().bytes())){small++;continue;}
            boolean allowed=cpu instanceof appeng.me.cluster.implementations.CraftingCPUCluster nativeCpu
                    ?nativeCpu.canBeAutoSelectedFor(source)
                    :switch(cpu.getSelectionMode()){
                        case MACHINE_ONLY -> source.player().isEmpty();
                        case PLAYER_ONLY -> source.player().isPresent();
                        default -> true;
                    };
            if(!allowed){excluded++;continue;}valid.add(cpu);
        }
        if(valid.isEmpty())return cpus.isEmpty()?appeng.crafting.execution.CraftingSubmitResult.NO_CPU_FOUND
                :appeng.crafting.execution.CraftingSubmitResult.noSuitableCpu(new appeng.api.networking.crafting.UnsuitableCpus(0,busy,small,excluded));
        java.util.Comparator<appeng.api.networking.crafting.ICraftingCPU> speed=java.util.Comparator.comparingInt(appeng.api.networking.crafting.ICraftingCPU::getCoProcessors);
        if(prioritizePower)speed=speed.reversed();
        var preference=java.util.Comparator.<appeng.api.networking.crafting.ICraftingCPU,Boolean>comparing(cpu->
                !(cpu instanceof appeng.me.cluster.implementations.CraftingCPUCluster n&&n.isPreferredFor(source)));
        valid.sort(preference.thenComparing(speed).thenComparingLong(appeng.api.networking.crafting.ICraftingCPU::getAvailableStorage));
        return ExactCpuJob.submit(valid.getFirst(),grid,plan.exact(),source,requester);
    }
    public GenericStack finalOutput(){return delegate.finalOutput();}
    public long bytes(){return delegate.bytes();}
    public boolean simulation(){return delegate.simulation();}
    public boolean multiplePaths(){return delegate.multiplePaths();}
    public KeyCounter usedItems(){return delegate.usedItems();}
    public KeyCounter emittedItems(){return delegate.emittedItems();}
    public KeyCounter missingItems(){return delegate.missingItems();}
    public Map<IPatternDetails,Long> patternTimes(){return delegate.patternTimes();}
}
