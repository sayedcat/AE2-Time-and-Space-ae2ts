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
public final class UselessEulerBatchGameTests {
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT),PAPER=AEItemKey.of(Items.PAPER);
    private record Fixture(AccessPortBlockEntity port,ICraftingProvider provider,Object furnace,IPatternDetails pattern,KeyCounter stock,AEItemKey actual,List<RecipeHolder<?>> originals){}
    private static ItemStack actualOutput(){var s=new ItemStack(Items.PAPER);s.set(DataComponents.CUSTOM_NAME,Component.literal("actual furnace component"));return s;}
    private static void ready(GameTestHelper h,boolean multi,boolean dynamic,java.util.function.Consumer<Fixture> action){
        ready(h,multi,dynamic,8,action);
    }
    private static void ready(GameTestHelper h,boolean multi,boolean dynamic,int duration,java.util.function.Consumer<Fixture> action){
        var port=UselessEulerFixture.build(h);var level=h.getLevel();var pos=port.getBlockPos().east(48);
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
    private static void bulk(GameTestHelper h,boolean multi,boolean exact){ready(h,multi,false,400,f->{
        try{
            long copies=1_000_000L;f.stock.set(IRON,copies*2);
            var grid=f.port.mainNode().getGrid();var pool=f.port.craftingCpu();
            var pattern=exact?SmartDoublingPatterns.scale(f.pattern,4,h.getLevel()):f.pattern;
            long patternCopies=exact?copies/4:copies;
            h.assertTrue(org.ae2ts.ae2ts.compat.UselessEulerBatch.capacity(pattern)<=Long.MAX_VALUE/2/(exact?4:1),"Batch multiplier respects existing scale and long input bound");
            h.assertTrue(org.ae2ts.ae2ts.compat.UselessEulerBatch.supports(f.provider),"Actual furnace implements native smart-doubling contract");
            if(exact){
                var plan=new ExactCraftingPlan(PAPER,ExactCount.of(copies),ExactCount.of(64),Map.of(IRON,ExactCount.of(copies*2)),Map.of(),Map.of(),Map.of(pattern,ExactCount.of(patternCopies)),Map.of(),false);
                h.assertTrue(pool.submitExact(grid,plan,IActionSource.empty()).successful(),"Exact million order accepted");
            }else{
                var used=new KeyCounter();used.add(IRON,copies*2);
                h.assertTrue(pool.submit(grid,new CraftingPlan(new GenericStack(PAPER,copies),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,copies)),IActionSource.empty(),null).successful(),"Native million order accepted");
            }
            var child=pool.tasks().getFirst();long started=System.nanoTime();
            if(exact){var job=ExactCpuJob.get(child.cluster);job.dispatch(child.cluster.craftingLogic,1);
                h.assertTrue(job.waiting.getOrDefault(PAPER,ExactCount.ZERO).compareTo(ExactCount.of(copies))==0&&job.tasks.getOrDefault(pattern,ExactCount.ZERO).isZero(),"Single exact dispatch transfers one million recipe copies: waiting="+job.waiting+" tasks="+job.tasks+" budget="+child.operationBudget()+" active="+child.active()+" pattern="+pattern.getClass());
            }else{
                int calls=org.ae2ts.ae2ts.crafting.EulerBatchDispatch.nativeDispatch(child.cluster.craftingLogic,(appeng.me.service.CraftingService)grid.getCraftingService(),1);
                var data=(org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)child.cluster.craftingLogic).ae2ts$getJob();
                h.assertTrue(calls==1&&data.ae2ts$getWaitingFor().list.get(PAPER)==copies,"Single native dispatch transfers one million recipe copies");
            }
            long elapsed=System.nanoTime()-started;
            var furnace=(net.minecraft.world.level.block.entity.BlockEntity)f.furnace;
            var saved=furnace.saveWithoutMetadata(h.getLevel().registryAccess());
            h.assertTrue(f.stock.get(IRON)==0,"Real CPU source reserves exactly two million iron");
            h.assertTrue(saved.toString().contains("1000000"),"Real furnace NBT owns full million batch: "+saved);
            System.out.println("USELESS_EULER_BATCH multi="+multi+" exact="+exact+" copies="+copies+" micros="+elapsed/1000+" NBT="+saved);
            var manager=(AdvancedAlloyFurnaceAeManager)org.ae2ts.ae2ts.crafting.MachineReflection.get(f.furnace,"aeManager");
            manager.cancelAllTasks();
            h.assertTrue(f.stock.get(IRON)==copies*2,"Native cancellation returns every batch material exactly once");
            f.stock.set(IRON,0);
            manager.readTasksTag(saved);h.assertTrue(manager.loadDeferredTasks(),"Real furnace pending batch reloads from NBT");
            manager.cancelAllTasks();
            h.assertTrue(f.stock.get(IRON)==copies*2,"Reloaded batch cancellation returns exact materials");
            manager.cancelAllTasks();h.assertTrue(f.stock.get(IRON)==copies*2,"Repeated cancellation never duplicates returned materials");
            var one=new KeyCounter();one.add(IRON,2);
            var template=new KeyCounter[]{one};
            h.assertTrue(org.ae2ts.ae2ts.compat.UselessEulerBatch.push(f.provider,f.pattern,template,0)==0&&one.get(IRON)==2,"Zero-size batch leaves caller template untouched");
            if(f.furnace instanceof AdvancedAlloyFurnaceBlockEntity single)single.setItemInSlot(20,ItemStack.EMPTY);
            else ((MePatternAssemblyBlockEntity)f.provider).getPatterns().setStackInSlot(0,ItemStack.EMPTY);
            org.ae2ts.ae2ts.crafting.MachineReflection.call(org.ae2ts.ae2ts.crafting.MachineReflection.get(f.furnace,"aeManager"),"rebuildPatterns");
            h.assertTrue(org.ae2ts.ae2ts.compat.UselessEulerBatch.push(f.provider,f.pattern,template,8)==8&&one.get(IRON)==2,"Removed published pattern rejects whole batch and preserves caller input");
            h.succeed();
        }finally{h.getLevel().getRecipeManager().replaceRecipes(f.originals);AlloyFurnaceRecipeCatalog.invalidate(h.getLevel());}
    });}
    @GameTest(template="empty",batch="ue_contract",timeoutTicks=40)
    public static void dynamicOutputAndReusableSafety(GameTestHelper h){
        var base=(appeng.crafting.pattern.AEProcessingPattern)PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,2)),List.of(new GenericStack(PAPER,1))),h.getLevel());
        var dynamic=new DynamicComponentPatternDetails(base,List.of(),List.of(0),h.getLevel().registryAccess());
        h.assertTrue(!org.ae2ts.ae2ts.compat.UselessEulerBatch.eligible(dynamic),"Dynamic item-ID outputs keep existing permission-tracked path");
        var scaled=SmartDoublingPatterns.scale(base,4,h.getLevel());
        h.assertTrue(org.ae2ts.ae2ts.compat.UselessEulerBatch.capacity(scaled)<=Long.MAX_VALUE/8,"Already-scaled multiplier never exceeds long aggregate input");
        h.succeed();
    }
    private static void complete(GameTestHelper h,boolean multi){ready(h,multi,false,8,f->{
        long copies=8;f.stock.set(IRON,copies*2);var grid=f.port.mainNode().getGrid();var pool=f.port.craftingCpu();
        h.assertTrue(pool.submitExact(grid,new ExactCraftingPlan(PAPER,ExactCount.of(copies),ExactCount.of(64),Map.of(IRON,ExactCount.of(copies*2)),Map.of(),Map.of(),Map.of(f.pattern,ExactCount.of(copies)),Map.of(),false),IActionSource.empty()).successful(),"Complete recipe order submitted");
        h.runAfterDelay(180,()->{try{
            h.assertTrue(pool.tasks().isEmpty()&&f.stock.get(IRON)==0&&f.stock.get(PAPER)==copies,"Real native recipe outputs all8 once and consumes16 iron: multi="+multi+" iron="+f.stock.get(IRON)+" paper="+f.stock.get(PAPER)+" tasks="+pool.tasks().size()+" NBT="+((net.minecraft.world.level.block.entity.BlockEntity)f.furnace).saveWithoutMetadata(h.getLevel().registryAccess()));h.succeed();
        }finally{h.getLevel().getRecipeManager().replaceRecipes(f.originals);AlloyFurnaceRecipeCatalog.invalidate(h.getLevel());}});
    });}
    @GameTest(template="empty",batch="ue_complete_single",timeoutTicks=400) public static void completeSingle(GameTestHelper h){complete(h,false);}
    @GameTest(template="empty",batch="ue_complete_multi",timeoutTicks=400) public static void completeMulti(GameTestHelper h){complete(h,true);}
    @GameTest(template="empty",batch="ue_single_exact",timeoutTicks=220) public static void singleExact(GameTestHelper h){bulk(h,false,true);}
    @GameTest(template="empty",batch="ue_multi_exact",timeoutTicks=220) public static void multiExact(GameTestHelper h){bulk(h,true,true);}
    @GameTest(template="empty",batch="ue_single_native",timeoutTicks=220) public static void singleNative(GameTestHelper h){bulk(h,false,false);}
    @GameTest(template="empty",batch="ue_multi_native",timeoutTicks=220) public static void multiNative(GameTestHelper h){bulk(h,true,false);}
}



