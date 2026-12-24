package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.networking.GridFlags;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.engraver.*;
import org.ae2ts.ae2ts.injector.*;
import org.ae2ts.ae2ts.machine.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeMachineEnergyGameTests {
    @GameTest(template="empty", timeoutTicks=40)
    public static void menuEnergySyncPreservesLargeValuesAndUpdates(GameTestHelper h) {
        var a=new BlockPos(2,1,1); var b=new BlockPos(2,1,3);
        h.setBlock(a,TimeInjectorRegistration.BLOCK.get());
        h.setBlock(b,TimeEngraverRegistration.BLOCK.get());
        var player=GameTestPlayers.create(h);
        try {
            var injector=(TimeInjectorBlockEntity)h.getBlockEntity(a);
            var engraver=(TimeEngraverBlockEntity)h.getBlockEntity(b);
            var serverInjector=new TimeInjectorMenu(1,player.getInventory(),injector);
            var clientInjector=new TimeInjectorMenu(1,player.getInventory(),(TimeInjectorBlockEntity)null);
            var serverEngraver=new TimeEngraverMenu(2,player.getInventory(),engraver);
            var clientEngraver=new TimeEngraverMenu(2,player.getInventory(),(TimeEngraverBlockEntity)null);
            relayData(serverInjector,clientInjector);
            relayData(serverEngraver,clientEngraver);
            for(int requested:new int[]{0,1,32767,32768,65535,65536,1234567,8_000_000,16_000_000,0}) {
                var tag=new CompoundTag();tag.putDouble("StoredEnergyFE",requested);
                injector.energyBuffer().load(tag);engraver.energyBuffer().load(tag);
                serverInjector.broadcastChanges();serverEngraver.broadcastChanges();
                h.assertTrue(clientInjector.energyStored()==Math.min(requested,8_000_000),"Injector synchronized FE must match actual buffer at "+requested);
                h.assertTrue(clientEngraver.energyStored()==requested,"Engraver synchronized FE must match actual buffer at "+requested);
                h.assertTrue(clientInjector.energyCapacity()==8_000_000 && clientEngraver.energyCapacity()==16_000_000,"Capacity must synchronize without 16-bit truncation");
                h.assertTrue(injector.energyBuffer().getEnergyStored()==Math.min(requested,8_000_000)
                        && engraver.energyBuffer().getEnergyStored()==requested,"Reading and synchronizing FE must not consume energy");
            }
        } finally { h.getLevel().getServer().getPlayerList().remove(player); }
        h.succeed();
    }

    private static void relayData(net.minecraft.world.inventory.AbstractContainerMenu server,
            net.minecraft.world.inventory.AbstractContainerMenu client) {
        server.addSlotListener(new net.minecraft.world.inventory.ContainerListener() {
            @Override public void slotChanged(net.minecraft.world.inventory.AbstractContainerMenu menu,int index,ItemStack stack) {}
            @Override public void dataChanged(net.minecraft.world.inventory.AbstractContainerMenu menu,int index,int value) {
                // Exercise the signed 16-bit representation used by vanilla menu data packets.
                client.setData(index,(short)value);
            }
        });
    }

    @GameTest(template="empty", timeoutTicks=120)
    public static void realNetworkChargesLocalBuffersWithoutChannels(GameTestHelper h) {
        var a=new BlockPos(2,1,1);var b=new BlockPos(2,1,3);
        h.setBlock(a,TimeInjectorRegistration.BLOCK.get());
        h.setBlock(b,TimeEngraverRegistration.BLOCK.get());
        h.runAtTickTime(25,()->{
            h.assertTrue(((TimeMachineStatus)h.getBlockEntity(a)).deviceStatus().equals("offline"),"Unpowered machine is offline");
            h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
            h.setBlock(1,1,3,AEBlocks.CREATIVE_ENERGY_CELL.block());
        });
        h.runAtTickTime(90,()->{
            for(var pos:new BlockPos[]{a,b}) {
                var machine=(TimeMachineStatus)h.getBlockEntity(pos);
                h.assertTrue(!machine.mainNode().getNode().hasFlag(GridFlags.REQUIRE_CHANNEL),"Processing machine must not request a channel");
                h.assertTrue(machine.deviceStatus().equals("online"),"Powered channelless machine is online");
                var energy=machine.energyBuffer();
                h.assertTrue(energy.getEnergyStored()==energy.getMaxEnergyStored(),"Real AE network fills idle local buffer");
                var cap=h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK,h.absolutePos(pos),null);
                h.assertTrue(cap==energy && !cap.canReceive() && !cap.canExtract(),"Jade sees real storage without enabling external power transfer");
                h.assertTrue(cap.extractEnergy(1000,false)==0 && cap.receiveEnergy(1000,false)==0,"Diagnostic capability cannot move energy");
                var tag=((net.minecraft.world.level.block.entity.BlockEntity)machine).saveWithoutMetadata(h.getLevel().registryAccess());
                h.assertTrue(tag.getDouble("StoredEnergyFE")==energy.storedFE(),"World save contains exact local energy");
                energy.consume(123.5);
                var restored=new MachineEnergyBuffer(energy.getMaxEnergyStored(),()->{});
                var saved=new CompoundTag();energy.save(saved);restored.load(saved);
                h.assertTrue(restored.storedFE()==energy.storedFE(),"Fractional FE survives reload");
            }
            h.succeed();
        });
    }

    @GameTest(template="empty", timeoutTicks=60)
    public static void processingConsumesExactTaskCostAndPausesWithoutEnergy(GameTestHelper h) {
        var a=new BlockPos(2,1,1);var b=new BlockPos(2,1,3);
        h.setBlock(a,TimeInjectorRegistration.BLOCK.get());h.setBlock(b,TimeEngraverRegistration.BLOCK.get());
        h.runAtTickTime(25,()->{
            var injector=(TimeInjectorBlockEntity)h.getBlockEntity(a);
            var engraver=(TimeEngraverBlockEntity)h.getBlockEntity(b);
            for(int cards:new int[]{0,4}) {
                injector.resetImmediateProcessing();
                engraver.resetImmediateProcessing();
                for(int slot=2;slot<6;slot++) {
                    injector.inventory().setStackInSlot(slot,cards==0?ItemStack.EMPTY:new ItemStack(AEItems.SPEED_CARD.asItem()));
                    engraver.inventory().setStackInSlot(slot,cards==0?ItemStack.EMPTY:new ItemStack(AEItems.SPEED_CARD.asItem()));
                }
                var tag=new CompoundTag();tag.putDouble("StoredEnergyFE",8_000_000);injector.energyBuffer().load(tag);
                tag.putDouble("StoredEnergyFE",16_000_000);engraver.energyBuffer().load(tag);
                injector.inventory().setStackInSlot(0,new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get(),3));
                injector.inventory().setStackInSlot(1,ItemStack.EMPTY);
                engraver.inventory().setStackInSlot(0,new ItemStack(Items.DIAMOND_BLOCK,2));
                engraver.inventory().setStackInSlot(1,ItemStack.EMPTY);
                for(int i=0;i<(cards==0?600:38);i++) TimeInjectorBlockEntity.tick(h.getLevel(),injector.getBlockPos(),injector.getBlockState(),injector);
                for(int i=0;i<(cards==0?160:10);i++) TimeEngraverBlockEntity.tick(h.getLevel(),engraver.getBlockPos(),engraver.getBlockState(),engraver);
                h.assertTrue(injector.inventory().getStackInSlot(1).getCount()==3,"Stored energy processes partial injector batch");
                h.assertTrue(engraver.inventory().getStackInSlot(1).getCount()==18,"Stored energy processes partial engraver batch");
                h.assertTrue(injector.energyBuffer().storedFE()<0.001 && engraver.energyBuffer().storedFE()<0.001,"Task costs remain 8M/16M FE at both speeds");
                injector.inventory().setStackInSlot(0,new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get()));
                TimeInjectorBlockEntity.tick(h.getLevel(),injector.getBlockPos(),injector.getBlockState(),injector);
                h.assertTrue(injector.data.get(0)==0 && injector.data.get(3)==2,"Empty local buffer pauses without consuming input");
            }
            h.succeed();
        });
    }
}
