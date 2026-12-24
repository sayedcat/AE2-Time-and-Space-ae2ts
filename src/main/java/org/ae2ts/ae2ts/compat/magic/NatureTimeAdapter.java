package org.ae2ts.ae2ts.compat.magic;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEItemKey;
import de.ellpeck.naturesaura.api.NaturesAuraAPI;
import de.ellpeck.naturesaura.blocks.multi.Multiblocks;
import de.ellpeck.naturesaura.blocks.tiles.BlockEntityNatureAltar;
import de.ellpeck.naturesaura.recipes.AltarRecipe;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.mixin.NatureTimeAltarMixinAccess;
import java.util.*;
import static org.ae2ts.ae2ts.compat.magic.TimeMagicNative.*;

public final class NatureTimeAdapter implements Adapter {
    public static final NatureTimeAdapter INSTANCE=new NatureTimeAdapter();
    private static BlockEntityNatureAltar core(TimeMagicHost h){return (BlockEntityNatureAltar)h;}
    private static NatureTimeAltarMixinAccess access(TimeMagicHost h){return (NatureTimeAltarMixinAccess)h;}
    public static boolean structure(TimeMagicHost h){
        var c=core(h);return loaded(c.getLevel(),c.getBlockPos(),4,3,4)&&Multiblocks.ALTAR.isComplete(c.getLevel(),c.getBlockPos());
    }
    public static void refreshCatalysts(TimeMagicHost h){
        var c=core(h);var catalysts=access(h).ae2ts$catalysts();int i=0;
        for(int x=-2;x<=2;x+=4)for(int z=-2;z<=2;z+=4)catalysts[i++]=new ItemStack(c.getLevel().getBlockState(c.getBlockPos().offset(x,1,z)).getBlock());
    }
    @Override public List<Slot> slots(TimeMagicHost h){
        var c=core(h);if(!loaded(c.getLevel(),c.getBlockPos(),4,3,4))return null;
        return List.of(new Slot(c.getBlockPos(),()->c.items.getStackInSlot(0),s->c.items.setStackInSlot(0,s),s->s.getCount()<=1&&c.items.isItemValid(0,s)));
    }
    @Override public Plan plan(TimeMagicHost h,IPatternDetails p,LinkedHashMap<AEItemKey,Long> pool){
        var c=core(h);var state=h.ae2ts$timeMagic();
        if(!structure(h)){state.status="structure";return null;}
        if(access(h).ae2ts$currentRecipe()!=null||!empty(slots(h))){state.status="busy";return null;}
        refreshCatalysts(h);
        if(pool.size()!=1)return null;
        for(var entry:pool.entrySet()){
            if(entry.getValue()!=1)continue;
            var input=entry.getKey().toStack();
            if(input.getCapability(NaturesAuraAPI.AURA_CONTAINER_ITEM_CAPABILITY)!=null)continue;
            var selected=access(h).ae2ts$recipeForInput(input);
            if(selected==null||selected.value().time<=0||!output(p,selected.value().output))continue;
            var slots=slots(h);if(!fits(slots,List.of(input)))continue;
            return new Plan(selected.id().toString(),slots,List.of(input));
        }
        return null;
    }
    @Override public boolean start(TimeMagicHost h,Plan p){
        refreshCatalysts(h);var c=core(h);var r=access(h).ae2ts$recipeForInput(c.items.getStackInSlot(0));
        if(r==null||!r.id().toString().equals(p.recipe())||!structure(h))return false;
        access(h).ae2ts$currentRecipe(r);access(h).ae2ts$timer(0);c.isComplete=true;return true;
    }
    @Override public boolean prepare(TimeMagicHost h){
        var s=h.ae2ts$timeMagic();if(!structure(h)){s.status="structure";return false;}
        refreshCatalysts(h);var c=core(h);var selected=access(h).ae2ts$recipeForInput(c.items.getStackInSlot(0));
        var running=access(h).ae2ts$currentRecipe();
        if(selected==null||!selected.id().toString().equals(s.recipe)||running!=null&&!running.id().equals(selected.id())){s.status="conditions";return false;}
        // Native loadStatic reads NBT before assigning a level, so its recipe holder
        // may be null while the saved timer is intact. Rebind without resetting it.
        if(running==null)access(h).ae2ts$currentRecipe(selected);
        c.isComplete=true;return true;
    }
    @Override public boolean finished(TimeMagicHost h){
        var r=core(h).getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse(h.ae2ts$timeMagic().recipe)).orElse(null);
        return access(h).ae2ts$currentRecipe()==null&&r!=null&&r.value() instanceof AltarRecipe recipe&&ItemStack.matches(core(h).items.getStackInSlot(0),recipe.output);
    }
    public static void afterTick(TimeMagicHost h){
        TimeMagicNative.afterTick(h);var s=h.ae2ts$timeMagic();
        if(s.task&&!s.completed){
            var r=access(h).ae2ts$currentRecipe();if(r!=null&&core(h).container.getStoredAura()<net.minecraft.util.Mth.ceil(r.value().aura/(double)r.value().time))s.status="aura";
            h.saveChanges();
        }
    }
}
