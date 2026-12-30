package org.ae2ts.ae2ts;

import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ae2ts_internal") @PrefixGameTestTemplate(false)
public final class InternalInstantGameTests {
    @GameTest(template="hollow_empty",batch="internal_server_energy",timeoutTicks=40)
    public static void genericServerEquationChargesEveryCopy(GameTestHelper h){
        h.setBlock(1,1,1,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.runAtTickTime(10,()->{
            var host=(appeng.blockentity.networking.CreativeEnergyCellBlockEntity)h.getBlockEntity(new net.minecraft.core.BlockPos(1,1,1));
            var iron=appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.IRON_INGOT);var gold=appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.GOLD_INGOT);
            var equation=new org.ae2ts.ae2ts.machine.TierRecipeCatalog.Entry(net.minecraft.resources.ResourceLocation.parse("instant_filter:energy"),5,java.util.List.of(new org.ae2ts.ae2ts.machine.TierRecipeCatalog.Input(java.util.List.of(iron),1)),java.util.List.of(new appeng.api.stacks.GenericStack(gold,1)),1,20,0,true);
            var inputs=new appeng.api.stacks.KeyCounter();inputs.add(iron,10);
            var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(java.util.List.of(new appeng.api.stacks.GenericStack(iron,1)),java.util.List.of(new appeng.api.stacks.GenericStack(gold,1))),h.getLevel());
            var work=new org.ae2ts.ae2ts.machine.TierNetworkWork(5);
            h.assertTrue(work.accept(host,1,pattern,new appeng.api.stacks.KeyCounter[]{inputs},java.util.List.of(equation)),"Ten real inputs enter server queue");
            var storage=new appeng.api.storage.MEStorage(){public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("energy fixture");}public void getAvailableStacks(appeng.api.stacks.KeyCounter out){}};
            var energy=new double[]{0};
            var grid=(appeng.api.networking.IGrid)java.lang.reflect.Proxy.newProxyInstance(appeng.api.networking.IGrid.class.getClassLoader(),new Class<?>[]{appeng.api.networking.IGrid.class},(proxy,method,args)->{
                if(method.getName().equals("getStorageService"))return java.lang.reflect.Proxy.newProxyInstance(appeng.api.networking.storage.IStorageService.class.getClassLoader(),new Class<?>[]{appeng.api.networking.storage.IStorageService.class},(p,m,a)->m.getName().equals("getInventory")?storage:null);
                if(method.getName().equals("getEnergyService"))return java.lang.reflect.Proxy.newProxyInstance(appeng.api.networking.energy.IEnergyService.class.getClassLoader(),new Class<?>[]{appeng.api.networking.energy.IEnergyService.class},(p,m,a)->{if(m.getName().equals("extractAEPower")){if(a[1]==appeng.api.config.Actionable.MODULATE)energy[0]+=(double)a[0];return a[0];}return null;});
                return null;
            });
            long[] output={0};for(int attempt=0;attempt<20&&work.hasContents();attempt++)work.settleInternal(host,grid,appeng.api.networking.security.IActionSource.empty(),s->{output[0]+=s.amount();return s.amount();},java.util.Map.of(equation.id(),equation));
            h.assertTrue(output[0]==10&&Math.abs(energy[0]-200)<.0001,"Generic recipe pays 20 AE for each of ten copies without machine discount");h.succeed();
        });
    }
    @GameTest(template="hollow_empty",batch="internal_server_equation",timeoutTicks=260)
    public static void serverFilterKeepsComponentsFluidsAndAllOutputs(GameTestHelper h){
        var level=h.getLevel();var manager=level.getRecipeManager();var originals=new java.util.ArrayList<net.minecraft.world.item.crafting.RecipeHolder<?>>(manager.getRecipes());
        var iron=appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.IRON_INGOT);var gold=appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.GOLD_INGOT);
        var water=appeng.api.stacks.AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER);
        var named=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER);named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("server-component"));
        var paper=appeng.api.stacks.AEItemKey.of(named);
        var inputs=java.util.List.of(new appeng.api.stacks.GenericStack(iron,2),new appeng.api.stacks.GenericStack(water,1000));
        var outputs=java.util.List.of(new appeng.api.stacks.GenericStack(paper,1),new appeng.api.stacks.GenericStack(gold,3));
        var recipes=new java.util.ArrayList<>(originals);recipes.add(new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceLocation.parse("instant_filter:components"),new org.ae2ts.ae2ts.factory.FactoryRecipe(inputs,outputs,1,0)));manager.replaceRecipes(recipes);
        h.runAtTickTime(100,()->{
            try{
                var correct=appeng.api.crafting.PatternDetailsHelper.decodePattern(appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(inputs,outputs),level);
                h.assertTrue(org.ae2ts.ae2ts.crafting.ServerInstantRecipes.match(level,correct).kind()==org.ae2ts.ae2ts.crafting.ServerInstantRecipes.Kind.INTERNAL,"Full fluid and component equation accepted");
                var missing=appeng.api.crafting.PatternDetailsHelper.decodePattern(appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(inputs,java.util.List.of(outputs.getFirst())),level);
                h.assertTrue(org.ae2ts.ae2ts.crafting.ServerInstantRecipes.match(level,missing).kind()==org.ae2ts.ae2ts.crafting.ServerInstantRecipes.Kind.EXTERNAL,"Missing coproduct rejected");
                var plain=java.util.List.of(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.PAPER),1),outputs.get(1));
                var changed=appeng.api.crafting.PatternDetailsHelper.decodePattern(appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(inputs,plain),level);
                h.assertTrue(org.ae2ts.ae2ts.crafting.ServerInstantRecipes.match(level,changed).kind()==org.ae2ts.ae2ts.crafting.ServerInstantRecipes.Kind.EXTERNAL,"Component mismatch rejected");
                h.succeed();
            }finally{manager.replaceRecipes(originals);}
        });
    }
    @GameTest(template="hollow_empty",batch="internal_server_reload",timeoutTicks=400)
    public static void serverFilterReloadInvalidatesPositiveAndNegative(GameTestHelper h){
        var level=h.getLevel();var manager=level.getRecipeManager();var original=new java.util.ArrayList<net.minecraft.world.item.crafting.RecipeHolder<?>>(manager.getRecipes());
        var iron=appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.IRON_INGOT);var gold=appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.GOLD_INGOT);
        var definition=appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(java.util.List.of(new appeng.api.stacks.GenericStack(iron,2)),java.util.List.of(new appeng.api.stacks.GenericStack(gold,3)));
        var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(definition,level);
        var recipe=new org.ae2ts.ae2ts.factory.FactoryRecipe(java.util.List.of(new appeng.api.stacks.GenericStack(iron,2)),java.util.List.of(new appeng.api.stacks.GenericStack(gold,3)),1,0);
        var holder=new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceLocation.parse("instant_filter:live"),recipe);
        h.runAtTickTime(80,()->{
            h.assertTrue(org.ae2ts.ae2ts.crafting.ServerInstantRecipes.match(level,pattern).kind()==org.ae2ts.ae2ts.crafting.ServerInstantRecipes.Kind.EXTERNAL,"Absent server equation is external");
            var updated=new java.util.ArrayList<>(original);updated.add(holder);manager.replaceRecipes(updated);
            h.assertTrue(org.ae2ts.ae2ts.crafting.ServerInstantRecipes.match(level,pattern).kind()==org.ae2ts.ae2ts.crafting.ServerInstantRecipes.Kind.BUILDING,"Reload never reuses stale negative match");
            h.runAfterDelay(80,()->{
                h.assertTrue(org.ae2ts.ae2ts.crafting.ServerInstantRecipes.match(level,pattern).kind()==org.ae2ts.ae2ts.crafting.ServerInstantRecipes.Kind.INTERNAL,"New real server recipe becomes internal");
                var wrong=appeng.api.crafting.PatternDetailsHelper.decodePattern(appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(java.util.List.of(new appeng.api.stacks.GenericStack(iron,1)),java.util.List.of(new appeng.api.stacks.GenericStack(gold,3))),level);
                h.assertTrue(org.ae2ts.ae2ts.crafting.ServerInstantRecipes.match(level,wrong).kind()==org.ae2ts.ae2ts.crafting.ServerInstantRecipes.Kind.EXTERNAL,"Same output with wrong input quantity rejected");
                manager.replaceRecipes(original);
                h.assertTrue(org.ae2ts.ae2ts.crafting.ServerInstantRecipes.match(level,pattern).kind()==org.ae2ts.ae2ts.crafting.ServerInstantRecipes.Kind.BUILDING,"Removed recipe invalidates cached positive match");
                h.runAfterDelay(80,()->{h.assertTrue(org.ae2ts.ae2ts.crafting.ServerInstantRecipes.match(level,pattern).kind()==org.ae2ts.ae2ts.crafting.ServerInstantRecipes.Kind.EXTERNAL,"Removed recipe no longer permits instant output");h.succeed();});
            });
        });
    }
    @GameTest(template="hollow_empty",batch="internal_inscriber_dynamic",timeoutTicks=40)
    public static void inscriberNativeRecipeIsVerified(GameTestHelper h){
        h.setBlock(1,1,1,appeng.core.definitions.AEBlocks.INSCRIBER.block());
        var block=h.getBlockEntity(new net.minecraft.core.BlockPos(1,1,1));
        var holder=java.util.stream.StreamSupport.stream(appeng.blockentity.misc.InscriberRecipes.getRecipes(h.getLevel()).spliterator(),false).filter(r->r.value().getProcessType()==appeng.recipes.handlers.InscriberProcessType.PRESS).findFirst().orElseThrow();
        var recipe=holder.value();var inputs=new java.util.ArrayList<appeng.api.stacks.GenericStack>();
        inputs.add(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(recipe.getMiddleInput().getItems()[0]),1));
        for(var ingredient:java.util.List.of(recipe.getTopOptional(),recipe.getBottomOptional()))if(!ingredient.isEmpty())inputs.add(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(ingredient.getItems()[0]),1));
        var result=recipe.getResultItem(h.getLevel().registryAccess());
        var definition=appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(inputs,java.util.List.of(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(result),result.getCount())));
        var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(definition,h.getLevel());
        try{
            var machines=Class.forName("org.ae2ts.ae2ts.crafting.ImmediateMachine");var find=machines.getDeclaredMethod("find",net.minecraft.world.level.block.entity.BlockEntity.class);find.setAccessible(true);
            var machine=((java.util.List<?>)find.invoke(null,block)).getFirst();
            var check=Class.forName("org.ae2ts.ae2ts.crafting.ImmediateRecipeCheck").getDeclaredMethod("matches",machines,appeng.api.crafting.IPatternDetails.class,net.minecraft.world.level.Level.class);check.setAccessible(true);
            h.assertTrue((boolean)check.invoke(null,machine,pattern,h.getLevel()),"Native inscriber recipe directory participates in validation");
            h.succeed();
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
    @GameTest(template="hollow_empty",batch="internal_assembly",timeoutTicks=800)
    public static void assemblyUsesPaidInternalLedger(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,11);}
    @GameTest(template="hollow_empty",batch="internal_fallback",timeoutTicks=450)
    public static void serverSmeltingUsesCpuWithoutMachineAdapter(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,10);}
    @GameTest(template="hollow_empty",batch="internal_virtual_dispatch",timeoutTicks=450)
    public static void virtualPatternStillDispatchesNormally(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,12);}
    @GameTest(template="hollow_empty",batch="internal_recall_furnace",timeoutTicks=450)
    public static void ownedFurnaceInputsMoveOnceIntoCpu(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,13);}
    @GameTest(template="hollow_empty",batch="internal_server_cancel",timeoutTicks=450)
    public static void serverRecipeCancelReturnsOnlyMaterials(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,14);}
    @GameTest(template="hollow_empty",batch="internal_forged",timeoutTicks=400)
    public static void forgedProcessingCannotCreateOutput(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,9);}
    @GameTest(template="hollow_empty",batch="internal_native",timeoutTicks=400)
    public static void nativeOrderMovesIntoCpu(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,5);}
    @GameTest(template="hollow_empty",batch="internal_time",timeoutTicks=400)
    public static void recipeTimeChargedOnce(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,true,true,7);}
    @GameTest(template="hollow_empty",batch="internal_workbench",timeoutTicks=350)
    public static void workbenchUsesCpuAndLiveRecipe(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,8);}
    @GameTest(template="hollow_empty",batch="internal_codec",timeoutTicks=20)
    public static void fixedOrderSurvivesCodec(GameTestHelper h){
        var key=appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.DIAMOND);
        var n=org.ae2ts.ae2ts.crafting.amount.ExactCount.of(100);
        var a=new org.ae2ts.ae2ts.crafting.amount.ExactStatusEntry(2,key,n,n,n,true);
        var b=new org.ae2ts.ae2ts.crafting.amount.ExactStatusEntry(1,key,n,n,n,true);
        var buf=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
        try{a.writeExact(buf);buf.readVarLong();var copy=org.ae2ts.ae2ts.crafting.amount.ExactStatusEntry.readExact(buf);
            h.assertTrue(copy.fixedOrder&&copy.compareTo(b)>0,"Wire status preserves row-major serial ordering");
            buf.clear();var zero=org.ae2ts.ae2ts.crafting.amount.ExactCount.ZERO;
            var finished=new org.ae2ts.ae2ts.crafting.amount.ExactStatusEntry(2,key,zero,zero,zero,true,true);
            finished.writeExact(buf);buf.readVarLong();var done=org.ae2ts.ae2ts.crafting.amount.ExactStatusEntry.readExact(buf);
            h.assertTrue(done.completed&&!done.isDeleted()&&done.getStoredAmount()==0&&done.compareTo(b)>0,"Completed row retains position without inventing stored quantity");
        }finally{buf.release();}h.succeed();
    }
    @GameTest(template="hollow_empty",batch="internal_factory",timeoutTicks=400)
    public static void factoryRecallsReloadsAndSettles(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,4);}
    @GameTest(template="hollow_empty",batch="internal_hollow",timeoutTicks=400)
    public static void hollowRecallsReloadsAndSettles(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,true,true,4);}
    @GameTest(template="hollow_empty",batch="internal_cancel",timeoutTicks=400)
    public static void cancelUnpaidCpuCustody(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,6);}
}
