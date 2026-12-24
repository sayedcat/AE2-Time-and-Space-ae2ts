package org.ae2ts.ae2ts;

import Item.ModItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.engraver.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class ShimmeringSupportRecipeGameTests {
    static Item crystal(){return BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2ts:time_crystal_block"));}
    static Item support(){return BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2ts:shimmering_support"));}
    static TimeEngraverBlockEntity machine(GameTestHelper h){
        h.setBlock(2,1,2,TimeEngraverRegistration.BLOCK.get());var be=(TimeEngraverBlockEntity)h.getBlockEntity(new BlockPos(2,1,2));
        var tag=new CompoundTag();tag.putDouble("StoredEnergyFE",16000000);be.energyBuffer().load(tag);
        be.inventory().setStackInSlot(2,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack());return be;
    }
    static void tick(GameTestHelper h,TimeEngraverBlockEntity m){TimeEngraverBlockEntity.tick(h.getLevel(),m.getBlockPos(),m.getBlockState(),m);}
    @GameTest(template="empty",timeoutTicks=60,batch="support_complete")
    public static void completeSupportIngredientsNeverBecomeProcessors(GameTestHelper h){
        var m=machine(h);var inv=m.inventory();inv.setStackInSlot(0,new ItemStack(Items.IRON_BARS,64));inv.setStackInSlot(6,new ItemStack(crystal(),16));inv.setStackInSlot(7,new ItemStack(Items.GOLD_BLOCK,16));
        tick(h,m);
        h.assertTrue(inv.getStackInSlot(1).is(support())&&inv.getStackInSlot(1).getCount()==16,"Full real support recipe produces exactly sixteen supports");
        for(int slot:new int[]{0,6,7})h.assertTrue(inv.getStackInSlot(slot).isEmpty(),"Support consumes exact recipe input slot "+slot);h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60,batch="support_partial")
    public static void partialSupportProtectsGoldAndResumesAfterSave(GameTestHelper h){
        var m=machine(h);var inv=m.inventory();inv.setStackInSlot(0,new ItemStack(Items.IRON_BARS,64));inv.setStackInSlot(6,new ItemStack(Items.GOLD_BLOCK,16));
        double energy=m.energyBuffer().storedFE();for(int i=0;i<4;i++)tick(h,m);
        h.assertTrue(inv.getStackInSlot(1).isEmpty()&&inv.getStackInSlot(6).getCount()==16&&m.energyBuffer().storedFE()==energy,"Two support ingredients wait without processor output, material or energy loss");
        m.loadWithComponents(m.saveWithoutMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());
        inv.setStackInSlot(7,new ItemStack(crystal(),15));tick(h,m);
        h.assertTrue(inv.getStackInSlot(1).isEmpty()&&inv.getStackInSlot(6).getCount()==16&&inv.getStackInSlot(7).getCount()==15,"Missing one crystal block never falls back to processor");
        inv.setStackInSlot(7,new ItemStack(crystal(),16));tick(h,m);
        h.assertTrue(inv.getStackInSlot(1).is(support())&&inv.getStackInSlot(1).getCount()==16,"Completing missing material after reload crafts support");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60,batch="support_gold")
    public static void goldAloneAndUnrelatedQueuedMaterialStillProcess(GameTestHelper h){
        var m=machine(h);var inv=m.inventory();inv.setStackInSlot(0,new ItemStack(Items.GOLD_BLOCK,2));tick(h,m);
        h.assertTrue(inv.getStackInSlot(1).is(appeng.core.definitions.AEItems.LOGIC_PROCESSOR.asItem())&&inv.getStackInSlot(1).getCount()==9&&inv.getStackInSlot(0).getCount()==1,"Gold alone retains native nine-processor recipe");
        inv.setStackInSlot(6,new ItemStack(Items.DIRT));tick(h,m);
        h.assertTrue(inv.getStackInSlot(1).getCount()==18&&inv.getStackInSlot(0).isEmpty()&&inv.getStackInSlot(6).is(Items.DIRT),"Unrelated queued material does not block valid processor recipe");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60,batch="support_pairs")
    public static void everyIncompleteSupportCombinationWaitsAndKeepsInputsVisible(GameTestHelper h){
        var m=machine(h);var inv=m.inventory();
        for(int omitted=0;omitted<3;omitted++){
            for(int slot:new int[]{0,6,7})inv.setStackInSlot(slot,ItemStack.EMPTY);
            Item[] items={Items.IRON_BARS,crystal(),Items.GOLD_BLOCK};int[] counts={64,16,16};int[] slots={0,6,7};
            for(int i=0;i<3;i++)if(i!=omitted)inv.setStackInSlot(slots[i],new ItemStack(items[i],counts[i]));
            double energy=m.energyBuffer().storedFE();tick(h,m);
            h.assertTrue(inv.getStackInSlot(1).isEmpty()&&energy==m.energyBuffer().storedFE(),"Every partial pair waits with no output or cost, missing "+omitted);
            for(int i=0;i<3;i++)if(i!=omitted)h.assertTrue(inv.getStackInSlot(slots[i]).getCount()==counts[i],"Partial input remains visible and exact "+i);
        }
        h.succeed();
    }
}
