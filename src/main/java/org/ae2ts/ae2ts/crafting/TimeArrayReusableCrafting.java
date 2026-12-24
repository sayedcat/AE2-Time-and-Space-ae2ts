package org.ae2ts.ae2ts.crafting;

import appeng.api.config.*;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.stacks.*;
import appeng.crafting.execution.*;
import appeng.crafting.inv.ListCraftingInventory;
import appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.me.service.CraftingService;
import appeng.api.ids.AEComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.mixin.*;

public final class TimeArrayReusableCrafting {
    private TimeArrayReusableCrafting(){}
    public record Step(KeyCounter inputs,KeyCounter returns,GenericStack output){}
    private static final java.util.Map<IPatternDetails,Boolean> CANDIDATES=new java.util.WeakHashMap<>();
    public static boolean candidate(IPatternDetails pattern){
        if(!(pattern instanceof IMolecularAssemblerSupportedPattern)||pattern.getOutputs().size()!=1)return false;
        return CANDIDATES.computeIfAbsent(pattern,p->{
            for(var input:p.getInputs())for(var template:input.getPossibleInputs())
                if(template.what() instanceof AEItemKey && input.getRemainingKey(template.what())!=null)return true;
            return false;
        });
    }
    public static boolean route(IPatternDetails pattern,CraftingService service){
        if(!candidate(pattern))return false;
        return craftingRoute(pattern,service);
    }
    public static boolean craftingRoute(IPatternDetails pattern,CraftingService service){
        if(!(pattern instanceof IMolecularAssemblerSupportedPattern)||pattern.getOutputs().size()!=1)return false;
        for(var provider:service.getProviders(pattern)){
            if(TimeArrayMatrixCrafting.available(provider))return true;
            if(provider instanceof PatternProviderLogic logic
                    && logic.getCraftingLockedReason()==appeng.api.config.LockCraftingMode.NONE
                    && !logic.isBusy()
                    && logic.getConfigManager().getSetting(Settings.LOCK_CRAFTING_MODE)==LockCraftingMode.NONE
                    && ((PatternProviderLogicAccessor)logic).ae2ts$getHost().getBlockEntity() instanceof appeng.api.networking.security.IActionHost host
                    && host.getActionableNode()!=null && host.getActionableNode().isActive()){

                for(var target:ImmediateRoutes.targets(provider)){
                    var crafting=appeng.api.implementations.blockentities.ICraftingMachine.of(target.level(),target.pos(),target.face());
                    if(crafting==null||!crafting.acceptsPlans())continue;
                    for(var machine:ImmediateMachine.find(target.block()))
                        if(machine.recipeKind.equals("minecraft:crafting"))return true;
                }
            }
        }
        return false;
    }
    public static Step prepare(IPatternDetails details,ListCraftingInventory source,Level level){
        if(!candidate(details))return null;
        return prepareCrafting(details,source,level);
    }
    public static Step prepareCrafting(IPatternDetails details,ListCraftingInventory source,Level level){
        if(!(details instanceof IMolecularAssemblerSupportedPattern)||details.getOutputs().size()!=1)return null;
        var scratch=new ListCraftingInventory(k->{});scratch.list.addAll(source.list);
        var expected=new KeyCounter();var containers=new KeyCounter();
        var slots=CraftingCpuHelper.extractPatternInputs(details,scratch,level,expected,containers);if(slots==null)return null;
        var consumed=new KeyCounter();for(var slot:slots)consumed.addAll(slot);
        var grid=new java.util.ArrayList<ItemStack>(java.util.Collections.nCopies(9,ItemStack.EMPTY));
        var pattern=(IMolecularAssemblerSupportedPattern)details;
        pattern.fillCraftingGrid(slots,(slot,stack)->grid.set(slot,stack.copy()));
        // Fluid substitutions stay with the assembler: wrapped fluid stacks are not physical tools.
        for(var in:consumed)if(!(in.getKey() instanceof AEItemKey))return null;
        var input=CraftingInput.ofPositioned(3,3,grid).input();
        var encoded=details.getDefinition().get(AEComponents.ENCODED_CRAFTING_PATTERN);
        if(encoded==null)return null;
        var holder=level.getRecipeManager().byKey(encoded.recipeId());
        if(holder.isEmpty()||!(holder.get().value() instanceof CraftingRecipe recipe)||!recipe.matches(input,level))return null;
        var output=recipe.assemble(input,level.registryAccess());
        var key=AEItemKey.of(output);if(key==null||!key.equals(details.getPrimaryOutput().what())||output.getCount()!=details.getPrimaryOutput().amount())return null;
        var returns=new KeyCounter();
        for(var stack:recipe.getRemainingItems(input))if(!stack.isEmpty())returns.add(AEItemKey.of(stack),stack.getCount());
        return new Step(consumed,returns,new GenericStack(key,output.getCount()));
    }
    public static boolean pay(Step step,IEnergyService energy){
        double power=0;for(var in:step.inputs())power+=(double)in.getLongValue()/in.getKey().getAmountPerOperation();
        if(energy.extractAEPower(power,Actionable.SIMULATE,PowerMultiplier.CONFIG)<power-0.01)return false;
        return energy.extractAEPower(power,Actionable.MODULATE,PowerMultiplier.CONFIG)>=power-0.01;
    }
    /** Legacy diagnostic entry point: workbench execution now belongs to real providers. */
    @Deprecated
    public static int execute(CraftingCpuLogic logic,int budget,CraftingService service,IEnergyService energy,Level level){
        return 0;
    }
}
