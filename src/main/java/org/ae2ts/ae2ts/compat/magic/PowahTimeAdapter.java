package org.ae2ts.ae2ts.compat.magic;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.ae2ts.ae2ts.compat.magic.TimeMagicNative.*;
import owmii.powah.block.energizing.EnergizingOrbTile;
import owmii.powah.recipe.Recipes;
import java.util.*;

public enum PowahTimeAdapter implements Adapter {
    INSTANCE;

    private static EnergizingOrbTile orb(TimeMagicHost host){return (EnergizingOrbTile)host.getBlockEntity();}

    public List<Slot> slots(TimeMagicHost host){
        var tile=orb(host);
        var inventory=tile.getInventory();
        var slots=new ArrayList<Slot>();
        for(int i=1;i<inventory.getSlots();i++){
            int index=i;
            slots.add(new Slot(tile.getBlockPos(),()->inventory.getStackInSlot(index),
                    stack->inventory.setStackInSlot(index,stack),stack->stack.getCount()==1));
        }
        return slots;
    }

    public Plan plan(TimeMagicHost host,IPatternDetails pattern,LinkedHashMap<AEItemKey,Long> pool){
        var tile=orb(host);
        var slots=slots(host);
        if(!tile.getInventory().getStackInSlot(0).isEmpty()||!TimeMagicNative.empty(slots))return null;
        var level=tile.getLevel();
        for(var holder:level.getRecipeManager().getAllRecipesFor(Recipes.ENERGIZING.get())){
            var recipe=holder.value();
            if(!TimeMagicNative.output(pattern,recipe.getResultItem(level.registryAccess())))continue;
            var needs=recipe.getIngredients().stream().map(i->new Need(i,1)).toList();
            if(needs.isEmpty()||needs.size()>slots.size())continue;
            var stacks=TimeMagicNative.assign(needs,pool);
            if(stacks!=null)return new Plan(holder.id().toString(),slots,stacks);
        }
        return null;
    }

    public boolean start(TimeMagicHost host,Plan plan){
        var recipe=orb(host).currRecipe();
        return recipe!=null&&recipe.id().toString().equals(plan.recipe());
    }
    public boolean prepare(TimeMagicHost host){
        var recipe=orb(host).currRecipe();
        return recipe!=null&&recipe.id().toString().equals(host.ae2ts$timeMagic().recipe);
    }
    public boolean finished(TimeMagicHost host){return host.ae2ts$timeMagic().completed;}

    public static void tick(TimeMagicHost host){
        var state=host.ae2ts$timeMagic();
        state.tick();
        if(!state.task)return;
        var tile=orb(host);
        var inv=tile.getInventory();
        // Rods can finish the native recipe between two network ticks.
        if(!state.completed&&inv.getStackInSlot(0).isEmpty()&&TimeMagicNative.beforeTick(host)){
            long missing=tile.getBuffer().getEmpty();
            long paid=missing>0&&ModList.get().isLoaded("appflux")?extract(host,missing):0;
            if(paid>0||missing==0){
                tile.fillEnergy(paid);
                host.saveChanges();
            }
            if(paid<missing)state.status="fe";
        }
        if(!state.completed&&!inv.getStackInSlot(0).isEmpty()&&TimeMagicNative.empty(INSTANCE.slots(host))){
            TimeMagicNative.capture(host,inv.getStackInSlot(0));
            inv.setStackInSlot(0,ItemStack.EMPTY);
            state.completed=true;
        }
        if(state.completed)TimeMagicNative.afterTick(host);
    }

    // Powah's native buffer already uses FE (4 FE = 4 RF = 2 AE = 10 J = 1 EU).
    private static long extract(TimeMagicHost host,long missing){
        var key=com.glodblock.github.appflux.common.me.key.FluxKey.of(
                com.glodblock.github.appflux.common.me.key.type.EnergyType.FE);
        return host.getActionableNode().getGrid().getStorageService().getInventory()
                .extract(key,missing,Actionable.MODULATE,IActionSource.ofMachine(host));
    }
}
