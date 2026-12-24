package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.assembly.*;
import org.ae2ts.ae2ts.machine.*;
import org.ae2ts.ae2ts.storage.TimeStorageCellInventory;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class AssemblyTimeProcessorGameTests {
    @GameTest(templateNamespace="ae2ts",template="empty")
    public static void longMaxRecipeLoadedWithExactMaterials(GameTestHelper h){
        var r=(BatchRecipe)h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("ae2ts:progression/time_storage_component_long_max")).orElseThrow().value();
        var expected=java.util.List.of(ModItem.TIME_STORAGE_COMPONENT_256M.get(),appeng.core.definitions.AEItems.CELL_COMPONENT_256K.asItem(),appeng.core.definitions.AEItems.SPATIAL_128_CELL_COMPONENT.asItem(),ModItem.ENTROPY.get());
        h.assertTrue(r.inputs().size()==4&&r.inputs().stream().map(BatchRecipe.Input::count).toList().equals(java.util.List.of(16,16,256,64)),"Exact four material amounts");
        for(int i=0;i<4;i++)h.assertTrue(r.inputs().get(i).ingredient().test(new ItemStack(expected.get(i))),"Actual registered ingredient "+i);
        h.assertTrue(r.machine().equals("assembly")&&r.result().is(ModItem.TIME_STORAGE_COMPONENT_LONG_MAX.get())&&r.result().getCount()==1&&r.ticks()==1200&&r.time()==65536000&&r.energy()==167772160,"Exact output, duration, time and FE");h.succeed();
    }
    @GameTest(templateNamespace="ae2ts",template="empty",timeoutTicks=140)
    public static void fourSecondsNineProcessorsExact256BucketsAndNoUnpaidOutput(GameTestHelper h){
        var l=h.getLevel();var pos=new BlockPos(2,1,1);h.setBlock(pos,SpacetimeAssemblyRegistration.BLOCK.get());
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var be=(SpacetimeAssemblyBlockEntity)h.getBlockEntity(pos);
        var r=(BatchRecipe)l.getRecipeManager().byKey(ResourceLocation.parse("ae2ts:progression/assembly_time_processor")).orElseThrow().value();
        h.assertTrue(r.machine().equals("assembly")&&r.inputs().size()==1&&r.inputs().getFirst().count()==1&&r.inputs().getFirst().ingredient().test(new ItemStack(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK_ITEM.get()))&&r.result().is(ModItem.TIME_PROCESSOR.get())&&r.result().getCount()==9&&r.ticks()==80&&r.time()==256000&&r.energy()==10240,"Exact assembly recipe parameters");
        h.assertTrue(l.getRecipeManager().byKey(ResourceLocation.parse("ae2ts:progression/e02")).isPresent(),"Existing engraving route remains");
        h.runAtTickTime(60,()->{
            var cell=new TimeStorageCellInventory(ModItem.TIME_STORAGE_CELL_1K.toStack(),null);
            cell.insert(TimeKey.INSTANCE,255999,Actionable.MODULATE,IActionSource.empty());
            be.mainNode().getGrid().getStorageService().addGlobalStorageProvider(mounts->mounts.mount(cell));
            AssemblyBoardsGameTests.charge(be);
            AssemblyBoardsGameTests.tick(h,be,100);
            h.assertTrue(be.inventory().getStackInSlot(9).isEmpty()&&cell.amountMilliBuckets().longValueExact()==255999,"Missing crystal consumes no time");
            be.inventory().setStackInSlot(0,new ItemStack(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK_ITEM.get(),2));
            AssemblyBoardsGameTests.tick(h,be,40);var saved=be.saveWithoutMetadata(l.registryAccess());be.loadWithComponents(saved,l.registryAccess());
            AssemblyBoardsGameTests.tick(h,be,39);
            h.assertTrue(be.inventory().getStackInSlot(9).isEmpty()&&be.data.get(7)==79,"No output before 80 ticks, progress survives NBT");
            AssemblyBoardsGameTests.tick(h,be,5);
            h.assertTrue(be.inventory().getStackInSlot(9).isEmpty()&&be.inventory().getStackInSlot(0).getCount()==2&&cell.amountMilliBuckets().longValueExact()==255999,"Short one mB never partially charges or consumes crystal");
            cell.insert(TimeKey.INSTANCE,1,Actionable.MODULATE,IActionSource.empty());AssemblyBoardsGameTests.tick(h,be,1);
            h.assertTrue(be.inventory().getStackInSlot(9).is(ModItem.TIME_PROCESSOR.get())&&be.inventory().getStackInSlot(9).getCount()==9&&be.inventory().getStackInSlot(0).getCount()==1&&cell.amountMilliBuckets().signum()==0,"Exactly one crystal and 256 B produce nine processors");
            AssemblyBoardsGameTests.tick(h,be,100);
            h.assertTrue(be.inventory().getStackInSlot(9).getCount()==9&&be.inventory().getStackInSlot(0).getCount()==1,"No second unpaid output");
            be.inventory().setStackInSlot(9,r.result().copyWithCount(65528));cell.insert(TimeKey.INSTANCE,256000,Actionable.MODULATE,IActionSource.empty());
            AssemblyBoardsGameTests.tick(h,be,100);
            h.assertTrue(cell.amountMilliBuckets().longValueExact()==256000&&be.inventory().getStackInSlot(0).getCount()==1,"Full output never spends time or material");
            be.inventory().setStackInSlot(9,ItemStack.EMPTY);AssemblyBoardsGameTests.tick(h,be,1);
            h.assertTrue(be.inventory().getStackInSlot(9).getCount()==9&&be.inventory().getStackInSlot(0).isEmpty()&&cell.amountMilliBuckets().signum()==0,"Unblocking completes once with exact second payment");
            h.succeed();
        });
    }
}
