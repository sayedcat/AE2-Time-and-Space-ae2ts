package org.ae2ts.ae2ts.compat.magic;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEItemKey;
import com.klikli_dev.occultism.common.blockentity.*;
import com.klikli_dev.occultism.common.ritual.*;
import com.klikli_dev.occultism.crafting.recipe.RitualRecipe;
import com.klikli_dev.occultism.crafting.recipe.conditionextension.RitualRecipeConditionContext;
import com.klikli_dev.occultism.registry.*;
import com.klikli_dev.occultism.util.ItemNBTUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import java.util.*;
import static org.ae2ts.ae2ts.compat.magic.TimeMagicNative.*;
public final class OccultTimeAdapter implements Adapter {
    public static final OccultTimeAdapter INSTANCE=new OccultTimeAdapter();
    private static GoldenSacrificialBowlBlockEntity core(TimeMagicHost h){return (GoldenSacrificialBowlBlockEntity)h;}
    private static List<Slot> slots(TimeMagicHost h,RitualRecipe r){
        var c=core(h);var pentacle=r.getPentacle();if(pentacle==null)return null;var size=pentacle.getSize();
        if(!loaded(c.getLevel(),c.getBlockPos(),Math.max(8,size.getX()),size.getY()+2,Math.max(8,size.getZ())))return null;
        var out=new ArrayList<Slot>();out.add(slot(c));for(var b:r.getRitual().getSacrificialBowls(c.getLevel(),c.getBlockPos()))out.add(slot(b));return out;
    }
    private static Slot slot(SacrificialBowlBlockEntity b){return new Slot(b.getBlockPos(),()->b.itemStackHandler.getStackInSlot(0),s->b.itemStackHandler.setStackInSlot(0,s),s->s.getCount()<=b.itemStackHandler.getSlotLimit(0));}
    @Override public List<Slot> slots(TimeMagicHost h){var holder=core(h).getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse(h.ae2ts$timeMagic().recipe)).orElse(null);return holder!=null&&holder.value() instanceof RitualRecipe r?slots(h,r):null;}
    private static ItemStack preview(RitualRecipe r,List<ItemStack> stacks){
        var ritual=r.getRitual();var out=r.getResultItem(null).copy();var activation=stacks.getFirst();
        if(ritual instanceof CraftWithSpiritNameRitual||ritual instanceof CraftMinerSpiritRitual)ItemNBTUtil.setBoundSpiritName(out,ItemNBTUtil.getBoundSpiritName(activation));
        else if(ritual instanceof UpgradeRitual){var rarity=out.getRarity();out.applyComponents(stacks.get(1).getComponents());if(activation.has(OccultismDataComponents.SPIRIT_NAME))ItemNBTUtil.setBoundSpiritName(out,ItemNBTUtil.getBoundSpiritName(activation));out.set(net.minecraft.core.component.DataComponents.RARITY,rarity);}
        else if(ritual instanceof RepairRitual){out=activation.copy();out.setDamageValue(0);}
        return out;
    }
    @Override public Plan plan(TimeMagicHost h,IPatternDetails pattern,LinkedHashMap<AEItemKey,Long> pool){
        var c=core(h);var s=h.ae2ts$timeMagic();if(c.getCurrentRitualRecipe()!=null||c.ritualActive)return null;
        for(var holder:c.getLevel().getRecipeManager().getAllRecipesFor(OccultismRecipes.RITUAL_TYPE.get())){
            var r=holder.value();var ritual=r.getRitual();
            if(!(ritual instanceof CraftRitual||ritual instanceof CraftWithSpiritNameRitual||ritual instanceof CraftMinerSpiritRitual||ritual instanceof UpgradeRitual||ritual instanceof RepairRitual)||r.getDuration()<0)continue;
            var needs=new ArrayList<Need>();needs.add(new Need(r.getActivationItem(),1));for(var ingredient:r.getIngredients())needs.add(new Need(ingredient,1));
            var stacks=assign(needs,pool);if(stacks==null||!output(pattern,preview(r,stacks)))continue;
            var slots=slots(h,r);
            if(!empty(slots)||r.getIngredients().size()+1>slots.size()){s.status=slots==null?"structure":"busy";continue;}
            // Native bowls over spirit fire transform on insertion; never commit an input to that layout.
            if(slots.stream().skip(1).anyMatch(x->{var below=c.getLevel().getBlockState(x.pos().below()).getBlock();return below instanceof com.klikli_dev.occultism.common.block.SpiritFireBlock||below==OccultismBlocks.SPIRIT_CAMPFIRE.get();})){s.status="structure";continue;}
            if(!fits(slots,stacks)||r.getPentacle().validate(c.getLevel(),c.getBlockPos())==null){s.status="structure";continue;}
            if(r.getCondition()!=null&&!r.getCondition().test(RitualRecipeConditionContext.of(c))){s.status="conditions";continue;}
            return new Plan(holder.id().toString(),slots,stacks);
        }return null;
    }
    @Override public boolean start(TimeMagicHost h,Plan p){
        var c=core(h);var holder=c.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse(p.recipe())).orElse(null);
        if(holder==null||!(holder.value() instanceof RitualRecipe r)||!r.getRitual().isValid(c.getLevel(),c.getBlockPos(),c,null,c.itemStackHandler.getStackInSlot(0),r.getIngredients()))return false;
        @SuppressWarnings("unchecked") var typed=(RecipeHolder<RitualRecipe>)holder;return c.startRitual(null,c.itemStackHandler.getStackInSlot(0),typed);
    }
    @Override public boolean prepare(TimeMagicHost h){
        var c=core(h);var holder=c.getCurrentRitualRecipe();if(holder==null||!holder.id().toString().equals(h.ae2ts$timeMagic().recipe))return false;
        if(c.remainingAdditionalIngredients==null)h.ae2ts$refresh();
        var r=holder.value();
        if(!r.getRitual().isValid(c.getLevel(),c.getBlockPos(),c,c.castingPlayer,c.itemStackHandler.getStackInSlot(0),c.remainingAdditionalIngredients)){h.ae2ts$timeMagic().status="structure";return false;}
        if(!c.sacrificeFulfilled()||!c.itemUseFulfilled()){h.ae2ts$timeMagic().status="conditions";return false;}
        return true;
    }
    @Override public boolean finished(TimeMagicHost h){return !core(h).ritualActive&&!h.ae2ts$timeMagic().pending.isEmpty();}
}
