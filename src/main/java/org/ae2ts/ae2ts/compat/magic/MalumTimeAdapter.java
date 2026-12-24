package org.ae2ts.ae2ts.compat.magic;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEItemKey;
import com.sammy.malum.common.block.curiosities.spirit_altar.*;
import com.sammy.malum.common.recipe.SpiritInfusionRecipe;
import com.sammy.malum.registry.common.recipe.MalumRecipeTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import java.util.*;
import static org.ae2ts.ae2ts.compat.magic.TimeMagicNative.*;
public final class MalumTimeAdapter implements Adapter {
    public static final MalumTimeAdapter INSTANCE=new MalumTimeAdapter();
    private static SpiritAltarBlockEntity core(TimeMagicHost h){return (SpiritAltarBlockEntity)h;}
    private static void add(List<Slot> out,net.minecraft.core.BlockPos pos,IItemHandlerModifiable inv){for(int i=0;i<inv.getSlots();i++){int slot=i;out.add(new Slot(pos,()->inv.getStackInSlot(slot),s->{inv.setStackInSlot(slot,s);},s->inv.insertItem(slot,s,true).isEmpty()));}}
    @Override public List<Slot> slots(TimeMagicHost h){var c=core(h);if(!loaded(c.getLevel(),c.getBlockPos(),4,3,4))return null;
        var out=new ArrayList<Slot>();add(out,c.getBlockPos(),c.inventory);add(out,c.getBlockPos(),c.spiritInventory);
        for(var p:AltarCraftingHelper.capturePedestals(c.getLevel(),c.getBlockPos()))add(out,p.getAccessPointBlockPos(),p.getSuppliedInventory());return out;
    }
    @Override public Plan plan(TimeMagicHost h,IPatternDetails pattern,LinkedHashMap<AEItemKey,Long> pool){
        var c=core(h);var s=h.ae2ts$timeMagic();var slots=slots(h);if(!empty(slots)||!c.extrasInventory.isEmpty()||c.isCrafting){s.status=slots==null?"structure":"busy";return null;}
        for(var holder:c.getLevel().getRecipeManager().getAllRecipesFor(MalumRecipeTypes.SPIRIT_INFUSION.get())){
            var r=holder.value();var needs=new ArrayList<Need>();needs.add(new Need(r.input.ingredient(),r.input.count()));for(var spirit:r.spirits)needs.add(new Need(Ingredient.of(spirit.asItemStack()),spirit.count()));for(var e:r.extraInputs)needs.add(new Need(e.ingredient(),e.count()));
            if(r.spirits.size()>c.spiritInventory.getSlots()||r.extraInputs.size()>slots.size()-1-c.spiritInventory.getSlots())continue;
            var compact=assign(needs,pool);if(compact==null||!output(pattern,r.getOutput((ServerLevel)c.getLevel(),compact.getFirst())))continue;
            var stacks=new ArrayList<ItemStack>(Collections.nCopies(slots.size(),ItemStack.EMPTY));stacks.set(0,compact.getFirst());for(int i=0;i<r.spirits.size();i++)stacks.set(1+i,compact.get(1+i));for(int i=0;i<r.extraInputs.size();i++)stacks.set(1+c.spiritInventory.getSlots()+i,compact.get(1+r.spirits.size()+i));
            if(fits(slots,stacks))return new Plan(holder.id().toString(),slots,stacks);
        }return null;
    }
    @Override public boolean start(TimeMagicHost h,Plan p){
        var c=core(h);h.ae2ts$refresh();
        var r=c.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse(p.recipe())).orElse(null);return r!=null&&c.recipe==r.value();
    }
    @Override public boolean prepare(TimeMagicHost h){
        var c=core(h);h.ae2ts$refresh();
        var r=c.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse(h.ae2ts$timeMagic().recipe)).orElse(null);if(r==null||r.value()!=c.recipe)return false;
        return true;
    }
    @Override public boolean finished(TimeMagicHost h){return !h.ae2ts$timeMagic().pending.isEmpty();}
}
