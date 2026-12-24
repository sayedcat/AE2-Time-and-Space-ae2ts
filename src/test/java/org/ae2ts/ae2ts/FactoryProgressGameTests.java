package org.ae2ts.ae2ts;

import java.util.*;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.factory.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.vector.VectorResourceMode;
import org.ae2ts.ae2ts.vector.work.WorkTimeCollection;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class FactoryProgressGameTests {
    @GameTest(template="empty",batch="factory_progress",timeoutTicks=180)
    public static void realInterfaceAcceleratesPaidTaskAndProgressPersists(GameTestHelper h){
        var l=h.getLevel();var pos=h.absolutePos(new BlockPos(7,3,7));
        for(var c:FactoryStructure.cells())l.setBlock(c.at(pos,Direction.NORTH),c.block().defaultBlockState(),3);
        var f=(FactoryBlockEntity)l.getBlockEntity(pos);var provider=f.provider();
        l.setBlock(provider.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var hostPos=provider.getBlockPos().north(2);l.setBlock(hostPos,TimeTechInterfaceRegistration.TIME_BLOCK.get().defaultBlockState(),3);
        var host=(TimeTechInterfaceBlockEntity)l.getBlockEntity(hostPos);
        var iron=AEItemKey.of(Items.IRON_INGOT);var gold=AEItemKey.of(Items.GOLD_INGOT);
        var recipe=new FactoryRecipe(List.of(new GenericStack(iron,1)),List.of(new GenericStack(gold,1)),400,0);
        var manager=l.getRecipeManager();var original=new ArrayList<>(manager.getRecipes());var fixtures=new ArrayList<>(original);
        fixtures.add(new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceLocation.parse("fixture:factory_progress"),recipe));manager.replaceRecipes(fixtures);
        h.runAtTickTime(60,()->{
            var stock=new KeyCounter();stock.add(iron,1000);
            var time=new org.ae2ts.ae2ts.storage.TimeStorageCellInventory(ModItem.TIME_STORAGE_CELL_1M.toStack(),null);
            time.insert(TimeKey.INSTANCE,1_000_000,Actionable.MODULATE,IActionSource.empty());
            provider.getMainNode().getGrid().getStorageService().addGlobalStorageProvider(mounts->mounts.mount(time));
            provider.getMainNode().getGrid().getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Factory progress stock");}
                public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stock.add(k,n);return n;}
                public long extract(AEKey k,long n,Actionable a,IActionSource s){long got=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,got);return got;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
            }));
            h.assertTrue(FactoryOrderGameTests.submit(f,recipe,1),"Task explicitly ordered");f.tick();h.assertTrue(f.ticksTotal()==400&&f.ticksDone()==0,"Real job total captured at reservation");
            f.tick();h.assertTrue(f.ticksDone()==1,"Normal tick advances once");
            var tag=f.saveWithoutMetadata(l.registryAccess());f.loadWithComponents(tag,l.registryAccess());
            h.assertTrue(f.ticksTotal()==400&&f.ticksDone()==1,"Progress survives NBT");
            tag.remove("FactoryTotalTicks");f.loadWithComponents(tag,l.registryAccess());
            h.assertTrue(f.ticksTotal()==400&&f.ticksDone()==1,"Legacy in-flight job recovers original total");
            host.getConfig().setStack(0,new GenericStack(TimeKey.INSTANCE,50000));
            var links=host.vectorConnections();
            for(int i=0;i<4&&links.inputMode()!=VectorResourceMode.REJECT;i++)links.cycleMode(false);
            for(int i=0;i<4&&links.outputMode()!=VectorResourceMode.TIME;i++)links.cycleMode(true);
            int port=links.reserve(Direction.UP);h.assertTrue(links.connect(port,pos,Direction.NORTH),"Interface points to nucleus");
            h.assertTrue(links.setAccelerationTier(0),"128x selected");WorkTimeCollection.refresh(host);
            h.assertTrue(host.timeLogic().online(),"Actual interface on powered network");
            long before=time.amountMilliBuckets().longValueExact();int progress=f.ticksDone();f.tick();
            h.assertTrue(f.ticksDone()-progress==128&&before-time.amountMilliBuckets().longValueExact()==500,"128 real task ticks for one exact acceleration payment: delta="+(f.ticksDone()-progress)+", paid="+(before-time.amountMilliBuckets().longValueExact()));
            int same=f.ticksDone();f.tick();h.assertTrue(f.ticksDone()==same+1,"Second same-world-tick call does not pay twice");
            var roof=l.getBlockState(pos.above(6));l.setBlock(pos.above(6),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
            int stalled=f.ticksDone();f.tick();h.assertTrue(f.ticksDone()==stalled,"Broken structure never advances displayed work");
            l.setBlock(pos.above(6),roof,3);
            for(int i=0;i<400;i++)f.tick();h.assertTrue(stock.get(gold)==1&&stock.get(iron)==1000&&f.ticksDone()==400&&!f.hasContents(),"Accelerated order completes once despite abundant network stock");
            manager.replaceRecipes(original);h.succeed();
        });
    }
}
