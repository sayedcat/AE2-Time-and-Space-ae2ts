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
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.factory.*;
import org.ae2ts.ae2ts.provider.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class FactoryOrderGameTests {
    public static boolean submit(FactoryBlockEntity f,FactoryRecipe recipe,int count){
        var materials=recipe.inputs().stream().filter(s->s.what()!=org.ae2ts.ae2ts.substance.TimeKey.INSTANCE).toList();
        var encoded=PatternDetailsHelper.encodeProcessingPattern(materials,recipe.outputs());
        var pattern=PatternDetailsHelper.decodePattern(encoded,f.getLevel());
        var counters=new KeyCounter[materials.size()];for(int i=0;i<counters.length;i++){counters[i]=new KeyCounter();counters[i].add(materials.get(i).what(),materials.get(i).amount()*count);}
        return f.acceptOrder(f.provider(),pattern,counters);
    }
    @GameTest(template="empty",batch="factory_order_limit",timeoutTicks=180)
    public static void oneStellarOrderDoesNotRepeatAndRemovalDestroysContents(GameTestHelper h){
        var l=h.getLevel();var pos=h.absolutePos(new BlockPos(7,3,7));
        for(var c:FactoryStructure.cells())l.setBlock(c.at(pos,Direction.NORTH),c.block().defaultBlockState(),3);
        var f=(FactoryBlockEntity)l.getBlockEntity(pos);var inlet=f.provider();
        l.setBlock(inlet.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        h.runAtTickTime(60,()->{
            var r=(FactoryRecipe)l.getRecipeManager().byKey(ResourceLocation.parse("ae2ts:progression/stellar_pulsation")).orElseThrow().value();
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
            var saved=f.saveWithoutMetadata(l.registryAccess());f.loadWithComponents(saved,l.registryAccess());
            for(int i=0;i<r.ticks()*4;i++)f.tick();
            h.assertTrue(stock.get(result.what())==1&&!f.hasContents(),"Exactly one stellar output then idle despite abundant stock");
            for(var in:r.inputs())if(in.what()!=org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)h.assertTrue(stock.get(in.what())==in.amount()*1000,"Only handed-over order materials are used, never network stock");
            reject[0]=true;h.assertTrue(submit(f,r,2),"Two operations accepted as bounded order");
            for(int i=0;i<r.ticks()*2;i++)f.tick();
            h.assertTrue(f.pendingReturns().get(result.what())==1,"Blocked first output prevents processing queued second order");
            var blocked=f.saveWithoutMetadata(l.registryAccess());f.loadWithComponents(blocked,l.registryAccess());reject[0]=false;
            for(int i=0;i<r.ticks()*4;i++)f.tick();
            h.assertTrue(stock.get(result.what())==3&&!f.hasContents(),"Restored blocked two-operation order returns exactly twice");
            h.assertTrue(submit(f,r,1),"Dismantle during a paid task");f.tick();f.tick();
            var loot=net.minecraft.world.level.block.Block.getDrops(f.getBlockState(),l,pos,f);
            h.assertTrue(loot.size()==1&&!loot.getFirst().has(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA),"Core loot has no task NBT");
            long before=stock.get(result.what());l.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
            h.assertFalse(f.hasContents(),"Removal clears paid work and all buffers without refund");
            var entities=l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(2));
            h.assertTrue(entities.isEmpty(),"Removal emits no packed core, ingredients or pending products");
            l.setBlock(pos,org.ae2ts.ae2ts.block.SpacetimeFactoryNucleusRegistration.BLOCK.get().defaultBlockState(),3);
            var fresh=(FactoryBlockEntity)l.getBlockEntity(pos);for(int i=0;i<r.ticks()*2;i++)fresh.tick();
            h.assertTrue(!fresh.hasContents()&&stock.get(result.what())==before,"Fresh core never resumes destroyed task");
            var legacy=saved.copy();legacy.remove("TierNetworkWork");legacy.remove("FactoryOrderVersion");fresh.loadWithComponents(legacy,l.registryAccess());
            h.assertFalse(fresh.hasContents(),"Legacy uncontrolled task cannot resume on upgrade");h.succeed();
        });
    }
}
