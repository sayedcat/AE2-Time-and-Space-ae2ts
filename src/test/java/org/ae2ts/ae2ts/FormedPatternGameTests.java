package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.factory.*;
import org.ae2ts.ae2ts.provider.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class FormedPatternGameTests {
    @GameTest(template="empty",batch="formed_cpu",timeoutTicks=200)
    public static void realCpuOrderCompletesThroughFormedProvider(GameTestHelper h){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(7,3,7));
        for(var c:FactoryStructure.cells())level.setBlock(c.at(pos,Direction.NORTH),c.block().defaultBlockState(),3);
        var factory=(FactoryBlockEntity)level.getBlockEntity(pos);var provider=factory.provider();
        level.setBlock(provider.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var cpuPos=provider.getBlockPos().north(2);level.setBlock(cpuPos,AEBlocks.CRAFTING_STORAGE_64K.block().defaultBlockState(),3);
        var iron=AEItemKey.of(Items.IRON_INGOT);var gold=AEItemKey.of(Items.GOLD_INGOT);
        var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(iron,64)),List.of(new GenericStack(gold,4)));
        provider.getLogic().getPatternInv().setItemDirect(0,encoded);provider.getLogic().updatePatterns();
        var fixture=new FactoryRecipe(List.of(new GenericStack(iron,64)),List.of(new GenericStack(gold,4)),3,0);
        var manager=level.getRecipeManager();var originals=new ArrayList<>(manager.getRecipes());var fixtures=new ArrayList<>(originals);
        fixtures.add(new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceLocation.parse("fixture:formed_cpu"),fixture));manager.replaceRecipes(fixtures);
        h.runAtTickTime(60,()->{
            var cpuBlock=(appeng.blockentity.crafting.CraftingBlockEntity)level.getBlockEntity(cpuPos);
            var grid=provider.getMainNode().getGrid();
            if(cpuBlock.getActionableNode().getGrid()!=grid)appeng.api.networking.GridHelper.createConnection(cpuBlock.getActionableNode(),provider.getMainNode().getNode());
            var cpu=cpuBlock.getCluster();h.assertTrue(cpu!=null,"Actual CPU formed");
            var stock=new KeyCounter();
            grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Real CPU factory stock");}
                public long insert(AEKey k,long n,Actionable a,IActionSource source){if(a==Actionable.MODULATE)stock.add(k,n);return n;}
                public long extract(AEKey k,long n,Actionable a,IActionSource source){long got=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,got);return got;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
            }));
            provider.getLogic().updatePatterns();
            h.runAfterDelay(5,()->{
                h.assertTrue(grid.getCraftingService().isCraftable(gold),"Actual terminal crafting service exposes formed pattern");
                stock.add(iron,6400);
                var pattern=PatternDetailsHelper.decodePattern(encoded,level);var used=new KeyCounter();used.add(iron,64);
                var plan=new appeng.crafting.CraftingPlan(new GenericStack(gold,4),1024,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,1L));
                var submitted=grid.getCraftingService().submitJob(plan,null,cpu,false,IActionSource.empty());
                h.assertTrue(submitted.successful(),"Real CPU accepts formed-provider order: "+submitted.errorCode());
                h.runAfterDelay(80,()->{
                    try{h.assertTrue(!cpu.isBusy()&&stock.get(iron)==6336&&stock.get(gold)==4&&!factory.hasContents(),"CPU orders once despite abundant stock, completes and becomes idle");h.succeed();}
                    finally{manager.replaceRecipes(originals);}
                });
            });
        });
    }
}
