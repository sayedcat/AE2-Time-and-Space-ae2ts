package org.ae2ts.ae2ts.compat;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.crafting.amount.ExactCount;

/** Dynamic output permissions belong only to witnessed, accepted furnace pushes. */
public final class UselessDynamicOutputs {
    public record Output(AEKey key,String identity,ExactCount amount){}
    private final Map<AEKey,Output> pending=new LinkedHashMap<>();
    public static List<Output> describe(IPatternDetails details){
        if(!net.neoforged.fml.ModList.get().isLoaded("useless_mod"))return List.of();
        IPatternDetails pattern=details;long copies=1;
        while(pattern.getClass().getName().equals("com.sorrowmist.useless.content.machines.advanced_alloy_furnace.ae.ScaledProcessingPattern")
                ||pattern.getClass().getName().equals("com.sorrowmist.useless.content.machines.advanced_alloy_furnace.ae.ScaledCraftingPattern")){
            copies=Math.multiplyExact(copies,((Number)MachineReflection.call(pattern,"getOperationsPerPush")).longValue());
            pattern=(IPatternDetails)MachineReflection.call(pattern,"getOriginal");
        }
        boolean dynamic=false;
        for(var type:pattern.getClass().getInterfaces())if(type.getName().equals("com.sorrowmist.useless.content.machines.advanced_alloy_furnace.ae.DynamicComponentPattern"))dynamic=true;
        // OmniversalPatternDetails inherits the interface from DynamicComponentPatternDetails.
        if(!dynamic)for(var type=pattern.getClass().getSuperclass();type!=null;type=type.getSuperclass())
            for(var contract:type.getInterfaces())if(contract.getName().equals("com.sorrowmist.useless.content.machines.advanced_alloy_furnace.ae.DynamicComponentPattern"))dynamic=true;
        if(!dynamic)return List.of();
        var result=new ArrayList<Output>();String identity=(String)MachineReflection.call(pattern,"dynamicPatternIdentity");
        for(int i=0;i<pattern.getOutputs().size();i++)if((boolean)MachineReflection.call(pattern,"isItemIdOutput",i)){
            var output=pattern.getOutputs().get(i);
            if(output.what() instanceof AEItemKey)result.add(new Output(output.what(),identity+"/"+i,ExactCount.of(output.amount()).multiply(copies)));
        }
        return result;
    }
    public boolean canRegister(List<Output> outputs){
        var seen=new ArrayList<>(pending.values());
        for(var output:outputs){
            for(var old:seen)if(sameItem(old.key(),output.key())
                    &&(!old.key().equals(output.key())||!old.identity().equals(output.identity())))return false;
            seen.add(output);
        }
        return true;
    }
    public void register(List<Output> outputs){
        for(var output:outputs){var old=pending.get(output.key());pending.put(output.key(),new Output(output.key(),output.identity(),output.amount().add(old==null?ExactCount.ZERO:old.amount())));}
    }
    public AEKey expected(AEKey actual){
        for(var output:pending.values())if(sameItem(output.key(),actual))return output.key();
        return actual;
    }
    private static boolean sameItem(AEKey a,AEKey b){return a instanceof AEItemKey x&&b instanceof AEItemKey y&&x.getItem()==y.getItem();}
    public long allowance(AEKey expected,long maximum){var row=pending.get(expected);return row==null?0:row.amount().transferAmount(maximum);}
    public void consume(AEKey expected,long amount){
        var row=pending.get(expected);if(row==null)return;
        var left=row.amount().subtract(ExactCount.of(Math.min(amount,row.amount().transferAmount(amount))));
        if(left.isZero())pending.remove(expected);else pending.put(expected,new Output(expected,row.identity(),left));
    }
    public void clear(){pending.clear();}
    public ListTag save(HolderLookup.Provider registries){
        var list=new ListTag();for(var row:pending.values()){var tag=row.key().toTagGeneric(registries);tag.putString("Identity",row.identity());tag.putString("Amount",row.amount().encode());list.add(tag);}return list;
    }
    public void load(ListTag list,HolderLookup.Provider registries){
        pending.clear();for(var entry:list){var tag=(CompoundTag)entry;var key=AEKey.fromTagGeneric(registries,tag);var amount=ExactCount.decode(tag.getString("Amount"));
            if(key instanceof AEItemKey&&amount.signum()>0)pending.put(key,new Output(key,tag.getString("Identity"),amount));}
    }
}
