package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.*;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.storage.TimeStorageCellInventory;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.vector.*;
import org.ae2ts.ae2ts.vector.work.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorkTimeGameTests {
    private static TimeTechInterfaceBlock block(int i){return switch(i){case 0->TimeTechInterfaceRegistration.TIME_BLOCK.get();case 1->TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();default->TimeTechInterfaceRegistration.SURPASS_BLOCK.get();};}
    private static long time(TimeTechInterfaceBlockEntity host){long n=0;for(int i=0;i<9;i++)if(host.getReturnInventory().getKey(i)==TimeKey.INSTANCE)n+=host.getReturnInventory().getAmount(i);return n;}
    private static void mode(TimeTechInterfaceBlockEntity host,VectorResourceMode mode){for(int i=0;i<4&&host.vectorConnections().inputMode()!=mode;i++)host.vectorConnections().cycleMode(false);}
    private static void link(TimeTechInterfaceBlockEntity host,BlockEntity target,Direction face){var links=host.vectorConnections();for(var sourceFace:Direction.values()){int port=links.reserve(sourceFace);if(port!=0){if(!links.connect(port,target.getBlockPos(),face))throw new AssertionError("connect");return;}}throw new AssertionError("No free source face");}

    @GameTest(template="empty",timeoutTicks=180)
    public static void sharesModesFacesRemaindersAndLifecycle(GameTestHelper h){
        var hosts=new java.util.ArrayList<TimeTechInterfaceBlockEntity>();
        for(int i=0;i<3;i++){
            h.setBlock(1,1,1+i*2,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1+i*2,block(i));
            hosts.add((TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1+i*2)));
        }
        h.setBlock(5,1,1,Blocks.CHEST);var target=h.getBlockEntity(new BlockPos(5,1,1));
        for(var host:hosts)link(host,target,Direction.UP);
        link(hosts.getFirst(),target,Direction.NORTH);
        h.runAtTickTime(80,()->{
            for(var host:hosts)h.assertTrue(host.getMainNode().isActive(),"Actual three powered collectors");
            // No guessed time for an idle chest: real work is reported explicitly in this arithmetic test.
            h.assertTrue(WorkProgressObservers.before(target)==null,"Unknown target has no guessed work");
            for(int i=0;i<3;i++)WorkTimeCollection.progressed(target,1);
            for(var host:hosts)h.assertTrue(time(host)==500,"Exact remainder rotation: 3 ticks / 3 interfaces, extra face not counted");
            hosts.forEach(host->host.getReturnInventory().clear());
            mode(hosts.get(2),VectorResourceMode.ITEMS);
            WorkTimeCollection.progressed(target,100);
            h.assertTrue(time(hosts.get(0))==25000&&time(hosts.get(1))==25000&&time(hosts.get(2))==0,"100 base ticks divide into 25 B each, items mode excluded");
            mode(hosts.get(1),VectorResourceMode.REJECT);hosts.forEach(host->host.getReturnInventory().clear());
            WorkTimeCollection.progressed(target,100);
            h.assertTrue(time(hosts.get(0))==50000&&time(hosts.get(1))==0,"Rejected collector excluded");
            hosts.forEach(host->host.getReturnInventory().clear());
            for(int i=0;i<9;i++)hosts.getFirst().getReturnInventory().setStack(i,new GenericStack(AEItemKey.of(Items.GOLD_INGOT),Integer.MAX_VALUE));
            WorkTimeCollection.progressed(target,100);
            h.assertTrue(time(hosts.getFirst())==0,"Full return buffer never creates hidden time");
            hosts.getFirst().getReturnInventory().clear();mode(hosts.get(1),VectorResourceMode.BOTH);
            WorkTimeCollection.remove(hosts.getFirst());WorkTimeCollection.progressed(target,100);
            h.assertTrue(time(hosts.get(1))==50000,"Unloaded source unsubscribed");
            hosts.get(1).getReturnInventory().clear();WorkTimeCollection.refresh(hosts.getFirst());
            WorkTimeCollection.progressed(target,100);
            h.assertTrue(time(hosts.getFirst())==25000&&time(hosts.get(1))==25000,"Reload subscription resumes without catchup");
            hosts.forEach(host->host.getReturnInventory().clear());
            hosts.getFirst().vectorConnections().disconnect(1);hosts.getFirst().vectorConnections().disconnect(2);
            WorkTimeCollection.progressed(target,100);
            h.assertTrue(time(hosts.getFirst())==0&&time(hosts.get(1))==50000,"Disconnection immediately changes divisor");
            h.succeed();
        });
    }

    @GameTest(template="empty",timeoutTicks=420)
    public static void realFurnaceWorkIdleFuelAndDrive(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,block(0));h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        h.setBlock(5,1,1,Blocks.FURNACE);
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));mode(host,VectorResourceMode.TIME);
        var furnace=(FurnaceBlockEntity)h.getBlockEntity(new BlockPos(5,1,1));link(host,furnace,Direction.UP);
        h.runAtTickTime(80,()->{
            var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_1K.toStack());
            furnace.setItem(0,new ItemStack(Items.IRON_ORE));
            h.runAfterDelay(5,()->{
                h.assertTrue(time(host)==0,"Waiting for fuel does not produce time");
                furnace.setItem(1,new ItemStack(Items.COAL));
                h.runAfterDelay(220,()->{
                    h.assertTrue(furnace.getItem(2).is(Items.IRON_INGOT),"Actual smelting completed");
                    var inventory=(TimeStorageCellInventory)StorageCells.getCellInventory(drive.getInternalInventory().getStackInSlot(0),null);
                    h.assertTrue(inventory.amountMilliBuckets().longValueExact()+time(host)==100000,"Exactly 200 real furnace ticks => 100 B including final tick");
                    long balance=inventory.amountMilliBuckets().longValueExact()+time(host);
                    h.runAfterDelay(20,()->{h.assertTrue(inventory.amountMilliBuckets().longValueExact()+time(host)==balance,"Lit but idle furnace produces nothing");h.succeed();});
                });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=180)
    public static void onlyInterfacesDispatchAndOnlyTimeCellsStore(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,block(1));h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        h.runAtTickTime(80,()->{
            var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_1K.toStack());
            h.runAfterDelay(10,()->{
                var network=host.getMainNode().getGrid().getStorageService().getInventory();
                h.assertTrue(network.insert(TimeKey.INSTANCE,500,Actionable.MODULATE,IActionSource.empty())==0,"Empty source denied");
                h.assertTrue(network.insert(TimeKey.INSTANCE,500,Actionable.MODULATE,IActionSource.ofMachine(drive))==0,"Other AE machines denied");
                var player=GameTestPlayers.create(h);
                try{h.assertTrue(network.insert(TimeKey.INSTANCE,500,Actionable.MODULATE,IActionSource.ofPlayer(player,host))==0,"Player terminal requests denied even with interface proxy");}
                finally{h.getLevel().getServer().getPlayerList().remove(player);}
                var source=host.timeLogic().source();
                h.assertTrue(network.insert(TimeKey.INSTANCE,500,Actionable.MODULATE,source)==500,"Real interface inserts into drive");
                h.assertTrue(network.extract(TimeKey.INSTANCE,500,Actionable.SIMULATE,IActionSource.empty())==0,"Terminal and buses cannot simulate time extraction");
                h.assertTrue(network.extract(TimeKey.INSTANCE,250,Actionable.MODULATE,source)==250,"Real interface dispatches time");
                var bad=new MEStorage(){
                    public Component getDescription(){return Component.literal("Reject external time store");}
                    public long insert(AEKey key,long amount,Actionable mode,IActionSource source){throw new AssertionError("Time sent to foreign storage");}
                    public void getAvailableStacks(KeyCounter out){}
                };
                var isolated=new appeng.me.storage.NetworkStorage();isolated.mount(0,bad);
                h.assertTrue(isolated.insert(TimeKey.INSTANCE,500,Actionable.MODULATE,source)==0,"Foreign storage not called even for authorized collector");
                h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=320)
    public static void acceleratedEngraverKeepsBaseWorkTotal(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,block(0));
        var pos=new BlockPos(5,1,1);h.setBlock(pos,org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.BLOCK.get());
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));mode(host,VectorResourceMode.TIME);
        var machine=(org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity)h.getBlockEntity(pos);link(host,machine,Direction.UP);
        h.runAtTickTime(80,()->{
            var energy=new net.minecraft.nbt.CompoundTag();energy.putDouble("StoredEnergyFE",16000000);machine.energyBuffer().load(energy);
            for(int i=2;i<6;i++)machine.inventory().setStackInSlot(i,appeng.core.definitions.AEItems.SPEED_CARD.stack());
            machine.inventory().setStackInSlot(0,new ItemStack(Items.GOLD_BLOCK));
            h.runAfterDelay(15,()->{
                h.assertTrue(machine.inventory().getStackInSlot(1).is(appeng.core.definitions.AEItems.LOGIC_PROCESSOR.asItem()),"16x speed actually completed recipe");
                h.assertTrue(time(host)==160*500,"160 base ticks produce 80 B despite only ten accelerated calls");
                long before=time(host);
                h.runAfterDelay(20,()->{h.assertTrue(time(host)==before,"Completed idle machine produces nothing");h.succeed();});
            });
        });
    }
}
