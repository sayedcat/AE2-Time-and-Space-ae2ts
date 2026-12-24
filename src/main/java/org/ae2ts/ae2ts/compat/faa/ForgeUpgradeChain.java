package org.ae2ts.ae2ts.compat.faa;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.*;
import java.util.*;
import net.minecraft.world.level.Level;

public final class ForgeUpgradeChain {
    private static final ThreadLocal<UUID> DISPATCH_OWNER=new ThreadLocal<>();
    public static boolean push(appeng.crafting.execution.CraftingCpuLogic cpu,java.util.function.BooleanSupplier action){
        var previous=DISPATCH_OWNER.get();var link=cpu.getLastLink();
        if(link==null)DISPATCH_OWNER.remove();else DISPATCH_OWNER.set(link.getCraftingID());
        try{return action.getAsBoolean();}finally{if(previous==null)DISPATCH_OWNER.remove();else DISPATCH_OWNER.set(previous);}
    }
    public static UUID dispatchOwner(){return DISPATCH_OWNER.get();}
    public record Route(IPatternDetails advertised,List<IPatternDetails> steps){}
    public static Route route(Level level,int current,int target,List<IPatternDetails> patterns){
        if(target<=current)return null;
        var steps=new ArrayList<IPatternDetails>();var total=new LinkedHashMap<AEKey,Long>();
        for(int tier=current+1;tier<=target;tier++){
            var key=ForgeUpgradeKey.of(tier);
            var step=patterns.stream().filter(p->p.getOutputs().size()==1&&p.getPrimaryOutput().what()==key&&p.getPrimaryOutput().amount()==1).findFirst().orElse(null);
            if(step==null)return null;
            steps.add(step);for(var input:step.getInputs())for(var stack:input.getPossibleInputs()){
                // Processing patterns carry one exact candidate; preserve encoded input order across game restarts.
                total.merge(stack.what(),Math.multiplyExact(stack.amount(),input.getMultiplier()),Math::addExact);break;
            }
        }
        if(steps.size()==1)return new Route(steps.getFirst(),List.copyOf(steps));
        var inputs=new ArrayList<GenericStack>();for(var e:total.entrySet())if(e.getValue()>0)inputs.add(new GenericStack(e.getKey(),e.getValue()));
        var encoded=PatternDetailsHelper.encodeProcessingPattern(inputs,List.of(new GenericStack(ForgeUpgradeKey.of(target),1)));
        return new Route(PatternDetailsHelper.decodePattern(encoded,level),List.copyOf(steps));
    }
    public static KeyCounter total(KeyCounter[] inputs){var all=new KeyCounter();for(var c:inputs)all.addAll(c);all.removeZeros();return all;}
    public static KeyCounter[] take(IPatternDetails step,KeyCounter available){
        var required=org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(step);
        var cost=total(required);for(var e:cost)if(available.get(e.getKey())<e.getLongValue())return null;
        return required;
    }
    private ForgeUpgradeChain(){}
}
