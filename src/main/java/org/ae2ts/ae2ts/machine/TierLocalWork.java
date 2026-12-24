package org.ae2ts.ae2ts.machine;

import java.util.*;
import appeng.api.config.*;
import appeng.api.stacks.*;
import appeng.me.helpers.MachineSource;
import net.minecraft.nbt.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.ae2ts.ae2ts.substance.TimeKey;

public final class TierLocalWork {
    private String recipe="";
    private int progress,duration,status;
    private long timeCredit;
    private long activeCopies;
    private double energyCredit;
    private final KeyCounter staged=new KeyCounter(),pending=new KeyCounter();
    public int progress(){return progress;}public int duration(){return duration;}public int status(){return status;}
    public void resetProgress(){recipe="";progress=duration=status=0;energyCredit=0;activeCopies=0;}
    public boolean hasCredit(){return timeCredit>0;}public void clearCredit(){timeCredit=0;}
    public void overflow(ItemStack stack,boolean output){if(!stack.isEmpty())(output?pending:staged).add(AEItemKey.of(stack),stack.getCount());}
    public boolean accepts(BlockEntity host,String machine,ItemStack stack){return host.getLevel()!=null&&TierRecipeCatalog.forTier(host.getLevel(),MachineTier.level(machine)).stream().anyMatch(r->r.accepts(AEItemKey.of(stack)));}
    private void drain(ItemStackHandler inv,int output,int limit){
        var current=inv.getStackInSlot(output);
        for(var e:pending){if(!(e.getKey() instanceof AEItemKey item)||!current.isEmpty()&&!AEItemKey.of(current).equals(item))continue;
            int n=(int)Math.min(e.getLongValue(),Math.max(0,limit-current.getCount()));if(n>0){inv.setStackInSlot(output,item.toStack(n+current.getCount()));pending.remove(item,n);}break;}
        pending.removeZeros();
    }
    public boolean tick(BlockEntity host,String machine,ItemStackHandler inv,int[] slots,int output,int limit,MachineEnergyBuffer energy,appeng.api.networking.IManagedGridNode node,int speed){
        var level=host.getLevel();if(level==null||level.isClientSide)return true;
        boolean hadPending=!pending.isEmpty();drain(inv,output,limit);if(hadPending)host.setChanged();if(!pending.isEmpty()){status=3;return true;}
        int tier=MachineTier.level(machine);var candidates=TierRecipeCatalog.forTier(level,tier);
        // Return old, partially collected ingredients to player-accessible slots.
        var recovery=new KeyCounter();recovery.addAll(staged);
        for(var e:recovery){
            if(!(e.getKey() instanceof AEItemKey item)||candidates.stream().anyMatch(r->r.inputs().stream().anyMatch(in->in.keys().contains(item)&&in.count()>inv.getSlotLimit(slots[0]))))continue;
            long left=e.getLongValue();
            for(int slot:slots){var current=inv.getStackInSlot(slot);if(!current.isEmpty()&&!item.equals(AEItemKey.of(current)))continue;
                int n=(int)Math.min(left,Math.max(0,inv.getSlotLimit(slot)-current.getCount()));if(n>0){inv.setStackInSlot(slot,item.toStack(current.getCount()+n));staged.remove(item,n);left-=n;host.setChanged();}if(left==0)break;}
        }
        staged.removeZeros();
        var available=new KeyCounter();available.addAll(staged);for(int slot:slots){var s=inv.getStackInSlot(slot);if(!s.isEmpty())available.add(AEItemKey.of(s),s.getCount());}
        var selected=candidates.stream().filter(r->r.id().toString().equals(recipe)).findFirst().orElse(null);
        if(selected==null||progress==0&&energyCredit==0){
            var previous=selected;
            // Prefer the complete combination over a one-material recipe using part of it.
            selected=null;
            for(var candidate:candidates)if(candidate.allocate(available,1)!=null
                    &&(selected==null||matched(candidate,available)>matched(selected,available)))selected=candidate;
            var partial=candidates.stream().filter(r->available.keySet().stream().anyMatch(r::accepts)).max(Comparator.comparingInt(r->matched(r,available))).orElse(null);
            // A lone gold block must still be usable for its ordinary processor recipe.
            if(partial!=null&&matched(partial,available)>=2
                    &&available.keySet().stream().filter(k->available.get(k)>0).allMatch(partial::accepts)
                    &&(selected==null||matched(partial,available)>matched(selected,available)))selected=partial;
            if(selected==null)selected=partial;
            if(selected==null){status=0;return true;}
            if(previous!=selected){recipe=selected.id().toString();progress=0;duration=selected.duration(tier);energyCredit=0;activeCopies=0;}
            activeCopies=selected.available(available,selected.maxCopies(tier));
        }
        if(duration==0)duration=selected.duration(tier);
        if(activeCopies==0&&progress>0)activeCopies=selected.maxCopies(tier); // Legacy active full batches.
        long copies=activeCopies>0?activeCopies:1;
        var products=selected.products(copies);var visible=inv.getStackInSlot(output);
        if(!visible.isEmpty()&&(visible.getCount()>=limit||products.get(AEItemKey.of(visible))==0)){status=3;return true;}
        boolean collect=selected.allocate(available,copies)==null;
        var credit=new KeyCounter();credit.addAll(staged);
        // Stage only recipes whose single required input cannot fit in the visible input inventory.
        // Missing companion ingredients stay visible and remain extractable by the player.
        if(collect&&selected.inputs().stream().anyMatch(in->in.count()>inv.getSlotLimit(slots[0])))
        for(var in:selected.inputs()){
            long want=Math.multiplyExact(in.count(),copies);for(var key:in.keys()){long n=Math.min(want,credit.get(key));credit.remove(key,n);want-=n;}
            for(int slot:slots){var stack=inv.getStackInSlot(slot);var key=AEItemKey.of(stack);if(key==null||!in.keys().contains(key))continue;
                int n=(int)Math.min(want,stack.getCount());if(n>0){staged.add(key,n);var rest=stack.copy();rest.shrink(n);inv.setStackInSlot(slot,rest);want-=n;host.setChanged();}if(want==0)break;}
        }
        if(collect){status=0;return true;}
        var plan=selected.allocate(available,copies);if(plan==null){status=0;return true;}
        int step=Math.min(speed,duration-progress);if(step<=0)step=1;
        double fee=PowerUnit.AE.convertTo(PowerUnit.FE,selected.energyAE())*step/duration;
        double paid=Math.min(Math.max(0,fee-energyCredit),energy.storedFE());if(paid>0){energy.consume(paid);energyCredit+=paid;host.setChanged();}
        if(energyCredit+0.000001<fee){status=2;return true;}
        if(progress+step>=duration&&selected.time()>0){
            long cost=Math.multiplyExact(selected.time(),copies),left=Math.max(0,cost-timeCredit);var grid=node.getGrid();
            if(grid==null||!node.isActive()){status=4;return true;}var store=grid.getStorageService().getInventory();var source=new MachineSource(node::getNode);
            if(store.extract(TimeKey.INSTANCE,left,Actionable.SIMULATE,source)!=left){status=4;return true;}
            if(left>0){timeCredit=Math.addExact(timeCredit,store.extract(TimeKey.INSTANCE,left,Actionable.MODULATE,source));host.setChanged();}
            if(timeCredit<cost){status=4;return true;}timeCredit-=cost;
        }
        energyCredit=Math.max(0,energyCredit-fee);progress+=step;status=1;host.setChanged();org.ae2ts.ae2ts.vector.work.WorkTimeCollection.progressed(host,step);
        if(progress>=duration){
            for(var e:plan){long left=e.getLongValue(),n=Math.min(left,staged.get(e.getKey()));staged.remove(e.getKey(),n);left-=n;
                for(int slot:slots){var s=inv.getStackInSlot(slot);if(!e.getKey().equals(AEItemKey.of(s)))continue;int taken=(int)Math.min(left,s.getCount());if(taken>0){var rest=s.copy();rest.shrink(taken);inv.setStackInSlot(slot,rest);left-=taken;}if(left==0)break;}}
            staged.removeZeros();pending.addAll(products);progress=duration=0;activeCopies=0;recipe="";drain(inv,output,limit);
        }
        return true;
    }
    private static int matched(TierRecipeCatalog.Entry recipe,KeyCounter available){return (int)recipe.inputs().stream().filter(i->i.keys().stream().anyMatch(k->available.get(k)>0)).count();}
    private static ListTag write(KeyCounter values,net.minecraft.core.HolderLookup.Provider registry){var list=new ListTag();for(var e:values)list.add(GenericStack.writeTag(registry,new GenericStack(e.getKey(),e.getLongValue())));return list;}
    private static void read(KeyCounter values,ListTag list,net.minecraft.core.HolderLookup.Provider registry){values.clear();for(var raw:list){var s=GenericStack.readTag(registry,(CompoundTag)raw);if(s!=null&&s.amount()>0)values.add(s.what(),s.amount());}}
    public void save(CompoundTag tag,net.minecraft.core.HolderLookup.Provider registry){var data=new CompoundTag();data.putString("Recipe",recipe);data.putInt("Progress",progress);data.putLong("ActiveCopies",activeCopies);data.putInt("Duration",duration);data.putLong("TimeCredit",timeCredit);data.putDouble("EnergyCredit",energyCredit);data.put("Staged",write(staged,registry));data.put("Pending",write(pending,registry));tag.put("TierWork",data);}
    public void load(CompoundTag tag,net.minecraft.core.HolderLookup.Provider registry){
        var data=tag.getCompound(tag.contains("TierWork")?"TierWork":"BatchWork");recipe=data.getString("Recipe");activeCopies=Math.max(0,data.getLong("ActiveCopies"));progress=Math.max(0,data.getInt("Progress"));duration=Math.max(0,data.getInt("Duration"));timeCredit=Math.max(0,data.getLong("TimeCredit"));double c=data.getDouble("EnergyCredit");energyCredit=Double.isFinite(c)?Math.max(0,c):0;if(progress>=duration)progress=duration=0;
        read(staged,data.getList("Staged",10),registry);read(pending,data.getList("Pending",10),registry);
        if(!tag.contains("TierWork"))timeCredit=Math.max(0,tag.getCompound("BatchWork").getLong("TimeCredit"));
    }
    public void attachCredit(BlockEntity host,ItemStack stack){if(host.getLevel()==null||stack.isEmpty()||timeCredit<=0&&staged.isEmpty()&&pending.isEmpty())return;
        var tag=new CompoundTag();save(tag,host.getLevel().registryAccess());tag.putString("id",net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(host.getType()).toString());stack.set(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA,net.minecraft.world.item.component.CustomData.of(tag));}
}
