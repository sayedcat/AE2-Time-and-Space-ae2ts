package org.ae2ts.ae2ts.compat.magic;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEItemKey;
import com.hollingsworth.arsnouveau.api.ArsNouveauAPI;
import com.hollingsworth.arsnouveau.api.util.SourceUtil;
import com.hollingsworth.arsnouveau.common.block.tile.*;
import com.hollingsworth.arsnouveau.common.crafting.recipes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import java.util.*;
import static org.ae2ts.ae2ts.compat.magic.TimeMagicNative.*;
public final class ArsTimeAdapter implements Adapter {
    public static final ArsTimeAdapter INSTANCE=new ArsTimeAdapter();
    private static EnchantingApparatusTile core(TimeMagicHost h){return (EnchantingApparatusTile)h;}
    @Override public List<Slot> slots(TimeMagicHost h){
        var c=core(h);if(!loaded(c.getLevel(),c.getBlockPos(),3,3,3))return null;
        var out=new ArrayList<Slot>();out.add(new Slot(c.getBlockPos(),c::getStack,c::setStack,s->s.getCount()<=1));
        for(var pos:c.pedestalList()){
            if(!(c.getLevel().getBlockEntity(pos) instanceof ArcanePedestalTile p))return null;
            out.add(new Slot(pos,p::getStack,p::setStack,s->s.getCount()<=1));
        }return out;
    }
    private static boolean structure(EnchantingApparatusTile c){
        var facing=c.getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING);
        var base=c.getLevel().getBlockState(c.getBlockPos().relative(facing.getOpposite()));
        return base.getBlock() instanceof com.hollingsworth.arsnouveau.common.block.ArcaneCore&&base.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING).getAxis().test(facing);
    }
    @Override public Plan plan(TimeMagicHost h,IPatternDetails pattern,LinkedHashMap<AEItemKey,Long> pool){
        var c=core(h);var s=h.ae2ts$timeMagic();var slots=slots(h);if(!structure(c)){s.status="structure";return null;}if(c.isCrafting||!empty(slots)){s.status=slots==null?"structure":"busy";return null;}
        for(var holder:ArsNouveauAPI.getInstance().getEnchantingApparatusRecipes(c.getLevel())){
            if(!(holder.value() instanceof EnchantingApparatusRecipe r)||r.pedestalItems().size()+1>slots.size())continue;
            for(var center:pool.keySet()){
                if(!(r instanceof EnchantmentRecipe)&&!r.reagent().test(center.toStack()))continue;
                var needs=new ArrayList<Need>();needs.add(new Need(Ingredient.of(center.toStack()),1));for(var ingredient:r.pedestalItems())needs.add(new Need(ingredient,1));
                var stacks=assign(needs,pool);if(stacks==null||!fits(slots,stacks))continue;
                var input=new ApparatusRecipeInput(stacks.getFirst(),stacks.subList(1,stacks.size()),null);
                var selected=IEnchantingRecipe.getRecipe(c.getLevel(),input);if(selected==null||selected.value()!=r||!output(pattern,r.assemble(input,c.getLevel().registryAccess())))continue;
                if(r.consumesSource()&&!SourceUtil.hasSourceNearby(c.getBlockPos(),c.getLevel(),10,r.sourceCost())){s.status="source";continue;}
                return new Plan(holder.id().toString(),slots,stacks);
            }
        }return null;
    }
    @Override public boolean start(TimeMagicHost h,Plan p){return core(h).attemptCraft(core(h).getStack(),null);}
    @Override public boolean prepare(TimeMagicHost h){
        var c=core(h);var r=c.getRecipe(c.getStack(),null);var holder=c.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse(h.ae2ts$timeMagic().recipe)).orElse(null);
        return structure(c)&&holder!=null&&r==holder.value()&&c.isCrafting;
    }
    @Override public boolean finished(TimeMagicHost h){return !core(h).isCrafting&&!core(h).getStack().isEmpty();}
}
