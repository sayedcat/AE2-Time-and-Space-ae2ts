package org.ae2ts.ae2ts.crafting;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.energy.IEnergyService;
import appeng.crafting.execution.CraftingCpuLogic;
import appeng.crafting.inv.ListCraftingInventory;
import appeng.me.service.CraftingService;
import net.minecraft.world.level.Level;
/** Compatibility entry point; all reusable crafting now shares the generic executor. */
public final class TimeArrayEssenceCrafting {
    private TimeArrayEssenceCrafting(){}
    public static boolean candidate(IPatternDetails p){return TimeArrayReusableCrafting.candidate(p);}
    public static boolean route(IPatternDetails p,CraftingService s){return TimeArrayReusableCrafting.route(p,s);}
    public static TimeArrayReusableCrafting.Step prepare(IPatternDetails p,ListCraftingInventory i,Level l){return TimeArrayReusableCrafting.prepare(p,i,l);}
    public static boolean pay(TimeArrayReusableCrafting.Step step,IEnergyService e){return TimeArrayReusableCrafting.pay(step,e);}
    public static int execute(CraftingCpuLogic l,int b,CraftingService s,IEnergyService e,Level w){return TimeArrayReusableCrafting.execute(l,b,s,e,w);}
}
