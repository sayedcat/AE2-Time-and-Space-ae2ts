package org.ae2ts.ae2ts.compat.mystical;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import com.blakebr0.cucumber.tileentity.BaseInventoryTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.*;
import com.blakebr0.mysticalagriculture.api.crafting.*;
import com.blakebr0.mysticalagriculture.init.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import java.util.*;

public final class TimeAltarNative {
    private record Slot(BaseInventoryTileEntity tile,int index){}
    private record Plan(RecipeHolder<?> recipe,List<Slot> slots,List<ItemStack> stacks){}
    private static BaseInventoryTileEntity core(TimeAltarHost h){return (BaseInventoryTileEntity)h;}
    private static List<BlockPos> positions(TimeAltarHost h){return h instanceof InfusionAltarTileEntity a?a.getPedestalPositions():((AwakeningAltarTileEntity)h).getPedestalPositions();}
    private static List<Slot> slots(TimeAltarHost host){
        var c=core(host);var result=new ArrayList<Slot>();result.add(new Slot(c,0));var pedestals=new ArrayList<Slot>();var vessels=new ArrayList<Slot>();
        for(var pos:positions(host)){
            if(!c.getLevel().hasChunkAt(pos))return null;var be=c.getLevel().getBlockEntity(pos);
            if(host instanceof InfusionAltarTileEntity){if(!(be instanceof InfusionPedestalTileEntity p))return null;pedestals.add(new Slot(p,0));}
            else if(be instanceof AwakeningPedestalTileEntity p)pedestals.add(new Slot(p,0));
            else if(be instanceof EssenceVesselTileEntity v)vessels.add(new Slot(v,0));else return null;
        }
        if(host instanceof AwakeningAltarTileEntity&&(pedestals.size()!=4||vessels.size()!=4))return null;
        result.addAll(pedestals);result.addAll(vessels);return result;
    }
    private static boolean assign(int depth,List<Ingredient> ingredients,List<Integer> counts,LinkedHashMap<AEItemKey,Long> pool,List<ItemStack> stacks,int[] budget){
        if(++budget[0]>10000)return false;
        if(depth==ingredients.size())return pool.values().stream().allMatch(n->n==0);
        var ingredient=ingredients.get(depth);if(ingredient.isEmpty()){stacks.set(depth,ItemStack.EMPTY);return assign(depth+1,ingredients,counts,pool,stacks,budget);}
        int n=counts.get(depth);
        for(var key:pool.keySet())if(pool.get(key)>=n&&ingredient.test(key.toStack(n))){
            pool.put(key,pool.get(key)-n);stacks.set(depth,key.toStack(n));
            if(assign(depth+1,ingredients,counts,pool,stacks,budget))return true;
            pool.put(key,pool.get(key)+n);
        }return false;
    }
    private static CraftingInput input(List<ItemStack> stacks){return CraftingInput.of(3,3,stacks);}
    private static Plan plan(TimeAltarHost host,IPatternDetails pattern,KeyCounter[] inputs){
        var s=host.ae2ts$timeAltar();var c=core(host);s.status="busy";
        if(s.task||!c.getInventory().getStackInSlot(0).isEmpty()||!c.getInventory().getStackInSlot(1).isEmpty())return null;
        var slots=slots(host);if(slots==null){s.status="structure";return null;}
        if(slots.stream().anyMatch(slot->!slot.tile.getInventory().getStackInSlot(slot.index).isEmpty()))return null;
        var pool=new LinkedHashMap<AEItemKey,Long>();
        for(var counter:inputs)for(var entry:counter){if(entry.getLongValue()<=0)continue;if(!(entry.getKey() instanceof AEItemKey key)||entry.getLongValue()>4096){s.status="recipe";return null;}pool.merge(key,entry.getLongValue(),Long::sum);}
        if(pattern.getOutputs().size()!=1){s.status="recipe";return null;}var expected=pattern.getOutputs().getFirst();
        List<? extends RecipeHolder<?>> recipes=host instanceof InfusionAltarTileEntity?c.getLevel().getRecipeManager().getAllRecipesFor(ModRecipeTypes.INFUSION.get()):c.getLevel().getRecipeManager().getAllRecipesFor(ModRecipeTypes.AWAKENING.get());
        s.status="recipe";
        for(var holder:recipes){
            var raw=holder.value();var preview=raw.getResultItem(c.getLevel().registryAccess());if(!Objects.equals(expected.what(),AEItemKey.of(preview))||expected.amount()!=preview.getCount())continue;
            var ingredients=new ArrayList<Ingredient>();var counts=new ArrayList<Integer>();
            if(raw instanceof IInfusionRecipe r){ingredients.add(r.getAltarIngredient());counts.add(1);for(var i:r.getIngredients()){ingredients.add(i);counts.add(1);}while(ingredients.size()<9){ingredients.add(Ingredient.EMPTY);counts.add(0);}}
            else if(raw instanceof IAwakeningRecipe r){
                if(r.getIngredients().size()!=8||r.getEssences().size()!=4)continue;
                ingredients.add(r.getAltarIngredient());counts.add(1);
                for(int i=1;i<8;i+=2){ingredients.add(r.getIngredients().get(i));counts.add(1);}
                for(var e:r.getEssences()){ingredients.add(Ingredient.of(e));counts.add(e.getCount());}
            }else continue;
            if(ingredients.size()!=9)continue;
            var stacks=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));if(!assign(0,ingredients,counts,new LinkedHashMap<>(pool),stacks,new int[]{0}))continue;
            boolean fits=true;for(int i=0;i<9;i++)if(!stacks.get(i).isEmpty()&&!slots.get(i).tile.getInventory().insertItem(0,stacks.get(i),true).isEmpty()){fits=false;break;}if(!fits)continue;
            @SuppressWarnings("unchecked") var r=(Recipe<CraftingInput>)raw;
            var inventory=input(stacks);var result=r.assemble(inventory,c.getLevel().registryAccess());
            if(!r.matches(inventory,c.getLevel())||!Objects.equals(AEItemKey.of(result),expected.what())||result.getCount()!=expected.amount())continue;
            if(raw instanceof IAwakeningRecipe awakening&&!awakening.hasRequiredEssences(stacks.subList(5,9)))continue;
            return new Plan(holder,slots,stacks);
        }return null;
    }
    public static boolean dispatch(TimeAltarHost host,IPatternDetails pattern,KeyCounter[] inputs){
        var p=plan(host,pattern,inputs);if(p==null)return false;
        var s=host.ae2ts$timeAltar();
        for(int i=0;i<p.slots.size();i++)p.slots.get(i).tile.getInventory().setStackInSlot(0,p.stacks.get(i).copy());
        var active=host instanceof InfusionAltarTileEntity a?a.getActiveRecipe():((AwakeningAltarTileEntity)host).getActiveRecipe();
        if(active!=p.recipe.value()){
            for(var slot:p.slots)slot.tile.getInventory().setStackInSlot(0,ItemStack.EMPTY);s.status="recipe";return false;
        }
        s.task=true;s.completed=false;s.recipe=p.recipe.id().toString();s.members.clear();s.held.clear();
        for(int i=0;i<p.slots.size();i++){var slot=p.slots.get(i);s.members.add(slot.tile.getBlockPos());s.held.add(p.stacks.get(i).copy());slot.tile.setChangedAndDispatch();}
        host.ae2ts$progress(0);for(var counter:inputs)counter.clear();s.status="";s.changed();return true;
    }
    public static boolean beforeTick(TimeAltarHost host){
        var s=host.ae2ts$timeAltar();s.tick();if(!s.task)return true;
        if(s.completed)return false;
        if(s.node()==null||!s.node().isActive()){s.status="offline";return false;}
        var slots=slots(host);if(slots==null||slots.size()!=s.members.size()||slots.size()!=s.held.size()){s.status="structure";return false;}
        for(int i=0;i<slots.size();i++)if(!slots.get(i).tile.getBlockPos().equals(s.members.get(i))||!ItemStack.matches(slots.get(i).tile.getInventory().getStackInSlot(0),s.held.get(i))){s.status="materials";return false;}
        var c=core(host);var active=host instanceof InfusionAltarTileEntity a?a.getActiveRecipe():((AwakeningAltarTileEntity)host).getActiveRecipe();
        var holder=c.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse(s.recipe)).orElse(null);
        if(holder==null||holder.value()!=active){s.status="recipe";return false;}
        if(host instanceof InfusionAltarTileEntity a)a.activate();else ((AwakeningAltarTileEntity)host).activate();
        s.status="";return true;
    }
    public static void afterTick(TimeAltarHost host){
        var s=host.ae2ts$timeAltar();s.tick();if(!s.task)return;var c=core(host);
        if(!c.getInventory().getStackInSlot(1).isEmpty())s.completed=true;
        if(!s.completed||s.node()==null||!s.node().isActive())return;
        var members=slots(host);
        if(members==null||members.size()!=s.members.size()){s.status="structure";return;}
        for(int i=0;i<members.size();i++)if(!members.get(i).tile.getBlockPos().equals(s.members.get(i))){s.status="structure";return;}
        boolean empty=true;
        for(int index=0;index<s.members.size();index++){
            var pos=s.members.get(index);if(!c.getLevel().hasChunkAt(pos)){empty=false;continue;}
            if(!(c.getLevel().getBlockEntity(pos) instanceof BaseInventoryTileEntity tile)){empty=false;continue;}
            int slots=index==0?2:1;
            for(int slot=0;slot<slots;slot++){
                var old=tile.getInventory().getStackInSlot(slot);if(old.isEmpty())continue;var left=old.copy();var inv=host.getLogic().getReturnInv();
                for(int i=0;i<inv.size()&&!left.isEmpty();i++)left.shrink((int)inv.insert(i,AEItemKey.of(left),left.getCount(),Actionable.MODULATE));
                if(left.getCount()!=old.getCount()){tile.getInventory().setStackInSlot(slot,left);tile.setChangedAndDispatch();}if(!left.isEmpty())empty=false;
            }
        }
        if(empty){s.task=false;s.completed=false;s.recipe="";s.members.clear();s.held.clear();s.status="";}else s.status="return_full";
        host.saveChanges();
    }
}
