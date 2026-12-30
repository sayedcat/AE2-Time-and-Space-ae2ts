package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.hollow.*;
import org.ae2ts.ae2ts.machine.BatchRecipe;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TianshuCubeBatchGameTests {
    @GameTest(template="hollow_empty",batch="addon_hollow_bulk",timeoutTicks=250)
    public static void hollowBulk(GameTestHelper h){AddonFeedingGameTests.run(h,true,false,4096);}
    @GameTest(template="hollow_empty",batch="addon_factory_bulk",timeoutTicks=250)
    public static void factoryBulk(GameTestHelper h){AddonFeedingGameTests.run(h,false,false,4096);}
    private static ItemStack pattern(List<GenericStack> inputs,AEItemKey output){
        return PatternDetailsHelper.encodeProcessingPattern(inputs,List.of(new GenericStack(output,1)));
    }
    private static RecipeHolder<BatchRecipe> recipe(String name,List<ItemsInput> inputs,Item output){
        return new RecipeHolder<>(ResourceLocation.parse("tianshu_cube:"+name),new BatchRecipe("injector",
                inputs.stream().map(i->new BatchRecipe.Input(Ingredient.of(i.item()),i.count())).toList(),
                new ItemStack(output),3,0,0));
    }
    private record ItemsInput(Item item,int count){}

    @GameTest(template="hollow_empty",batch="tianshu_cube_branches",timeoutTicks=250)
    public static void twoBranchesDispatchTogetherAndJoin(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(56,3,56));
        AddonFeedingGameTests.loadMachineChunks(h,origin,true);
        for(var c:HollowStructure.cells())level.setBlock(c.at(origin,Direction.NORTH),c.block().defaultBlockState(),3);
        var cube=(HollowBlockEntity)level.getBlockEntity(origin);var provider=cube.provider();
        level.setBlock(provider.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var iron=AEItemKey.of(Items.IRON_INGOT);var copper=AEItemKey.of(Items.COPPER_INGOT);
        var gold=AEItemKey.of(Items.GOLD_INGOT);var diamond=AEItemKey.of(Items.DIAMOND);var emerald=AEItemKey.of(Items.EMERALD);
        var encoded=List.of(pattern(List.of(new GenericStack(iron,1)),gold),
                pattern(List.of(new GenericStack(copper,1)),diamond),
                pattern(List.of(new GenericStack(gold,1),new GenericStack(diamond,1)),emerald));
        for(int i=0;i<encoded.size();i++)provider.getLogic().getPatternInv().setItemDirect(i,encoded.get(i));
        var recipes=new ArrayList<RecipeHolder<?>>(level.getRecipeManager().getRecipes());
        // The ordered test uses the same input/output pairs with a different time cost.
        recipes.removeIf(r->Set.of("tianshu_cube","ordered_machine").contains(r.id().getNamespace()));
        recipes.add(recipe("gold",List.of(new ItemsInput(Items.IRON_INGOT,1)),Items.GOLD_INGOT));
        recipes.add(recipe("diamond",List.of(new ItemsInput(Items.COPPER_INGOT,1)),Items.DIAMOND));
        recipes.add(recipe("join",List.of(new ItemsInput(Items.GOLD_INGOT,1),new ItemsInput(Items.DIAMOND,1)),Items.EMERALD));
        level.getRecipeManager().replaceRecipes(recipes);provider.getLogic().updatePatterns();
        h.runAtTickTime(70,()->{
            h.assertTrue(level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(origin)),"Machine chunk ticking");
            var fixture=AddonFeedingGameTests.pool(h,"wheel",origin,provider);var grid=provider.getMainNode().getGrid();
            MachineReflection.call(fixture.pool(),"reconfigure",1_048_576L,65535,Long.MAX_VALUE,true);
            var stock=new KeyCounter();stock.set(iron,4196);stock.set(copper,4196);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Finite branch stock");}
                public long extract(AEKey key,long n,Actionable action,IActionSource source){
                    long amount=Math.min(n,stock.get(key));if(action==Actionable.MODULATE)stock.remove(key,amount);return amount;
                }
                public long insert(AEKey key,long n,Actionable action,IActionSource source){if(action==Actionable.MODULATE)stock.add(key,n);return n;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
            }));provider.getLogic().updatePatterns();
            h.runAfterDelay(10,()->{
                var patterns=encoded.stream().map(p->PatternDetailsHelper.decodePattern(p,level)).toList();
                var tasks=new LinkedHashMap<IPatternDetails,Long>();for(var p:patterns)tasks.put(p,4096L);
                var used=new KeyCounter();used.set(iron,4096);used.set(copper,4096);
                var plan=new appeng.crafting.CraftingPlan(new GenericStack(emerald,4096),1024,false,false,used,new KeyCounter(),new KeyCounter(),tasks);
                var result=fixture.submit(grid,plan);h.assertTrue(result.successful(),"Native Tianshu accepts joined branch plan");
                var cpu=fixture.children().getFirst();long start=System.nanoTime();
                MachineReflection.call(fixture.pool(),"tickCraftingLogic",grid.getEnergyService(),grid.getCraftingService());
                var views=cube.taskViews(0,10);
                h.assertTrue(views.size()==2&&views.stream().allMatch(v->v.remaining()==4096),
                        "One CPU update dispatches both 4096-copy branches before either produces output");
                System.out.println("TIANSHU TWO BRANCH HANDOFF ns="+(System.nanoTime()-start));
                for(int i=0;i<8;i++){
                    cube.tick();MachineReflection.call(fixture.pool(),"tickCraftingLogic",grid.getEnergyService(),grid.getCraftingService());
                }
                h.runAfterDelay(30,()->{
                    h.assertTrue(!cpu.isBusy()&&!cube.hasContents(),"Joined order and cube finish");
                    h.assertTrue(stock.get(iron)==100&&stock.get(copper)==100&&stock.get(gold)==0&&stock.get(diamond)==0&&stock.get(emerald)==4096,
                            "Both branch materials and final outputs conserve exact quantities");
                    // Refused handoffs must retain the caller's one-copy template.
                    var template=new KeyCounter();template.set(iron,1);
                    level.removeBlock(origin,false);
                    h.assertTrue(((Number)MachineReflection.call(provider.getLogic(),"pushBatch",patterns.getFirst(),new KeyCounter[]{template},4096L)).longValue()==4096&&template.get(iron)==1,
                            "Dismantled cube refuses the complete batch without consuming inputs");
                    System.out.println("TIANSHU TWO BRANCH JOIN PASSED copies=4096");h.succeed();
                });
            });
        });
    }
}
