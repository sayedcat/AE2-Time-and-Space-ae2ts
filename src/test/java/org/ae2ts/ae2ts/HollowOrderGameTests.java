package org.ae2ts.ae2ts;

import java.util.*;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.hollow.*;
import org.ae2ts.ae2ts.provider.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class HollowOrderGameTests {
    public static boolean submit(HollowBlockEntity f,HollowRecipe recipe,int count){
        var materials=recipe.inputs().stream().filter(s->s.what()!=org.ae2ts.ae2ts.substance.TimeKey.INSTANCE).toList();
        var encoded=PatternDetailsHelper.encodeProcessingPattern(materials,recipe.outputs());
        var pattern=PatternDetailsHelper.decodePattern(encoded,f.getLevel());
        var counters=new KeyCounter[materials.size()];for(int i=0;i<counters.length;i++){counters[i]=new KeyCounter();counters[i].add(materials.get(i).what(),materials.get(i).amount()*count);}
        return f.acceptOrder(f.provider(),pattern,counters);
    }
    @GameTest(template="hollow_empty",batch="hollow_order_limit",timeoutTicks=180)
    public static void oneDimensionOrderDoesNotRepeatAndRemovalDestroysContents(GameTestHelper h){
        verifyOrder(h,false);
    }
    @GameTest(template="hollow_empty",batch="hollow_order_legacy",timeoutTicks=200)
    public static void legacyDimensionOrderSurvivesAnUntaggedReload(GameTestHelper h){
        verifyOrder(h,true);
    }
    private static void verifyOrder(GameTestHelper h, boolean legacy){
        var l=h.getLevel();var pos=h.absolutePos(new BlockPos(56,3,legacy?56:29));
        var plan=legacy?HollowBlueprint.legacy():HollowBlueprint.open();
        for(var c:plan.cells())l.setBlock(c.at(pos,Direction.NORTH),c.block().defaultBlockState(),3);
        var f=(HollowBlockEntity)l.getBlockEntity(pos);var inlet=f.provider();
        l.setBlock(inlet.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        h.runAtTickTime(60,()->{
            var r=(HollowRecipe)l.getRecipeManager().byKey(ResourceLocation.parse("ae2ts:progression/d01")).orElseThrow().value();
            var result=r.outputs().getFirst();var stock=new KeyCounter();
            for(var in:r.inputs())if(in.what()!=org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)stock.add(in.what(),in.amount()*1000);
            var time=new org.ae2ts.ae2ts.storage.TimeStorageCellInventory(ModItem.CREATIVE_TIME_CELL.toStack(),null);
            var grid=inlet.getMainNode().getGrid();grid.getStorageService().addGlobalStorageProvider(m->m.mount(time));
            boolean[] reject={false};
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Abundant order stock");}
                public long extract(AEKey k,long n,Actionable a,IActionSource s){long got=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,got);return got;}
                public long insert(AEKey k,long n,Actionable a,IActionSource s){if(reject[0]&&k.equals(result.what()))return 0;if(a==Actionable.MODULATE)stock.add(k,n);return n;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
            }));
            for(int i=0;i<100;i++)f.tick();h.assertFalse(f.hasContents(),"Abundant network materials cannot start unordered work");
            h.assertTrue(submit(f,r,1),"One exact stellar order accepted");f.tick();
            var saved=f.saveWithoutMetadata(l.registryAccess());
            if(legacy)saved.remove("LegacyCube");
            f.loadWithComponents(saved,l.registryAccess());
            h.assertTrue(f.formed()&&f.legacy()==legacy,"Preserve layout and inlet after reload");
            for(int i=0;i<r.ticks()*4;i++)f.tick();
            h.assertTrue(stock.get(result.what())==1&&!f.hasContents(),"Exactly one stellar output then idle despite abundant stock");
            for(var in:r.inputs())if(in.what()!=org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)h.assertTrue(stock.get(in.what())==in.amount()*1000,"Only handed-over order materials are used, never network stock");
            reject[0]=true;h.assertTrue(submit(f,r,2),"Two operations accepted as bounded order");
            for(int i=0;i<r.ticks()*2;i++)f.tick();
            // Tier 5 accepts both copies in one batch. A full network must retain both, with no early delivery.
            h.assertTrue(f.pendingReturns().get(result.what())==2&&stock.get(result.what())==1,
                    "Both outputs stay in the machine while storage rejects them");
            var blocked=f.saveWithoutMetadata(l.registryAccess());
            if(legacy)blocked.remove("LegacyCube");
            f.loadWithComponents(blocked,l.registryAccess());
            h.assertTrue(f.pendingReturns().get(result.what())==2,"Reload preserves blocked products");
            reject[0]=false;
            for(int i=0;i<r.ticks()*4;i++)f.tick();
            h.assertTrue(stock.get(result.what())==3&&!f.hasContents(),"Restored blocked two-operation order returns exactly twice");
            h.assertTrue(submit(f,r,1),"Dismantle during a paid task");f.tick();f.tick();
            var loot=net.minecraft.world.level.block.Block.getDrops(f.getBlockState(),l,pos,f);
            h.assertTrue(loot.size()==1&&!loot.getFirst().has(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA),"Core loot has no task NBT");
            long before=stock.get(result.what());l.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
            h.assertFalse(f.hasContents(),"Removal clears paid work and all buffers without refund");
            var entities=l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(2));
            h.assertTrue(entities.isEmpty(),"Removal emits no packed core, ingredients or pending products");
            l.setBlock(pos,org.ae2ts.ae2ts.block.GeometricDeconstructionCubeRegistration.BLOCK.get().defaultBlockState(),3);
            var fresh=(HollowBlockEntity)l.getBlockEntity(pos);for(int i=0;i<r.ticks()*2;i++)fresh.tick();
            h.assertTrue(!fresh.hasContents()&&stock.get(result.what())==before,"Fresh core never resumes destroyed task");
            var uncontrolled=saved.copy();uncontrolled.remove("TierNetworkWork");uncontrolled.remove("HollowOrderVersion");fresh.loadWithComponents(uncontrolled,l.registryAccess());
            h.assertFalse(fresh.hasContents(),"Legacy uncontrolled task cannot resume on upgrade");
            h.assertTrue(submit(fresh,r,1),"Order before structure dismantle");fresh.tick();
            var player=GameTestPlayers.create(h);
            try{
                player.setPos(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5);player.getAbilities().instabuild=true;
                h.assertTrue(HollowDismantler.dismantle(player,fresh),"Structure dismantle accepted");
                h.assertTrue(!fresh.hasContents()&&l.getBlockEntity(pos)==fresh,"Dismantle keeps empty core and destroys its task");
                if (!legacy) {
                    var bounds = new net.minecraft.world.phys.AABB(plan.minCorner(pos, Direction.NORTH).getCenter(),
                            plan.maxCorner(pos, Direction.NORTH).getCenter()).inflate(1);
                    var drops = l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, bounds);
                    var counts = new HashMap<net.minecraft.world.item.Item, Integer>();
                    for (var drop : drops) {
                        var stack = drop.getItem();
                        h.assertTrue(stack.getCount() <= stack.getMaxStackSize(), "Legal dismantling stack size");
                        counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
                    }
                    for (var entry : plan.materials().entrySet()) {
                        int expected = entry.getKey() == fresh.getBlockState().getBlock() ? 0 : entry.getValue();
                        h.assertTrue(counts.getOrDefault(entry.getKey().asItem(), 0) == expected,
                                "Exact dismantling drops for " + entry.getKey());
                    }
                    h.assertTrue(drops.size() < 1800, "Coalesced member drops, got " + drops.size());
                    h.assertFalse(HollowDismantler.dismantle(player, fresh), "Repeated dismantle has no loot");
                    System.out.println("Open dimension cube dismantled into " + drops.size() + " item stacks");
                }
            }finally{l.getServer().getPlayerList().remove(player);}
            h.succeed();
        });
    }

    @GameTest(template="hollow_empty",batch="hollow_order_cpu",timeoutTicks=200)
    public static void realCpuOrderCompletesThroughDimensionProvider(GameTestHelper h){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(56,3,29));
        for(var c:HollowStructure.cells())level.setBlock(c.at(pos,Direction.NORTH),c.block().defaultBlockState(),3);
        var hollow=(HollowBlockEntity)level.getBlockEntity(pos);var provider=hollow.provider();
        level.setBlock(provider.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var cpuPos=provider.getBlockPos().north(2);level.setBlock(cpuPos,AEBlocks.CRAFTING_STORAGE_64K.block().defaultBlockState(),3);
        var iron=AEItemKey.of(Items.IRON_INGOT);var gold=AEItemKey.of(Items.GOLD_INGOT);
        var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(iron,64)),List.of(new GenericStack(gold,4)));
        provider.getLogic().getPatternInv().setItemDirect(0,encoded);provider.getLogic().updatePatterns();
        var fixture=new HollowRecipe(List.of(new GenericStack(iron,64)),List.of(new GenericStack(gold,4)),3,0);
        var manager=level.getRecipeManager();var originals=new ArrayList<>(manager.getRecipes());var fixtures=new ArrayList<>(originals);
        fixtures.add(new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceLocation.parse("fixture:formed_cpu"),fixture));manager.replaceRecipes(fixtures);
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
                var pattern=PatternDetailsHelper.decodePattern(encoded,level);var used=new KeyCounter();used.add(iron,64);
                var plan=new appeng.crafting.CraftingPlan(new GenericStack(gold,4),1024,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,1L));
                var submitted=grid.getCraftingService().submitJob(plan,null,cpu,false,IActionSource.empty());
                h.assertTrue(submitted.successful(),"Real CPU accepts formed-provider order: "+submitted.errorCode());
                h.runAfterDelay(80,()->{
                    try{h.assertTrue(!cpu.isBusy()&&stock.get(iron)==6336&&stock.get(gold)==4&&!hollow.hasContents(),"CPU orders once despite abundant stock, completes and becomes idle");h.succeed();}
                    finally{manager.replaceRecipes(originals);}
                });
            });
        });
    }
}
