package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.*;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.crafting.CraftingPlan;
import com.sorrowmist.useless.content.blockentities.AdvancedAlloyFurnaceBlockEntity;
import com.sorrowmist.useless.content.blockentities.multiblock.*;
import com.sorrowmist.useless.content.blocks.multiblock.OmniversalAlloyFurnaceStructure;
import com.sorrowmist.useless.content.machines.advanced_alloy_furnace.ae.*;
import com.sorrowmist.useless.content.recipe.*;
import com.sorrowmist.useless.core.component.*;
import com.sorrowmist.useless.init.ModBlocks;
import com.sorrowmist.useless.api.enums.AlloyFurnaceMode;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class UselessFurnaceGameTests {
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT),PAPER=AEItemKey.of(Items.PAPER);
    private record Fixture(AccessPortBlockEntity port,ICraftingProvider provider,Object furnace,IPatternDetails pattern,KeyCounter stock,AEItemKey actual,List<RecipeHolder<?>> originals){}
    private static ItemStack actualOutput(){var s=new ItemStack(Items.PAPER);s.set(DataComponents.CUSTOM_NAME,Component.literal("actual furnace component"));return s;}
    private static void ready(GameTestHelper h,boolean multi,boolean dynamic,java.util.function.Consumer<Fixture> action){
        ready(h,multi,dynamic,8,action);
    }
    private static void ready(GameTestHelper h,boolean multi,boolean dynamic,int duration,java.util.function.Consumer<Fixture> action){
        var port=EulerTimeArrayGameTests.build(h);var level=h.getLevel();var pos=port.getBlockPos().east(48);
        for(int x=(pos.getX()-16)>>4;x<=(pos.getX()+16)>>4;x++)for(int z=(pos.getZ()-16)>>4;z<=(pos.getZ()+16)>>4;z++)level.getChunkSource().updateChunkForced(new net.minecraft.world.level.ChunkPos(x,z),true);
        Object furnace;ICraftingProvider provider;IManagedGridNode node;
        if(multi){
            for(var cell:OmniversalAlloyFurnaceStructure.entries()){
                var b=switch(cell.part()){
                    case CORE->ModBlocks.MULTIBLOCK_ALLOY_FURNACE_CORE.get();case CASING->ModBlocks.OMNIVERSAL_FURNACE_CASING.get();
                    case COIL->ModBlocks.USELESS_COILS.get(1).get();case AIR->Blocks.AIR;
                };
                level.setBlock(cell.worldPos(pos,Direction.NORTH),b.defaultBlockState(),3);
            }
            var ap=OmniversalAlloyFurnaceStructure.toWorld(pos,Direction.NORTH,OmniversalAlloyFurnaceStructure.PREFERRED_PATTERN_ASSEMBLY_POS);
            var mp=OmniversalAlloyFurnaceStructure.toWorld(pos,Direction.NORTH,OmniversalAlloyFurnaceStructure.PREFERRED_MOLD_HUB_POS);
            level.setBlock(ap,ModBlocks.ME_PATTERN_ASSEMBLY.get().defaultBlockState(),3);level.setBlock(mp,ModBlocks.OMNIVERSAL_MOLD_HUB.get().defaultBlockState(),3);
            var core=(MultiblockAlloyFurnaceCoreBlockEntity)level.getBlockEntity(pos);core.validateStructure();
            h.assertTrue(core.isFormed(),"Actual useless multiblock formed");
            core.getEnergyManager().setEnergyStored(core.getEnergyManager().getMaxEnergyStoredLong());
            var assembly=(MePatternAssemblyBlockEntity)level.getBlockEntity(ap);furnace=core;provider=assembly;node=assembly.getMainNode();
        }else{
            level.setBlock(pos,ModBlocks.ADVANCED_ALLOY_FURNACE_BLOCK.get().defaultBlockState(),3);
            var single=(AdvancedAlloyFurnaceBlockEntity)level.getBlockEntity(pos);single.tryUpgrade(1);single.setEnergy(single.getMaxEnergy());single.setReturnOutputToAe(true);furnace=single;provider=single;node=single.getMainNode();
        }
        h.runAtTickTime(20,()->{h.assertTrue(node.getNode()!=null,"Furnace live node initialized at "+pos);GridHelper.createConnection(port.mainNode().getNode(),node.getNode());});
        h.runAtTickTime(90,()->{
            var originals=new ArrayList<RecipeHolder<?>>(level.getRecipeManager().getRecipes());
            var output=dynamic?actualOutput():new ItemStack(Items.PAPER);
            var recipe=new AdvancedAlloyFurnaceRecipe(ResourceLocation.parse("ae2ts_test:useless_alloy_"+pos.asLong()),List.of(new CountedIngredient(Ingredient.of(Items.IRON_INGOT),2)),List.of(),List.of(),List.of(output),List.of(),List.of(),100L,duration,Ingredient.EMPTY,0,List.of(),AlloyFurnaceMode.values()[0],1);
            var recipes=new ArrayList<>(originals);recipes.add(new RecipeHolder<>(recipe.id(),recipe));level.getRecipeManager().replaceRecipes(recipes);AlloyFurnaceRecipeCatalog.invalidate(level);AlloyFurnaceRecipeCatalog.prewarm(level);
            var entry=AlloyFurnaceRecipeCatalog.entries(level).stream().filter(e->e.recipe().id().equals(recipe.id())).findFirst().orElseThrow();
            var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,2)),List.of(new GenericStack(AEItemKey.of(output),1)));
            var bound=OmniversalPatternEncoding.encode(encoded,entry,level);h.assertTrue(!bound.isEmpty(),"Real omniversal pattern encoded");
            if(dynamic){
                var data=bound.get(UComponents.OMNIVERSAL_PATTERN_DATA.get());
                bound.set(UComponents.OMNIVERSAL_PATTERN_DATA.get(),new OmniversalPatternData(data.version(),data.recipeId(),data.recipeFingerprint(),data.sourceId(),data.requiresMold(),data.displayMold(),data.displayMolds(),data.tagInputSlots(),data.fluidTagInputSlots(),data.moldTagInputSlots(),data.itemIdInputSlots(),List.of(0)));
                // The ordinary template intentionally has no name; the recipe produces a named item of the same ID.
                var template=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,2)),List.of(new GenericStack(PAPER,1)));
                bound.set(appeng.api.ids.AEComponents.ENCODED_PROCESSING_PATTERN,template.get(appeng.api.ids.AEComponents.ENCODED_PROCESSING_PATTERN));
            }
            if(furnace instanceof AdvancedAlloyFurnaceBlockEntity single)single.setItemInSlot(20,bound);
            else ((MePatternAssemblyBlockEntity)provider).getPatterns().setStackInSlot(0,bound);
            var stock=new KeyCounter();stock.add(IRON,200);
            port.mainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Finite furnace test source");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
                public long extract(AEKey k,long n,Actionable mode,IActionSource s){long got=Math.min(n,stock.get(k));if(mode==Actionable.MODULATE)stock.remove(k,got);return got;}
                public long insert(AEKey k,long n,Actionable mode,IActionSource s){if(mode==Actionable.MODULATE)stock.add(k,n);return n;}
            }));
            h.runAfterDelay(20,()->{
                var patterns=provider.getAvailablePatterns();h.assertTrue(patterns.size()==1,"One real published furnace pattern: "+patterns);
                action.accept(new Fixture(port,provider,furnace,patterns.getFirst(),stock,AEItemKey.of(output),originals));
            });
        });
    }
    private static void order(GameTestHelper h,boolean multi,boolean exact,boolean dynamic){order(h,multi,exact,dynamic,false,false);}
    private static void order(GameTestHelper h,boolean multi,boolean exact,boolean dynamic,boolean scaled,boolean reload){ready(h,multi,dynamic,f->{
        var grid=f.port.mainNode().getGrid();var pool=f.port.craftingCpu();
        var pattern=scaled?SmartDoublingPatterns.scale(f.pattern,4,h.getLevel()):f.pattern;
        long copies=scaled?5:20;
        if(exact){
            var plan=new ExactCraftingPlan(PAPER,ExactCount.of(20),ExactCount.of(64),Map.of(IRON,ExactCount.of(40)),Map.of(),Map.of(),Map.of(pattern,ExactCount.of(copies)),Map.of(),false);
            var result=pool.submitExact(grid,plan,IActionSource.empty());h.assertTrue(result.successful(),"Exact real furnace order admitted: "+result.errorCode()+" active="+pool.active()+" capacity="+f.port.cubeCapacity());
        }else{
            var used=new KeyCounter();used.add(IRON,40);
            h.assertTrue(pool.submit(grid,new CraftingPlan(new GenericStack(PAPER,20),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,copies)),IActionSource.empty(),null).successful(),"Native real furnace order admitted");
        }
        if(reload){
            var child=pool.tasks().getFirst();var job=ExactCpuJob.get(child.cluster);
            job.dispatch(child.cluster.craftingLogic,1);child.cluster.craftingLogic.setJobSuspended(true);
            var saved=new net.minecraft.nbt.CompoundTag();child.cluster.writeToNBT(saved,h.getLevel().registryAccess());child.cluster.readFromNBT(saved,h.getLevel().registryAccess());
            var restored=ExactCpuJob.get(child.cluster);
            h.assertTrue(restored!=null&&!restored.waiting.isEmpty()&&restored.save(h.getLevel().registryAccess()).getList("UselessDynamicOutputs",10).size()==1,"In-flight dynamic output ownership survives actual CPU NBT");
            child.cluster.craftingLogic.setJobSuspended(false);
        }
        h.runAfterDelay(250,()->{
            try{h.assertTrue(pool.tasks().isEmpty()&&f.stock.get(IRON)==160&&f.stock.get(f.actual)==20,"Actual furnace consumes 40 iron and returns 20 exact actual products; multi="+multi+" exact="+exact+" dynamic="+dynamic+" tasks="+pool.tasks().size()+" iron="+f.stock.get(IRON)+" out="+f.stock.get(f.actual)+" progress="+status(f));h.succeed();}
            finally{levelRestore(h,f);}
        });
    });}
    private static void levelRestore(GameTestHelper h,Fixture f){h.getLevel().getRecipeManager().replaceRecipes(f.originals);AlloyFurnaceRecipeCatalog.invalidate(h.getLevel());}
    private static String status(Fixture f){
        var rows=(java.util.Collection<?>)org.ae2ts.ae2ts.crafting.MachineReflection.call(f.furnace,"getAETaskProgressList");
        return rows.stream().map(row->org.ae2ts.ae2ts.crafting.MachineReflection.call(row,"getStatusKey")+"/"+org.ae2ts.ae2ts.crafting.MachineReflection.call(row,"getStatusDetail")+"/"+org.ae2ts.ae2ts.crafting.MachineReflection.call(row,"getProgress")+"/"+org.ae2ts.ae2ts.crafting.MachineReflection.call(row,"getMaxProgress")).toList().toString();
    }
    @GameTest(template="empty",batch="useless_single_native",timeoutTicks=430) public static void singleNative(GameTestHelper h){order(h,false,false,false);}
    @GameTest(template="empty",batch="useless_single_paid_instant",timeoutTicks=500) public static void singlePaidInstant(GameTestHelper h){paid(h,false);}
    @GameTest(template="empty",batch="useless_multi_paid_instant",timeoutTicks=500) public static void multiPaidInstant(GameTestHelper h){paid(h,true);}
    private static void paid(GameTestHelper h,boolean multi){ready(h,multi,true,400,f->{
        var units=TimeCubeUnitControl.cells(f.port.getBlockPos());for(int i=0;i<4;i++)h.getLevel().setBlock(units.get(i),AeUnitRegistration.INSTANT_EXECUTION.block().get().defaultBlockState(),2);
        f.port.refreshCubeAnimation();f.port.craftingCpu().refresh();var grid=f.port.mainNode().getGrid();var pool=f.port.craftingCpu();
        h.assertTrue(pool.submitExact(grid,new ExactCraftingPlan(PAPER,ExactCount.of(1),ExactCount.of(64),Map.of(IRON,ExactCount.of(2)),Map.of(),Map.of(),Map.of(f.pattern,ExactCount.of(1)),Map.of(),false),IActionSource.empty()).successful(),"Paid furnace order admitted");
        var child=pool.tasks().getLast();var job=ExactCpuJob.get(child.cluster);job.dispatch(child.cluster.craftingLogic,1);
        var id=child.cluster.craftingLogic.getLastLink().getCraftingID();
        h.assertTrue(org.ae2ts.ae2ts.crafting.PaidImmediateWork.owns((net.minecraft.world.level.block.entity.BlockEntity)f.furnace,id),"Real furnace handoff witnessed; multi="+multi);
        ((org.ae2ts.ae2ts.crafting.ImmediateExecutionBridge)child.cluster.craftingLogic).ae2ts$requestImmediateExecution();
        h.runAfterDelay(70,()->{try{
            h.assertTrue(f.stock.get(IRON)==198&&f.stock.get(f.actual)==1&&pool.tasks().isEmpty(),"400 native furnace steps, real components returned once: multi="+multi+" owns="+org.ae2ts.ae2ts.crafting.PaidImmediateWork.owns((net.minecraft.world.level.block.entity.BlockEntity)f.furnace,id)+" tag="+((net.minecraft.world.level.block.entity.BlockEntity)f.furnace).saveWithoutMetadata(h.getLevel().registryAccess())+" state="+status(f));h.succeed();
        }finally{levelRestore(h,f);}});
    });}
    @GameTest(template="empty",batch="useless_multi_native",timeoutTicks=430) public static void multiNative(GameTestHelper h){order(h,true,false,false);}
    @GameTest(template="empty",batch="useless_single_exact",timeoutTicks=430) public static void singleExact(GameTestHelper h){order(h,false,true,false);}
    @GameTest(template="empty",batch="useless_multi_exact",timeoutTicks=430) public static void multiExact(GameTestHelper h){order(h,true,true,false);}
    @GameTest(template="empty",batch="useless_single_dynamic",timeoutTicks=430) public static void singleExactDynamic(GameTestHelper h){order(h,false,true,true);}
    @GameTest(template="empty",batch="useless_multi_dynamic",timeoutTicks=430) public static void multiExactDynamic(GameTestHelper h){order(h,true,true,true);}
    @GameTest(template="empty",batch="useless_single_scaled",timeoutTicks=430) public static void singleScaledDynamicReload(GameTestHelper h){order(h,false,true,true,true,true);}
    @GameTest(template="empty",batch="useless_multi_scaled",timeoutTicks=430) public static void multiScaledDynamicReload(GameTestHelper h){order(h,true,true,true,true,true);}
    @GameTest(template="empty",batch="useless_single_blocked",timeoutTicks=440) public static void singleBlockedReloadResumes(GameTestHelper h){blocked(h,false);}
    @GameTest(template="empty",batch="useless_multi_blocked",timeoutTicks=440) public static void multiBlockedReloadResumes(GameTestHelper h){blocked(h,true);}
    private static void blocked(GameTestHelper h,boolean multi){ready(h,multi,true,f->{
        var pool=f.port.craftingCpu();var grid=f.port.mainNode().getGrid();
        var plan=new ExactCraftingPlan(PAPER,ExactCount.of(8),ExactCount.of(64),Map.of(IRON,ExactCount.of(16)),Map.of(),Map.of(),Map.of(f.pattern,ExactCount.of(8)),Map.of(),false);
        h.assertTrue(pool.submitExact(grid,plan,IActionSource.empty()).successful(),"Blocked-output order admitted");
        var child=pool.tasks().getFirst();var job=ExactCpuJob.get(child.cluster);job.dispatch(child.cluster.craftingLogic,8);child.cluster.craftingLogic.setJobSuspended(true);
        h.assertTrue(job.tasks.isEmpty()&&job.waiting.get(PAPER).compareTo(ExactCount.of(8))==0,"Eight real inputs accepted before testing output disconnection");
        // Restrict the public output route only; the real furnace still processes the accepted materials.
        var node=f.furnace instanceof AdvancedAlloyFurnaceBlockEntity single?single.getMainNode():((MePatternAssemblyBlockEntity)f.provider).getMainNode();
        for(var link:new ArrayList<>(node.getNode().getConnections()))link.destroy();
        h.runAfterDelay(40,()->{
            var tag=((net.minecraft.world.level.block.entity.BlockEntity)f.furnace).saveWithoutMetadata(h.getLevel().registryAccess());
            ((net.minecraft.world.level.block.entity.BlockEntity)f.furnace).loadWithComponents(tag,h.getLevel().registryAccess());
            h.assertTrue(f.stock.get(f.actual)==0,"Disconnected furnace does not fabricate returned products");
            GridHelper.createConnection(f.port.mainNode().getNode(),node.getNode());
            child.cluster.craftingLogic.setJobSuspended(false);
            // Global fixture mounts belong to the old grid and are not migrated by AE splits.
            h.runAfterDelay(10,()->f.port.mainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Reconnected finite furnace source");}
                public void getAvailableStacks(KeyCounter out){out.addAll(f.stock);}
                public long extract(AEKey k,long n,Actionable mode,IActionSource s){long got=Math.min(n,f.stock.get(k));if(mode==Actionable.MODULATE)f.stock.remove(k,got);return got;}
                public long insert(AEKey k,long n,Actionable mode,IActionSource s){if(mode==Actionable.MODULATE)f.stock.add(k,n);return n;}
            })));
            h.runAfterDelay(200,()->{
                try{h.assertTrue(pool.tasks().isEmpty()&&f.stock.get(IRON)==184&&f.stock.get(f.actual)==8,"Disconnect/NBT/reconnect returns eight actual products once: tasks="+pool.tasks().size()+" iron="+f.stock.get(IRON)+" out="+f.stock.get(f.actual)+" status="+status(f));h.succeed();}
                finally{levelRestore(h,f);}
            });
        });
    });}
    @GameTest(template="empty",batch="useless_dynamic_permissions",timeoutTicks=35)
    public static void dynamicPermissionsAreWitnessedBoundedAndAmbiguitiesRejected(GameTestHelper h){
        var base=(appeng.crafting.pattern.AEProcessingPattern)PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,2)),List.of(new GenericStack(PAPER,1))),h.getLevel());
        var dynamic=new DynamicComponentPatternDetails(base,List.of(),List.of(0),h.getLevel().registryAccess());
        var plan=new ExactCraftingPlan(PAPER,ExactCount.of(8),ExactCount.of(64),Map.of(),Map.of(),Map.of(),Map.of(),Map.of(),false);
        var ledger=new org.ae2ts.ae2ts.compat.UselessDynamicOutputs();var actual=AEItemKey.of(actualOutput());
        h.assertTrue(ledger.expected(actual).equals(actual),"Unwitnessed same-ID components grant no permission");
        var rows=org.ae2ts.ae2ts.compat.UselessDynamicOutputs.describe(SmartDoublingPatterns.scale(dynamic,4,h.getLevel()));
        h.assertTrue(rows.size()==1&&rows.getFirst().amount().compareTo(ExactCount.of(4))==0&&ledger.canRegister(rows),"Scaled dynamic permissions use original multiplier exactly");ledger.register(rows);
        h.assertTrue(ledger.expected(actual).equals(PAPER)&&ledger.allowance(PAPER,100)==4,"Only four witnessed expected products may vary components");
        var other=new org.ae2ts.ae2ts.compat.UselessDynamicOutputs.Output(PAPER,"other pattern",ExactCount.of(1));
        h.assertTrue(!ledger.canRegister(List.of(other)),"Ambiguous same-item output identity waits");
        ledger.consume(PAPER,2);var loaded=new org.ae2ts.ae2ts.compat.UselessDynamicOutputs();loaded.load(ledger.save(h.getLevel().registryAccess()),h.getLevel().registryAccess());
        h.assertTrue(loaded.allowance(PAPER,100)==2,"Persisted remainder accurate");loaded.consume(PAPER,2);
        h.assertTrue(loaded.expected(actual).equals(actual)&&loaded.canRegister(List.of(other)),"Consumed permission disappears and unblocks next recipe");h.succeed();
    }
}


