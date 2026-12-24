package org.ae2ts.ae2ts;

import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.engraver.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeEngraverSixInputGameTests {
    private static void energy(TimeEngraverBlockEntity be) {
        var tag=new CompoundTag();tag.putDouble("StoredEnergyFE",16_000_000);be.energyBuffer().load(tag);
    }
    private static void work(GameTestHelper h,TimeEngraverBlockEntity be,int ticks) {
        for(int i=0;i<ticks;i++)TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void allSixInputsProcessAndPersistWithoutMovingLegacySlots(GameTestHelper h) {
        var pos=new BlockPos(2,1,1);h.setBlock(pos,TimeEngraverRegistration.BLOCK.get());
        var be=(TimeEngraverBlockEntity)h.getBlockEntity(pos);var inv=be.inventory();
        h.assertTrue(inv.getSlots()==11,"Six inputs, one output, four cards");
        for(int i=0;i<6;i++) {
            int slot=TimeEngraverBlockEntity.inputSlot(i);
            for(var side:Direction.values()) {
                var handler=be.automation(side);int exposed=i==0?0:i+1;
                h.assertTrue(handler.getSlots()==7 && handler.isItemValid(exposed,new ItemStack(Items.DIAMOND_BLOCK)),"Automation exposes every input");
                h.assertTrue(handler.insertItem(exposed,new ItemStack(Items.DIAMOND_BLOCK,65537),true).getCount()==1,"Every input simulates its 65536 capacity");
                h.assertTrue(inv.getStackInSlot(slot).isEmpty(),"Simulation leaves storage unchanged");
            }
            inv.setStackInSlot(slot,new ItemStack(Items.DIAMOND_BLOCK,i+1));
        }
        inv.setStackInSlot(1,new ItemStack(AEItems.ENGINEERING_PROCESSOR.asItem(),12));
        for(int card=2;card<6;card++)inv.setStackInSlot(card,new ItemStack(AEItems.SPEED_CARD.asItem()));
        var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());
        var restored=new TimeEngraverBlockEntity(be.getBlockPos(),be.getBlockState());
        restored.loadWithComponents(saved,h.getLevel().registryAccess());
        for(int slot=0;slot<11;slot++)h.assertTrue(ItemStack.matches(inv.getStackInSlot(slot),restored.inventory().getStackInSlot(slot)),"All input/output/card stacks survive NBT");
        restored.setRemoved();
        var legacy=saved.copy();var inventory=legacy.getCompound("inventory");
        inventory.putInt("LayoutVersion",2);var items=inventory.getList("StoredItems",10);
        items.removeIf(item->((CompoundTag)item).getInt("Slot")>=6);
        var old=new TimeEngraverBlockEntity(be.getBlockPos(),be.getBlockState());old.loadWithComponents(legacy,h.getLevel().registryAccess());
        for(int slot=0;slot<6;slot++)h.assertTrue(ItemStack.matches(inv.getStackInSlot(slot),old.inventory().getStackInSlot(slot)),"Legacy input/output/cards stay in place");
        h.assertTrue(old.inventory().getSlots()==11,"Legacy save expands to eleven slots");old.setRemoved();
        for(int card=2;card<6;card++)inv.setStackInSlot(card,ItemStack.EMPTY);
        inv.setStackInSlot(1,ItemStack.EMPTY);
        for(int i=0;i<6;i++) {energy(be);work(h,be,160);}
        for(int i=0;i<6;i++)h.assertTrue(inv.getStackInSlot(TimeEngraverBlockEntity.inputSlot(i)).isEmpty(),"Every input is processed");
        h.assertTrue(inv.getStackInSlot(1).getCount()==189,"Six sequential batches produce exact results without increasing parallelism");
        h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=60)
    public static void extraInputsMenuSafetyAndActiveBatchReload(GameTestHelper h) {
        var pos=new BlockPos(2,1,1);h.setBlock(pos,TimeEngraverRegistration.BLOCK.get());
        var be=(TimeEngraverBlockEntity)h.getBlockEntity(pos);var inv=be.inventory();
        var player=GameTestPlayers.create(h);
        try {
            player.setPos(be.getBlockPos().getCenter());player.getInventory().clearContent();
            var menu=new TimeEngraverMenu(1,player.getInventory(),be);
            h.assertTrue(menu.slots.size()==47,"Expanded menu includes player slots");
            for(int i=0;i<6;i++) {
                int slot=TimeEngraverBlockEntity.inputSlot(i);var ui=menu.slots.get(slot);
                h.assertTrue(ui.x==20+i%3*18 && ui.y==20+i/3*18,"Inputs use a three by two layout");
                inv.setStackInSlot(slot,new ItemStack(Items.DIAMOND_BLOCK,65536));
                menu.clicked(slot,0,ClickType.PICKUP,player);
                h.assertTrue(menu.getCarried().getCount()==64 && inv.getStackInSlot(slot).getCount()==65472,"All input pickups cap the carried stack");
                menu.setCarried(ItemStack.EMPTY);menu.quickMoveStack(player,slot);
                h.assertTrue(inv.getStackInSlot(slot).getCount()==65408,"All input shift withdrawals preserve large remainder");
                inv.setStackInSlot(slot,ItemStack.EMPTY);
            }
            player.getInventory().clearContent();
            inv.setStackInSlot(0,new ItemStack(Items.DIAMOND_BLOCK,65536));
            inv.setStackInSlot(6,new ItemStack(Items.DIAMOND_BLOCK,65530));
            player.getInventory().setItem(9,new ItemStack(Items.DIAMOND_BLOCK,64));
            menu.quickMoveStack(player,11);
            h.assertTrue(inv.getStackInSlot(6).getCount()==65536 && inv.getStackInSlot(7).getCount()==58,"Shift insert fills existing buffers then empty inputs");
            for(int i=0;i<6;i++)inv.setStackInSlot(TimeEngraverBlockEntity.inputSlot(i),ItemStack.EMPTY);
            inv.setStackInSlot(0,new ItemStack(Items.DIRT));
            inv.setStackInSlot(10,new ItemStack(Items.DIAMOND_BLOCK,2));energy(be);work(h,be,80);
            var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());
            h.assertTrue(saved.getInt("batchSlot")==10 && saved.getInt("progress")==80,"Unsupported material does not block a later valid input");
            be.loadWithComponents(saved,h.getLevel().registryAccess());work(h,be,80);
            h.assertTrue(inv.getStackInSlot(10).isEmpty() && inv.getStackInSlot(0).is(Items.DIRT)
                    && inv.getStackInSlot(1).getCount()==18,"Reload continues active extra input without consuming another slot");
        } finally {h.getLevel().getServer().getPlayerList().remove(player);}
        h.succeed();
    }
}
