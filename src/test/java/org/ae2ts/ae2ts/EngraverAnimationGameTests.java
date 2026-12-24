package org.ae2ts.ae2ts;

import net.minecraft.core.*;
import Item.ModItem;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.engraver.*;
import appeng.core.definitions.AEItems;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class EngraverAnimationGameTests {
    @GameTest(template="empty",timeoutTicks=100)
    public static void engraverVisualActualCardsPauseAndCompletion(GameTestHelper h){
        var p=new BlockPos(2,1,2);h.setBlock(p,TimeEngraverRegistration.BLOCK.get());
        h.runAfterDelay(10,()->{
            var be=(TimeEngraverBlockEntity)h.getBlockEntity(p);var inv=be.inventory();
            for(int cards=0;cards<=4;cards++){
                inv.setStackInSlot(0,ItemStack.EMPTY);inv.setStackInSlot(1,ItemStack.EMPTY);
                for(int i=0;i<4;i++)inv.setStackInSlot(2+i,i<cards?new ItemStack(AEItems.SPEED_CARD.asItem()):ItemStack.EMPTY);
                inv.setStackInSlot(0,new ItemStack(Items.DIAMOND_BLOCK,16));
                var full=new net.minecraft.nbt.CompoundTag();full.putDouble("StoredEnergyFE",16_000_000);be.energyBuffer().load(full);
                TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
                var tag=be.getUpdateTag(h.getLevel().registryAccess());
                var packet=be.getUpdatePacket();h.assertTrue(packet.getTag().equals(tag)&&!tag.contains("inventory"),"Actual animation packet is compact and contains no inventory");
                h.assertTrue(tag.getInt("VisualSpeed")==1<<cards&&tag.getInt("VisualCards")==cards,"Actual installed speed cards synchronized");
                h.assertTrue(tag.getInt("VisualProgress")==1<<cards&&tag.getBoolean("VisualWorking"),"Visual phase follows successful processing");
                inv.setStackInSlot(1,new ItemStack(AEItems.ENGINEERING_PROCESSOR.asItem(),65536));
                TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
                var paused=be.getUpdateTag(h.getLevel().registryAccess());
                h.assertTrue(!paused.getBoolean("VisualWorking")&&paused.getInt("VisualProgress")==tag.getInt("VisualProgress"),"Blocked output freezes phase");
                inv.setStackInSlot(1,ItemStack.EMPTY);be.energyBuffer().load(new net.minecraft.nbt.CompoundTag());
                TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
                var empty=be.getUpdateTag(h.getLevel().registryAccess());h.assertTrue(!empty.getBoolean("VisualWorking")&&empty.getInt("VisualProgress")==tag.getInt("VisualProgress"),"No energy freezes phase");
            }
            var full=new net.minecraft.nbt.CompoundTag();full.putDouble("StoredEnergyFE",16_000_000);be.energyBuffer().load(full);
            for(int i=0;i<40;i++)TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
            h.assertTrue(inv.getStackInSlot(1).getCount()==144,"Original recipe output exact");
            h.assertTrue(!be.getUpdateTag(h.getLevel().registryAccess()).getBoolean("VisualWorking"),"Completion stops advancement");
            inv.setStackInSlot(0,new ItemStack(Items.DIAMOND_BLOCK,16));
            be.energyBuffer().load(full);
            TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
            h.assertTrue(be.getUpdateTag(h.getLevel().registryAccess()).getInt("VisualProgress")==16,"Next batch resets phase");h.succeed();
        });
    }
}

