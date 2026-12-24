package org.ae2ts.ae2ts;

import java.util.*;
import Item.ModItem;
import appeng.api.stacks.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.machine.*;
import org.ae2ts.ae2ts.engraver.*;
import org.ae2ts.ae2ts.injector.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class MachineParallelFixGameTests {
    @GameTest(template="empty",timeoutTicks=60)
    public static void realGoldWithCardsAndIncompleteRecipeDoesNotBlock(GameTestHelper h){
        h.setBlock(2,1,1,TimeEngraverRegistration.BLOCK.get());var be=(TimeEngraverBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        var tag=new CompoundTag();tag.putDouble("StoredEnergyFE",16000000);be.energyBuffer().load(tag);
        be.inventory().setStackInSlot(0,new ItemStack(Items.GOLD_BLOCK,59));
        for(int i=2;i<6;i++)be.inventory().setStackInSlot(i,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack());
        TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(be.inventory().getStackInSlot(0).getCount()==58&&be.inventory().getStackInSlot(1).is(appeng.core.definitions.AEItems.LOGIC_PROCESSOR.asItem())&&be.inventory().getStackInSlot(1).getCount()==9,"59 gold with cards completes one native recipe despite incomplete progression recipes");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void incompleteInjectedCrystalStaysVisibleAndLegacyStagingReturns(GameTestHelper h){
        h.setBlock(2,1,1,TimeInjectorRegistration.BLOCK.get());var be=(TimeInjectorBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        var crystal=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2ts:time_injected_crystal_block"));
        be.inventory().setStackInSlot(0,new ItemStack(crystal,3));for(int i=0;i<5;i++)TimeInjectorBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(be.inventory().getStackInSlot(0).getCount()==3,"Missing companions never hide crystal input");
        var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());var staged=new ListTag();staged.add(GenericStack.writeTag(h.getLevel().registryAccess(),new GenericStack(AEItemKey.of(crystal),7)));saved.getCompound("TierWork").put("Staged",staged);
        be.loadWithComponents(saved,h.getLevel().registryAccess());TimeInjectorBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(be.inventory().getStackInSlot(0).getCount()==10,"Seven legacy cached crystals returned exactly once");TimeInjectorBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);h.assertTrue(be.inventory().getStackInSlot(0).getCount()==10,"No duplicate recovery");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void inheritedOneAndSeventeenCopiesPersistAndDoNotGrowMidCycle(GameTestHelper h){
        TierMachineGameTests.fixtures(h);h.setBlock(2,1,1,TimeEngraverRegistration.BLOCK.get());var be=(TimeEngraverBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        for(int count:new int[]{1,17}){
            be.inventory().setStackInSlot(0,new ItemStack(Items.COBBLESTONE,count));be.inventory().setStackInSlot(1,ItemStack.EMPTY);
            TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
            var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());be.loadWithComponents(saved,h.getLevel().registryAccess());
            for(int i=1;i<160;i++)TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
            h.assertTrue(be.inventory().getStackInSlot(1).getCount()==Math.min(count,16)&&be.inventory().getStackInSlot(0).getCount()==Math.max(0,count-16),"Actual parallel copies, fixed duration and persisted count: "+count);
            if(count==17){for(int i=0;i<160;i++)TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);h.assertTrue(be.inventory().getStackInSlot(1).getCount()==17&&be.inventory().getStackInSlot(0).isEmpty(),"Remainder starts without waiting for 16");}
        }
        for(String machine:List.of("injector","engraver","assembly"))h.assertTrue(TierRecipeCatalog.localViews(h.getLevel(),machine).stream().filter(r->r.result().is(Items.APPLE)).allMatch(r->r.result().getCount()==1&&r.inputs().getFirst().count()==1),"JEI exposes one-copy patterns");
        h.succeed();
    }
}
