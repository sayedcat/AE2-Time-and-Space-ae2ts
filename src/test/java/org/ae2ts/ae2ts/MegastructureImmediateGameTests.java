package org.ae2ts.ae2ts;

import java.util.*;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.crafting.CraftingPlan;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.machine.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class MegastructureImmediateGameTests {
    static final AEItemKey A=AEItemKey.of(Items.IRON_INGOT),B=AEItemKey.of(Items.GOLD_INGOT),C=AEItemKey.of(Items.DIAMOND);
    @GameTest(template="empty",batch="instant_factory_single",timeoutTicks=220)
    public static void factorySingleReactant(GameTestHelper h){run(h,false,false);}
    @GameTest(template="empty",batch="instant_cube_single",timeoutTicks=220)
    public static void cubeSingleReactant(GameTestHelper h){run(h,true,false);}
    @GameTest(template="empty",batch="instant_factory_cycle",timeoutTicks=220)
    public static void factoryOrderedCycle(GameTestHelper h){run(h,false,true);}
    @GameTest(template="empty",batch="instant_cube_cycle",timeoutTicks=220)
    public static void cubeOrderedCycle(GameTestHelper h){run(h,true,true);}
    static void run(GameTestHelper h,boolean hollow,boolean cycle){
        var level=h.getLevel();var port=EulerTimeArrayGameTests.build(h);
        var units=TimeCubeUnitControl.cells(port.getBlockPos());
        for(int i=0;i<4;i++)level.setBlock(units.get(i),AeUnitRegistration.INSTANT_EXECUTION.block().get().defaultBlockState(),2);
        var near=h.absolutePos(new BlockPos((hollow?1000:500)+(cycle?10000:0),5,0));
        var origin=new BlockPos(near.getX(),100,near.getZ());
        for(int x=(origin.getX()-30)>>4;x<=(origin.getX()+30)>>4;x++)for(int z=(origin.getZ()-5)>>4;z<=(origin.getZ()+55)>>4;z++){level.setChunkForced(x,z,true);level.getChunk(x,z);}
        if(hollow)for(int y=0;y<49;y++)for(int d=0;d<49;d++)for(int x=-24;x<=24;x++){
            var at=new org.ae2ts.ae2ts.hollow.HollowStructure.Cell(x,y,d,net.minecraft.world.level.block.Blocks.AIR).at(origin,Direction.NORTH);
            level.setBlock(at,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),2);
        }
        if(hollow)for(var cell:org.ae2ts.ae2ts.hollow.HollowBlueprint.legacy().cells()){var at=cell.at(origin,Direction.NORTH);level.setChunkForced(at.getX()>>4,at.getZ()>>4,true);level.setBlock(at,cell.block().defaultBlockState(),2);}
        else for(var cell:org.ae2ts.ae2ts.factory.FactoryStructure.cells())level.setBlock(cell.at(origin,Direction.NORTH),cell.block().defaultBlockState(),2);
        var controller=level.getBlockEntity(origin);
        var provider=hollow?((org.ae2ts.ae2ts.hollow.HollowBlockEntity)controller).provider():((org.ae2ts.ae2ts.factory.FactoryBlockEntity)controller).provider();
        level.setBlock(provider.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var recipes=new ArrayList<RecipeHolder<?>>(level.getRecipeManager().getRecipes());
        var suffix=hollow?"cube":"factory";
        var ids=new ArrayList<ResourceLocation>();
        var ins=List.of(Items.IRON_INGOT,Items.GOLD_INGOT,Items.GOLD_INGOT);
        var outs=List.of(new ItemStack(Items.GOLD_INGOT,2),new ItemStack(Items.IRON_INGOT),new ItemStack(Items.DIAMOND));
        for(int i=0;i<3;i++){
            var id=ResourceLocation.parse("ae2ts:instant_"+suffix+"_"+i);ids.add(id);recipes.removeIf(r->r.id().equals(id));
            recipes.add(new RecipeHolder<>(id,new BatchRecipe("assembly",List.of(new BatchRecipe.Input(Ingredient.of(ins.get(i)),1)),outs.get(i),32000,1600,1000)));
        }
        level.getRecipeManager().replaceRecipes(recipes);
        var patterns=new ArrayList<IPatternDetails>();
        for(int i=0;i<3;i++)patterns.add(PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(AEItemKey.of(ins.get(i)),1)),List.of(new GenericStack(AEItemKey.of(outs.get(i)),outs.get(i).getCount()))),level));
        var stock=new KeyCounter();stock.set(A,1);var result=new KeyCounter();
        var time=new org.ae2ts.ae2ts.storage.TimeStorageCellInventory(ModItem.TIME_STORAGE_CELL_1K.toStack(),null);
        h.runAtTickTime(90,()->{
            h.assertTrue(provider.getMainNode().isReady(),"AE native lifecycle initialized provider without manual node creation");
            GridHelper.createConnection(port.mainNode().getNode(),provider.getMainNode().getNode());
            var logic=provider.getLogic();for(int i=0;i<3;i++)logic.getPatternInv().setItemDirect(i,patterns.get(i).getDefinition().toStack());logic.updatePatterns();
            port.refreshCubeAnimation();port.craftingCpu().refresh();
            var grid=port.mainNode().getGrid();grid.getStorageService().addGlobalStorageProvider(m->m.mount(time));grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Finite instant fixture");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);out.addAll(result);}
                public long extract(AEKey key,long n,Actionable mode,IActionSource source){long take=Math.min(n,stock.get(key));if(mode==Actionable.MODULATE)stock.remove(key,take);return take;}
                public long insert(AEKey key,long n,Actionable mode,IActionSource source){if(mode==Actionable.MODULATE)result.add(key,n);return n;}
            }));
        });
        h.runAtTickTime(96,()->{
            h.assertTrue(hollow?((org.ae2ts.ae2ts.hollow.HollowBlockEntity)controller).formed():((org.ae2ts.ae2ts.factory.FactoryBlockEntity)controller).formed(),"Dedicated empty-space fixture formed before dispatch");
            var grid=port.mainNode().getGrid();var pool=port.craftingCpu();
            if(!cycle){var input=new KeyCounter();input.add(A,1);h.assertTrue(provider.getLogic().pushPattern(patterns.getFirst(),new KeyCounter[]{input}),"Unowned same-recipe work accepted independently: active="+provider.getMainNode().isActive()+" busy="+provider.getLogic().isBusy()+" formed="+(hollow?((org.ae2ts.ae2ts.hollow.HollowBlockEntity)controller).formed():((org.ae2ts.ae2ts.factory.FactoryBlockEntity)controller).formed())+" patterns="+provider.getLogic().getAvailablePatterns().contains(patterns.getFirst()));}
            if(cycle){
                var tasks=new LinkedHashMap<IPatternDetails,ExactCount>();for(var p:patterns)tasks.put(p,ExactCount.ONE);
                var steps=patterns.stream().map(p->ExactSchedule.step(p,ExactCount.ONE)).toList();
                var plan=new ExactCraftingPlan(C,ExactCount.ONE,ExactCount.of(64),Map.of(A,ExactCount.ONE),Map.of(),Map.of(),tasks,Map.of(A,ExactCount.ONE),false,Map.of(),Set.of(),steps);
                h.assertTrue(pool.submitExact(grid,plan,IActionSource.empty()).successful(),"Ordered cycle admitted");
            }else{
                var used=new KeyCounter();used.set(A,1);
                var plan=new CraftingPlan(new GenericStack(B,2),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(patterns.getFirst(),1L));
                h.assertTrue(pool.submit(grid,plan,IActionSource.empty(),null).successful(),"Native single-reactant order admitted");
            }
            var child=pool.tasks().getFirst();((ImmediateExecutionBridge)child.cluster.craftingLogic).ae2ts$requestImmediateExecution();
            h.assertTrue(((ImmediateExecutionBridge)child.cluster.craftingLogic).ae2ts$isImmediateExecutionRequested(),"Four-unit owner authorized");
        });
        h.runAtTickTime(100,()->{
            h.assertTrue(result.isEmpty()&&time.amountMilliBuckets().signum()==0,"Missing time keeps actual handed-over work pending");
            var saved=controller.saveWithoutMetadata(level.registryAccess());controller.loadWithComponents(saved,level.registryAccess());
            port.craftingCpu().tasks().getFirst().cluster.craftingLogic.setJobSuspended(true);
            time.insert(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,10000,Actionable.MODULATE,IActionSource.empty());
        });
        h.runAtTickTime(110,()->{
            h.assertTrue(result.isEmpty(),"Suspended owner retains native waiting duration");
            var saved=controller.saveWithoutMetadata(level.registryAccess());controller.loadWithComponents(saved,level.registryAccess());
            port.craftingCpu().tasks().getFirst().cluster.craftingLogic.setJobSuspended(false);
        });
        h.runAtTickTime(135,()->{
            if(result.get(cycle?C:B)!=(cycle?1:2))System.out.println("INSTANT_STRUCTURE_PENDING hollow="+hollow+" cycle="+cycle+" machine="+controller.saveWithoutMetadata(level.registryAccess())+" time="+time.amountMilliBuckets()+" cpu="+poolState(port,level)+" online="+provider.getMainNode().isActive());
            h.assertTrue(result.get(cycle?C:B)==(cycle?1:2),"Real structure returns exact product before native duration: final="+result.get(cycle?C:B)+" A="+result.get(A)+" B="+result.get(B));
            h.assertTrue(result.get(A)==(cycle?1:0)&&stock.get(A)==0,"Cycle seed and input conservation");
            h.assertTrue(time.amountMilliBuckets().longValueExact()==(cycle?7000:8000),"Actual per-operation time paid once across reload: "+time.amountMilliBuckets());
            if(!cycle)h.assertTrue(hollow?((org.ae2ts.ae2ts.hollow.HollowBlockEntity)controller).hasContents():((org.ae2ts.ae2ts.factory.FactoryBlockEntity)controller).hasContents(),"Unowned work retains native duration");
            h.assertTrue(port.craftingCpu().tasks().isEmpty(),"CPU finishes selected order");h.succeed();
        });
    }
    private static String poolState(AccessPortBlockEntity port,net.minecraft.server.level.ServerLevel level){var tag=new net.minecraft.nbt.CompoundTag();port.craftingCpu().save(tag,level.registryAccess());return tag.toString();}
}
