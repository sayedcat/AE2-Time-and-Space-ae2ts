package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.storage.MEStorage;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Direction;
import appeng.api.config.*;
import appeng.api.crafting.*;
import appeng.api.stacks.*;
import appeng.api.networking.security.IActionSource;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.machine.*;
import org.ae2ts.ae2ts.assembly.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TierFeedingGameTests {
    private static final AEKey IN=AEItemKey.of(Items.PRISMARINE_SHARD), OUT=AEItemKey.of(Items.PRISMARINE_CRYSTALS);
    private static final ResourceLocation ID=ResourceLocation.parse("feeding:ratio");
    private static IPatternDetails pattern(GameTestHelper h,long in,long out){return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IN,in)),List.of(new GenericStack(OUT,out))),h.getLevel());}
    private static KeyCounter[] input(long n){var c=new KeyCounter();c.add(IN,n);return new KeyCounter[]{c};}
    @GameTest(template="empty",batch="feeding_ratio",timeoutTicks=160)
    public static void ratiosOwnershipBlockedOutputAndReload(GameTestHelper h){
        var manager=h.getLevel().getRecipeManager();var recipes=new ArrayList<RecipeHolder<?>>(manager.getRecipes());
        recipes.removeIf(r->r.id().equals(ID));recipes.add(new RecipeHolder<>(ID,new org.ae2ts.ae2ts.factory.FactoryRecipe(List.of(new GenericStack(IN,2)),List.of(new GenericStack(OUT,3)),3,0)));manager.replaceRecipes(recipes);
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,SpacetimeAssemblyRegistration.BLOCK.get());var host=(SpacetimeAssemblyBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        h.runAtTickTime(60,()->{
            var grid=host.mainNode().getGrid();var stock=new KeyCounter();boolean[] blocked={true};
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Feeding audit");}
                public long insert(AEKey k,long n,Actionable a,IActionSource s){if(blocked[0])return 0;long got=Math.min(n,2);if(a==Actionable.MODULATE)stock.add(k,got);return got;}
                public void getAvailableStacks(KeyCounter c){c.addAll(stock);}
            }));
            for(int tier:new int[]{4,5}){
                var work=new TierNetworkWork(tier);
                for(long[] bad:new long[][]{{1,3},{4,3},{2,6},{2,4}}){
                    var handed=input(2);h.assertFalse(work.accept(host,1,pattern(h,bad[0],bad[1]),handed),"Wrong encoded ratio refused tier "+tier+" "+Arrays.toString(bad));
                    h.assertTrue(handed[0].get(IN)==2&&!work.hasContents(),"Refusal retains all caller materials and no task");
                }
                var scaled=pattern(h,6,9);var partial=input(4);
                h.assertFalse(work.accept(host,1,scaled,partial),"Partial scaled pattern refused");h.assertTrue(partial[0].get(IN)==4,"Partial refusal does not consume");
                var handed=input(12);h.assertTrue(work.accept(host,-1,scaled,handed)&&handed[0].isEmpty(),"Two full copies of 3x pattern transfer ownership tier "+tier);
                var wrong=input(2);wrong[0].add(AEItemKey.of(Items.DIRT),1);h.assertFalse(work.accept(host,1,pattern(h,2,3),wrong),"Extra material refuses entire handoff");
                var before=new CompoundTag();work.save(before,h.getLevel().registryAccess());
                for(int i=0;i<20;i++)work.tick(host,grid,IActionSource.empty());
                h.assertTrue(stock.get(OUT)==0&&work.pending().get(OUT)>0,"Blocked output remains durable without emission");
                var tag=new CompoundTag();work.save(tag,h.getLevel().registryAccess());var restored=new TierNetworkWork(tier);restored.load(tag,h.getLevel().registryAccess());
                blocked[0]=false;for(int i=0;i<40;i++)restored.tick(host,grid,IActionSource.empty());
                h.assertTrue(stock.get(OUT)==18&&!restored.hasContents(),"Throttled partial output drains exactly 18 after reload tier "+tier);
                for(int i=0;i<10;i++)restored.tick(host,grid,IActionSource.empty());h.assertTrue(stock.get(OUT)==18,"Idle never duplicates");stock.clear();blocked[0]=true;
            }
            h.succeed();
        });
    }
    @GameTest(template="empty")
    public static void boundedAvailabilityHandlesSharedAlternativesAndOverflow(GameTestHelper h){
        var a=AEItemKey.of(Items.STONE);var b=AEItemKey.of(Items.DIRT);var stock=new KeyCounter();stock.add(a,3);stock.add(b,5);
        var r=new TierRecipeCatalog.Entry(ID,4,List.of(new TierRecipeCatalog.Input(List.of(a,b),2),new TierRecipeCatalog.Input(List.of(b),1)),List.of(new GenericStack(OUT,1)),1,0,0);
        h.assertTrue(r.available(stock,Long.MAX_VALUE)==2,"Shared alternatives must reserve independently and not overpromise");
        stock.clear();stock.add(a,Long.MAX_VALUE);stock.add(b,Long.MAX_VALUE);
        h.assertTrue(r.available(stock,Long.MAX_VALUE)==Long.MAX_VALUE/2,"Upper-bound sum saturates safely and allocation multiplication stays exact");
        h.assertTrue(r.available(stock,0)==0,"Zero dispatch cap stays zero");h.succeed();
    }
    @GameTest(template="hollow_empty",batch="feeding_factory_cpu",timeoutTicks=200)
    public static void realScaledFactoryCpu(GameTestHelper h){realScaledCpu(h,false);}
    @GameTest(template="hollow_empty",batch="feeding_hollow_cpu",timeoutTicks=200)
    public static void realScaledHollowCpu(GameTestHelper h){realScaledCpu(h,true);}
    private static void realScaledCpu(GameTestHelper h,boolean large){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(56,3,56));
        if(large)for(var c:org.ae2ts.ae2ts.hollow.HollowStructure.cells())level.setBlock(c.at(pos,Direction.NORTH),c.block().defaultBlockState(),3);
        else for(var c:org.ae2ts.ae2ts.factory.FactoryStructure.cells())level.setBlock(c.at(pos,Direction.NORTH),c.block().defaultBlockState(),3);
        var machine=level.getBlockEntity(pos);
        var provider=large?((org.ae2ts.ae2ts.hollow.HollowBlockEntity)machine).provider():((org.ae2ts.ae2ts.factory.FactoryBlockEntity)machine).provider();
        level.setBlock(provider.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var cpuPos=provider.getBlockPos().north(2);level.setBlock(cpuPos,AEBlocks.CRAFTING_STORAGE_64K.block().defaultBlockState(),3);
        var iron=AEItemKey.of(Items.IRON_INGOT);var gold=AEItemKey.of(Items.GOLD_INGOT);
        var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(iron,192)),List.of(new GenericStack(gold,12)));
        provider.getLogic().getPatternInv().setItemDirect(0,encoded);provider.getLogic().updatePatterns();
        var fixture=new org.ae2ts.ae2ts.factory.FactoryRecipe(List.of(new GenericStack(iron,64)),List.of(new GenericStack(gold,4)),3,0);
        var manager=level.getRecipeManager();var originals=new ArrayList<>(manager.getRecipes());var fixtures=new ArrayList<>(originals);
        fixtures.add(new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceLocation.parse("fixture:scaled_cpu"),fixture));manager.replaceRecipes(fixtures);
        h.runAtTickTime(60,()->{
            var cpuBlock=(appeng.blockentity.crafting.CraftingBlockEntity)level.getBlockEntity(cpuPos);
            var grid=provider.getMainNode().getGrid();
            if(cpuBlock.getActionableNode().getGrid()!=grid)appeng.api.networking.GridHelper.createConnection(cpuBlock.getActionableNode(),provider.getMainNode().getNode());
            var cpu=cpuBlock.getCluster();h.assertTrue(cpu!=null,"Actual CPU formed");
            var stock=new KeyCounter();
            grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Real CPU hollow stock");}
                public long insert(AEKey k,long n,Actionable a,IActionSource source){if(a==Actionable.MODULATE)stock.add(k,n);return n;}
                public long extract(AEKey k,long n,Actionable a,IActionSource source){long got=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,got);return got;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
            }));
            provider.getLogic().updatePatterns();
            h.runAfterDelay(5,()->{
                h.assertTrue(grid.getCraftingService().isCraftable(gold),"Actual terminal crafting service exposes formed pattern");
                stock.add(iron,6400);
                var pattern=PatternDetailsHelper.decodePattern(encoded,level);var used=new KeyCounter();used.add(iron,192);
                var plan=new appeng.crafting.CraftingPlan(new GenericStack(gold,12),1024,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,1L));
                var submitted=grid.getCraftingService().submitJob(plan,null,cpu,false,IActionSource.empty());
                h.assertTrue(submitted.successful(),"Real CPU accepts formed-provider order: "+submitted.errorCode());
                h.runAfterDelay(80,()->{
                    try{h.assertTrue(!cpu.isBusy()&&stock.get(iron)==6208&&stock.get(gold)==12&&!(large?((org.ae2ts.ae2ts.hollow.HollowBlockEntity)machine).hasContents():((org.ae2ts.ae2ts.factory.FactoryBlockEntity)machine).hasContents()),"CPU orders once despite abundant stock, completes and becomes idle");h.succeed();}
                    finally{manager.replaceRecipes(originals);}
                });
            });
        });
    }
}
