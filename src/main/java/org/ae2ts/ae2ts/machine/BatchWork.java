package org.ae2ts.ae2ts.machine;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import appeng.api.config.Actionable;
import appeng.me.helpers.MachineSource;
import org.ae2ts.ae2ts.substance.TimeKey;

public final class BatchWork {
    private String recipe="";
    private int progress,duration,status;
    private long timeCredit;
    private java.util.List<RecipeHolder<BatchRecipe>> rawRecipes=java.util.List.of(),recipes=java.util.List.of();
    private java.util.List<RecipeHolder<BatchRecipe>> recipes(BlockEntity host,String machine){
        var fresh=host.getLevel().getRecipeManager().getAllRecipesFor(BatchRegistration.TYPE.get());
        if(!fresh.equals(rawRecipes)){
            rawRecipes=java.util.List.copyOf(fresh);
            recipes=fresh.stream().filter(h->h.value().machine().equals(machine))
                    .sorted(Comparator.<RecipeHolder<BatchRecipe>>comparingInt(h->-h.value().inputs().size()).thenComparing(h->h.id().toString())).toList();
        }
        return recipes;
    }
    public int progress(){return progress;}
    public int duration(){return duration;}
    public int status(){return status;}
    public void resetProgress(){recipe="";progress=duration=status=0;}
    public boolean hasCredit(){return timeCredit>0;}
    public void clearCredit(){timeCredit=0;}
    public static boolean inputMatches(BatchRecipe.Input input,ItemStack stack){
        return input.ingredient().test(stack)&&java.util.Arrays.stream(input.ingredient().getItems())
                .anyMatch(s->ItemStack.isSameItemSameComponents(s,stack));
    }
    public boolean accepts(BlockEntity host,String machine,ItemStack stack){
        return host.getLevel()!=null&&recipes(host,machine).stream()
                .anyMatch(h->h.value().inputs().stream().anyMatch(i->inputMatches(i,stack)));
    }
    /** Exact slot allocation; duplicate/overlapping ingredient slots never spend the same item twice. */
    public static int[] allocation(BatchRecipe r,ItemStackHandler inv,int[] slots){
        int[] used=new int[slots.length];
        for(int slot:slots){var stack=inv.getStackInSlot(slot);if(!stack.isEmpty()&&r.inputs().stream().noneMatch(i->inputMatches(i,stack)))return null;}
        for(var input:r.inputs()){
            int left=input.count();
            for(int i=0;i<slots.length&&left>0;i++){
                var stack=inv.getStackInSlot(slots[i]);
                if(inputMatches(input,stack)){
                    int n=Math.min(left,stack.getCount()-used[i]);used[i]+=n;left-=n;
                }
            }
            if(left>0)return null;
        }
        return used;
    }
    public boolean tick(BlockEntity host,String machine,ItemStackHandler inv,int[] slots,int output,int outputLimit,
                        MachineEnergyBuffer energy,appeng.api.networking.IManagedGridNode node,int speed){
        var level=host.getLevel();if(level==null||level.isClientSide)return false;
        RecipeHolder<BatchRecipe> selected=null;int[] used=null;
        var all=recipes(host,machine);
        for(var h:all){var plan=allocation(h.value(),inv,slots);if(plan!=null){selected=h;used=plan;break;}}
        if(selected==null){
            if(progress!=0||duration!=0){progress=duration=0;recipe="";host.setChanged();}status=0;
            // A partially filled multi-material recipe owns its ingredients: legacy one-slot
            // processor recipes must not eat its gold/diamond blocks while the player adds the rest.
            for(var h:all)if(h.value().inputs().size()>1){
                int matched=0;boolean unrelated=false;
                for(int slot:slots){var stack=inv.getStackInSlot(slot);if(stack.isEmpty())continue;
                    if(h.value().inputs().stream().noneMatch(i->inputMatches(i,stack))){unrelated=true;break;}}
                if(unrelated)continue;
                for(var input:h.value().inputs())if(java.util.Arrays.stream(slots).anyMatch(slot->inputMatches(input,inv.getStackInSlot(slot))))matched++;
                if(matched>=2)return true;
            }
            return false;
        }
        var r=selected.value();String id=selected.id().toString();
        if(!recipe.equals(id)||duration!=r.ticks()){recipe=id;duration=r.ticks();progress=0;host.setChanged();}
        var result=r.result();var current=inv.getStackInSlot(output);
        if(!current.isEmpty()&&!ItemStack.isSameItemSameComponents(current,result)
                ||(long)current.getCount()+result.getCount()>outputLimit){status=3;return true;}
        int step=Math.min(speed,duration-progress);double fee=r.energy()*step/duration;
        if(energy.storedFE()+0.000001<fee){status=2;return true;}
        // Time is charged once at completion; no unpaid partial extraction is discarded.
        if(progress+step==duration&&r.time()>0){
            var grid=node.getGrid();if(grid==null||!node.isActive()){status=4;return true;}
            var storage=grid.getStorageService().getInventory();var source=new MachineSource(()->node.getNode());
            long needed=Math.max(0,r.time()-timeCredit);
            if(storage.extract(TimeKey.INSTANCE,needed,Actionable.SIMULATE,source)!=needed){status=4;return true;}
            if(needed>0){timeCredit=Math.addExact(timeCredit,storage.extract(TimeKey.INSTANCE,needed,Actionable.MODULATE,source));host.setChanged();}
            if(timeCredit<r.time()){status=4;return true;}
            timeCredit-=r.time();
        }
        energy.consume(fee);progress+=step;status=1;host.setChanged();
        org.ae2ts.ae2ts.vector.work.WorkTimeCollection.progressed(host,step);
        if(progress==duration){
            for(int i=0;i<slots.length;i++)if(used[i]>0){var stack=inv.getStackInSlot(slots[i]).copy();stack.shrink(used[i]);inv.setStackInSlot(slots[i],stack);}
            inv.setStackInSlot(output,result.copyWithCount(current.getCount()+result.getCount()));
            progress=duration=0;recipe="";
        }
        return true;
    }
    public void save(CompoundTag tag){var data=new CompoundTag();data.putString("Recipe",recipe);data.putInt("Progress",progress);data.putInt("Duration",duration);data.putLong("TimeCredit",timeCredit);tag.put("BatchWork",data);}
    public void load(CompoundTag tag){var data=tag.getCompound("BatchWork");recipe=data.getString("Recipe");progress=Math.max(0,data.getInt("Progress"));duration=Math.max(0,data.getInt("Duration"));timeCredit=Math.max(0,data.getLong("TimeCredit"));if(progress>=duration){progress=duration=0;recipe="";}}
    public void attachCredit(BlockEntity host,ItemStack stack){
        if(timeCredit<=0||host.getLevel()==null||stack.isEmpty())return;
        var tag=new CompoundTag();var credit=new CompoundTag();credit.putLong("TimeCredit",timeCredit);tag.put("BatchWork",credit);
        tag.putString("id",net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(host.getType()).toString());
        stack.set(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA,net.minecraft.world.item.component.CustomData.of(tag));
    }
}
