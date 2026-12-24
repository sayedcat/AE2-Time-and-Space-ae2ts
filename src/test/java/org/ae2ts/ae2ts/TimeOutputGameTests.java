package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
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
public final class TimeOutputGameTests {
    @GameTest(template="empty",timeoutTicks=180)
    public static void multiplierToggleStartsAndStopsActualPaidMachineTicks(GameTestHelper h){
        var host=setup(h,2);var links=host.vectorConnections();var inv=cell(h);var machine=furnace(h,1);link(host,machine,Direction.UP);
        // setup provides a legacy time-enabled row; turn it off using the new click.
        h.assertTrue(links.togglePortAcceleration(1,0)&&links.settings(1).output()==VectorResourceMode.REJECT,"Legacy time output toggles off");
        h.runAtTickTime(80,()->{
            var network=host.timeLogic().grid().getStorageService().getInventory();network.insert(TimeKey.INSTANCE,1000000,Actionable.MODULATE,host.timeLogic().source());
            machine.setItem(0,new ItemStack(Items.IRON_ORE,64));machine.setItem(1,new ItemStack(Items.COAL,64));
            long before=inv.amountMilliBuckets().longValueExact();run(machine);h.assertTrue(progress(h,machine)==1&&inv.amountMilliBuckets().longValueExact()==before,"Disabled multiplier runs once and charges nothing");
            links.togglePortAcceleration(1,3);
            long paid=inv.amountMilliBuckets().longValueExact();int progress=progress(h,machine);run(machine);
            h.assertTrue(progress(h,machine)-progress==1024&&paid-inv.amountMilliBuckets().longValueExact()==4000,"Selecting 1024x actually runs paid native ticks");
            links.togglePortAcceleration(1,3);
            long balance=inv.amountMilliBuckets().longValueExact();int start=progress(h,machine);run(machine);h.assertTrue(progress(h,machine)==start+1&&inv.amountMilliBuckets().longValueExact()==balance,"Second click stops acceleration and time withdrawal");h.succeed();
        });
    }
    private static void mode(VectorConnections links, boolean output, VectorResourceMode mode) {
        for (int i=0;i<4 && ((output?links.outputMode():links.inputMode())!=mode
                || mode!=VectorResourceMode.REJECT && (output?!links.outputEnabled():!links.inputEnabled()));i++) links.cycleMode(output);
    }
    private static void link(TimeTechInterfaceBlockEntity host, BlockEntity target, Direction face) {
        var links=host.vectorConnections(); for(var sourceFace:Direction.values()){int port=links.reserve(sourceFace);if(port!=0){links.connect(port,target.getBlockPos(),face);return;}}throw new AssertionError("No free source face");
    }
    private static TimeTechInterfaceBlockEntity setup(GameTestHelper h) {
        return setup(h,0);
    }
    private static TimeTechInterfaceBlockEntity setup(GameTestHelper h,int variant) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,variant==0?TimeTechInterfaceRegistration.TIME_BLOCK.get():variant==1?TimeTechInterfaceRegistration.CATCHUP_BLOCK.get():TimeTechInterfaceRegistration.SURPASS_BLOCK.get());
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        configure(host);
        mode(host.vectorConnections(),false,VectorResourceMode.REJECT);
        mode(host.vectorConnections(),true,VectorResourceMode.TIME);
        return host;
    }
    private static void configure(TimeTechInterfaceBlockEntity host) {
        for(int i=0;i<4;i++){
            var stack=new appeng.api.stacks.GenericStack(TimeKey.INSTANCE,2_000_000);
            host.getConfig().setStack(i,stack);host.getStorage().setStack(i,stack);
        }
    }
    private static TimeStorageCellInventory cell(GameTestHelper h) {
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        var stack=ModItem.TIME_STORAGE_CELL_256K.toStack();
        drive.getInternalInventory().setItemDirect(0,stack);
        return (TimeStorageCellInventory)appeng.api.storage.StorageCells.getCellInventory(drive.getInternalInventory().getStackInSlot(0),null);
    }
    private static FurnaceBlockEntity furnace(GameTestHelper h,int z) {
        var pos=new BlockPos(6,1,z); h.setBlock(pos,Blocks.FURNACE);
        return (FurnaceBlockEntity)h.getBlockEntity(pos);
    }
    private static void run(FurnaceBlockEntity f) {
        WorkTimeAcceleration.tick(f,()->AbstractFurnaceBlockEntity.serverTick(f.getLevel(),f.getBlockPos(),f.getBlockState(),f));
    }
    private static int progress(GameTestHelper h,FurnaceBlockEntity f) {
        return f.getItem(2).getCount()*200+f.saveWithoutMetadata(h.getLevel().registryAccess()).getShort("CookTime");
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void creativeTimePaysAccelerationWithoutDepletion(GameTestHelper h){
        var host=setup(h,2);var links=host.vectorConnections();links.setAccelerationTier(3);
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        drive.getInternalInventory().setItemDirect(0,ModItem.CREATIVE_TIME_CELL.toStack());
        var machine=furnace(h,1);link(host,machine,Direction.UP);
        h.runAtTickTime(80,()->{
            machine.setItem(0,new ItemStack(Items.IRON_ORE,64));machine.setItem(1,new ItemStack(Items.COAL,64));
            var inv=(TimeStorageCellInventory)appeng.api.storage.StorageCells.getCellInventory(drive.getInternalInventory().getStackInSlot(0),null);
            h.runAfterDelay(2,()->{h.assertTrue(progress(h,machine)>=1024&&inv.amountMilliBuckets().equals(inv.capacityMilliBuckets()),"Actual world ticker accelerates without reducing creative time");h.succeed();});
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void fourTiersExactConsumptionIdleShortageAndPersistence(GameTestHelper h) {
        var host=setup(h); var cell=cell(h);
        var suppliers=new java.util.ArrayList<TimeTechInterfaceBlockEntity>();suppliers.add(host);
        for(int i=1;i<4;i++){
            h.setBlock(2,1,1+i,i==3?TimeTechInterfaceRegistration.SURPASS_BLOCK.get():TimeTechInterfaceRegistration.CATCHUP_BLOCK.get());
            var supplier=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1+i));configure(supplier);
            mode(supplier.vectorConnections(),false,VectorResourceMode.REJECT);mode(supplier.vectorConnections(),true,VectorResourceMode.TIME);
            h.assertTrue(supplier.vectorConnections().setAccelerationTier(i),"Allowed interface tier configured");suppliers.add(supplier);
        }
        var machines=new java.util.ArrayList<FurnaceBlockEntity>();
        for(int i=0;i<6;i++){var f=furnace(h,1+i);if(i<5)link(host,f,Direction.UP);else link(suppliers.get(1),f,Direction.UP);machines.add(f);}
        for(int i=1;i<4;i++)link(suppliers.get(i),machines.get(i),Direction.NORTH);
        link(host,machines.getFirst(),Direction.NORTH);
        h.runAtTickTime(80,()->{
            h.assertTrue(host.getMainNode().isActive(),"Real powered network");
            var network=host.timeLogic().grid().getStorageService().getInventory();
            h.assertTrue(network.insert(TimeKey.INSTANCE,30_000_000,Actionable.MODULATE,host.timeLogic().source())==30_000_000,"Real time cell funded");
            for(int tier=0;tier<4;tier++){
                var f=machines.get(tier);f.setItem(0,new ItemStack(Items.IRON_ORE,64));f.setItem(1,new ItemStack(Items.COAL,64));
                long before=cell.amountMilliBuckets().longValueExact();run(f);
                h.assertTrue(progress(h,f)==(128<<tier),"Exact total multiplier tier="+tier+" actual="+progress(h,f));
                h.assertTrue(before-cell.amountMilliBuckets().longValueExact()==(500L<<tier),"0.5/1/2/4 B/t charged once per machine, not per face");
            }
            long before=cell.amountMilliBuckets().longValueExact();run(machines.get(4));
            h.assertTrue(cell.amountMilliBuckets().longValueExact()==before-500,"Idle native ticker still uses the paid acceleration budget");
            network.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,host.timeLogic().source());
            network.insert(TimeKey.INSTANCE,499,Actionable.MODULATE,host.timeLogic().source());
            var f=machines.get(5);f.setItem(0,new ItemStack(Items.IRON_ORE));f.setItem(1,new ItemStack(Items.COAL));run(f);
            h.assertTrue(progress(h,f)==1&&cell.amountMilliBuckets().longValueExact()==499,"Insufficient time leaves ordinary work and exact balance");
            var last=suppliers.getLast();
            var tag=new net.minecraft.nbt.CompoundTag();last.vectorConnections().save(tag);
            var clone=new VectorConnections(last);clone.load(tag);
            h.assertTrue(clone.accelerationTier()==3,"Tier saved");
            var wire=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
            try{last.vectorConnections().write(wire);clone.read(wire);h.assertTrue(clone.accelerationTier()==3&&wire.readableBytes()==0,"Tier network sync");}finally{wire.release();}
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void actualTickerAndCrossInterfaceConflict(GameTestHelper h) {
        var host=setup(h); var cell=cell(h);var f=furnace(h,1);link(host,f,Direction.UP);
        h.setBlock(2,1,2,TimeTechInterfaceRegistration.CATCHUP_BLOCK.get());
        var collector=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,2));
        mode(collector.vectorConnections(),false,VectorResourceMode.TIME);
        h.runAtTickTime(80,()->{
            var network=host.timeLogic().grid().getStorageService().getInventory();
            network.insert(TimeKey.INSTANCE,20_000_000,Actionable.MODULATE,host.timeLogic().source());
            f.setItem(0,new ItemStack(Items.IRON_ORE,64));f.setItem(1,new ItemStack(Items.COAL,64));
            h.runAfterDelay(3,()->{
                h.assertTrue(progress(h,f)>=256&&cell.amountMilliBuckets().longValueExact()<20_000_000,"Actual bound ticker applies acceleration");
                link(collector,f,Direction.NORTH);
                h.assertTrue(WorkTimeCollection.conflict(f),"Different interfaces conflict across faces");
                long balance=cell.amountMilliBuckets().longValueExact();int before=progress(h,f);
                h.runAfterDelay(3,()->{
                    h.assertTrue(progress(h,f)-before==3,"Conflict retains ordinary speed");
                    h.assertTrue(cell.amountMilliBuckets().longValueExact()==balance,"Conflict neither charges nor collects time");
                    for(int i=0;i<9;i++)h.assertTrue(collector.getReturnInventory().getKey(i)!=TimeKey.INSTANCE,"No conflict time in return buffer");
                    collector.vectorConnections().disconnect(1);int resumed=progress(h,f);
                    h.runAfterDelay(2,()->{h.assertTrue(progress(h,f)-resumed>=128,"Disconnect resumes acceleration");h.succeed();});
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void multipleSuppliersChooseOneWithoutProgressRequirement(GameTestHelper h) {
        var host=setup(h);var cell=cell(h);var f=furnace(h,1);link(host,f,Direction.UP);
        h.setBlock(2,1,2,TimeTechInterfaceRegistration.CATCHUP_BLOCK.get());
        var second=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,2));
        configure(second);
        mode(second.vectorConnections(),false,VectorResourceMode.REJECT);mode(second.vectorConnections(),true,VectorResourceMode.TIME);
        second.vectorConnections().setAccelerationTier(2);
        link(second,f,Direction.NORTH);
        var probe=furnace(h,3);link(host,probe,Direction.UP);
        h.runAtTickTime(80,()->{
            var network=host.timeLogic().grid().getStorageService().getInventory();
            network.insert(TimeKey.INSTANCE,20_000_000,Actionable.MODULATE,host.timeLogic().source());
            f.setItem(0,new ItemStack(Items.IRON_ORE,64));f.setItem(1,new ItemStack(Items.COAL,64));run(f);
            h.assertTrue(progress(h,f)==512&&cell.amountMilliBuckets().longValueExact()==19_998_000,"Two output interfaces select 512x, charge 2 B exactly once");
            int[] calls={0};long before=cell.amountMilliBuckets().longValueExact();
            WorkTimeAcceleration.tick(probe,()->{if(calls[0]++==0)WorkTimeCollection.progressed(probe,1);});
            h.assertTrue(calls[0]==128&&cell.amountMilliBuckets().longValueExact()==before-500,"Extra native ticks never require a successful work report");
            h.setBlock(6,1,5,Blocks.CHEST);var unknown=h.getBlockEntity(new BlockPos(6,1,5));link(host,unknown,Direction.UP);
            int[] unknownCalls={0};WorkTimeAcceleration.tick(unknown,()->unknownCalls[0]++);
            h.assertTrue(unknownCalls[0]==128&&cell.amountMilliBuckets().longValueExact()==before-1_000,"Unknown ticker runs and pays without an observer");
            network.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,host.timeLogic().source());
            network.insert(TimeKey.INSTANCE,1_000,Actionable.MODULATE,host.timeLogic().source());
            var shortage=furnace(h,7);link(host,shortage,Direction.UP);link(second,shortage,Direction.NORTH);
            shortage.setItem(0,new ItemStack(Items.IRON_ORE,64));shortage.setItem(1,new ItemStack(Items.COAL));run(shortage);
            h.assertTrue(progress(h,shortage)==1&&cell.amountMilliBuckets().longValueExact()==1_000,"Highest 512x shortage cannot fall back to affordable 128x");
            mode(host.vectorConnections(),false,VectorResourceMode.TIME);
            h.assertTrue(!WorkTimeCollection.conflict(f),"Multiple connections ignore ordinary toolbar mode changes");
            host.vectorConnections().cyclePortMode(1,false); // explicitly enable this target's time input
            h.assertTrue(WorkTimeCollection.conflict(f),"One source input plus other source output is blocked");
            for(int i=0;i<9;i++)host.getReturnInventory().setStack(i,null);
            WorkTimeCollection.progressed(f,100);
            for(int i=0;i<9;i++)h.assertTrue(host.getReturnInventory().getKey(i)!=TimeKey.INSTANCE,"Same-interface time input/output yields no collected time");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void unknownTickerAllTiersNestingAndCollectionIsolation(GameTestHelper h) {
        var host=setup(h,2);var disk=cell(h);
        var targets=new java.util.ArrayList<BlockEntity>();
        for(int i=0;i<4;i++){
            var p=new BlockPos(6,1,1+i);h.setBlock(p,Blocks.CHEST);
            var target=h.getBlockEntity(p);targets.add(target);link(host,target,Direction.UP);
            h.assertTrue(host.vectorConnections().setPortAcceleration(i+1,i),"Configure each generic tier");
        }
        h.runAtTickTime(80,()->{
            var inv=host.timeLogic().grid().getStorageService().getInventory();var source=host.timeLogic().source();
            inv.insert(TimeKey.INSTANCE,5_000_000,Actionable.MODULATE,source);
            for(int tier=0;tier<4;tier++){
                var machine=targets.get(tier);int[] normal={0},extra={0};long before=disk.amountMilliBuckets().longValueExact();
                h.assertTrue(WorkProgressObservers.before(machine)==null,"No progress adapter or recipe required");
                WorkTimeAcceleration.tick(machine,()->normal[0]++,()->{
                    WorkTimeAcceleration.tick(machine,()->extra[0]++);
                    WorkTimeCollection.progressed(machine,100);
                });
                h.assertTrue(normal[0]==1&&extra[0]==(128<<tier)-1,"Exact generic multiplier including nested native calls "+tier);
                h.assertTrue(before-disk.amountMilliBuckets().longValueExact()==(500L<<tier),"One exact payment, no time minted by extra reports");
                WorkTimeAcceleration.tick(machine,()->normal[0]++);
                h.assertTrue(normal[0]==2&&before-disk.amountMilliBuckets().longValueExact()==(500L<<tier),"Same-world-tick invocation never buys another batch");
            }
            // Collection still rejects unknown work, independent of the output mode.
            host.vectorConnections().cyclePortMode(1,true); // time -> items
            host.vectorConnections().cyclePortMode(1,false); // reject -> time
            WorkTimeCollection.refresh(host);
            long before=disk.amountMilliBuckets().longValueExact();int[] calls={0};
            WorkTimeAcceleration.tick(targets.getFirst(),()->calls[0]++);
            h.assertTrue(calls[0]==1&&disk.amountMilliBuckets().longValueExact()==before,"Collection-only target stays at normal speed and mints no guessed time");
            h.assertTrue(host.getReturnInventory().isEmpty(),"Unknown collection has no invented return time");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=200)
    public static void actualHopperWithoutRecipeObserverMovesRealItems(GameTestHelper h) {
        var host=setup(h);var disk=cell(h);var pos=new BlockPos(6,2,1);
        h.setBlock(pos.below(),Blocks.CHEST);h.setBlock(pos,Blocks.HOPPER);
        var hopper=(HopperBlockEntity)h.getBlockEntity(pos);var chest=(ChestBlockEntity)h.getBlockEntity(pos.below());
        link(host,hopper,Direction.UP);
        h.runAtTickTime(80,()->{
            h.assertTrue(WorkProgressObservers.before(hopper)==null,"Real hopper has no recipe progress adapter");
            var inv=host.timeLogic().grid().getStorageService().getInventory();var source=host.timeLogic().source();
            inv.insert(TimeKey.INSTANCE,1_000_000,Actionable.MODULATE,source);
            hopper.setItem(0,new ItemStack(Items.IRON_INGOT,64));
            h.runAfterDelay(2,()->{
                int sent=0,remaining=0;
                for(int i=0;i<chest.getContainerSize();i++)sent+=chest.getItem(i).getCount();
                for(int i=0;i<hopper.getContainerSize();i++)remaining+=hopper.getItem(i).getCount();
                h.assertTrue(sent>=16&&sent+remaining==64,"Actual bound native hopper ticker transfers faster with exact item conservation: "+sent);
                h.assertTrue(disk.amountMilliBuckets().longValueExact()==999_000,"Two real world ticks charge exactly two 128x batches");
                h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void genericReplacementStopsAndRefundsOnlyBeforeExecution(GameTestHelper h) {
        var host=setup(h);var disk=cell(h);var pos=new BlockPos(6,1,1);h.setBlock(pos,Blocks.CHEST);
        var machine=h.getBlockEntity(pos);link(host,machine,Direction.UP);
        h.runAtTickTime(80,()->{
            var inv=host.timeLogic().grid().getStorageService().getInventory();inv.insert(TimeKey.INSTANCE,1_000_000,Actionable.MODULATE,host.timeLogic().source());
            int[] calls={0};WorkTimeAcceleration.tick(machine,()->{},()->{calls[0]++;h.setBlock(pos,Blocks.STONE);});
            h.assertTrue(calls[0]==1&&disk.amountMilliBuckets().longValueExact()==999_500,"Replacement after first extra tick stops immediately and pays once");
            var otherPos=new BlockPos(6,1,3);h.setBlock(otherPos,Blocks.CHEST);var other=h.getBlockEntity(otherPos);link(host,other,Direction.UP);
            WorkTimeAcceleration.tick(other,()->h.setBlock(otherPos,Blocks.STONE),()->{throw new AssertionError("Removed target cannot run extra ticks");});
            h.assertTrue(disk.amountMilliBuckets().longValueExact()==999_500,"Target removed by normal tick never pays");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void configuredSumThresholdAndMenuValidation(GameTestHelper h) {
        var host=setup(h);var links=host.vectorConnections();
        var machine=furnace(h,1);link(host,machine,Direction.UP);
        host.getConfig().clear();
        h.assertTrue(links.setAccelerationTier(0),"No time configuration needed to select 128x");
        host.getConfig().setStack(0,new appeng.api.stacks.GenericStack(TimeKey.INSTANCE,49_999));
        h.assertTrue(links.setAccelerationTier(0),"Finite filter amount does not gate acceleration");
        host.getConfig().setStack(1,new appeng.api.stacks.GenericStack(TimeKey.INSTANCE,1));
        h.assertTrue(links.setAccelerationTier(0)&&links.configuredTime()==50_000,"Multiple time slots add with exact mB");
        host.getConfig().setStack(2,new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(Items.IRON_INGOT),2048));
        h.assertTrue(!links.setAccelerationTier(1),"Non-time configuration excluded");
        configure(host);h.assertTrue(!links.setAccelerationTier(3)&&links.setAccelerationTier(0),"Time interface cannot exceed 128x even with 8000 B configured");
        h.assertTrue(!links.setAccelerationTier(-1)&&!links.setAccelerationTier(4),"Invalid tier rejected");
        h.runAtTickTime(80,()->{
            var player=GameTestPlayers.create(h);
            try{
                player.setPos(host.getBlockPos().getX()+.5,host.getBlockPos().getY()+.5,host.getBlockPos().getZ()+.5);
                host.openMenu(player,appeng.menu.locator.MenuLocators.forBlockEntity(host));
                var menu=(TimeTechInterfaceMenu)player.containerMenu;
                menu.changeVectorPort("1:2:0");h.assertTrue(links.settings(links.get(1)).tier()==0,"Setting outside vector page denied");
                menu.setVectorView(true);menu.changeVectorPort("1:2:1");
                h.assertTrue(links.settings(links.get(1)).tier()==0&&menu.vectorConfiguredTime==8_000_000&&menu.vectorAccelerationMask==1,"Server rejects disallowed tier and syncs mask");
                host.getConfig().clear();menu.changeVectorPort("1:2:3");
                h.assertTrue(links.settings(links.get(1)).tier()==0&&links.canAccelerate(0),"Cleared configuration retains selected supported acceleration");
                menu.broadcastChanges();h.assertTrue(menu.vectorConfiguredTime==0,"Removed time filters synchronize immediately");
                player.closeContainer();h.succeed();
            }finally{h.getLevel().getServer().getPlayerList().remove(player);}
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void perTargetModesTiersPersistenceAndMenu(GameTestHelper h) {
        var host=setup(h,1);var cell=cell(h);var links=host.vectorConnections();
        var a=furnace(h,1);var b=furnace(h,3);link(host,a,Direction.UP);link(host,b,Direction.UP);link(host,b,Direction.NORTH);
        h.assertTrue(links.setPortAcceleration(2,2)&&links.setPortAcceleration(3,1),"Independent target/face tiers");
        h.assertTrue(links.accelerationTier(a.getBlockPos())==0&&links.accelerationTier(b.getBlockPos())==2,"Per-target highest face only");
        h.assertTrue(!links.cyclePortMode(999,true)&&!links.setPortAcceleration(-1,0),"Invalid stable ports rejected");
        var tag=new net.minecraft.nbt.CompoundTag();links.save(tag);var clone=new VectorConnections(host);clone.load(tag);
        h.assertTrue(clone.settings(clone.get(2)).tier()==2&&clone.settings(clone.get(3)).tier()==1,"Per-port NBT roundtrip");
        var wire=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
        try{links.write(wire);clone.read(wire);h.assertTrue(clone.settings(clone.get(2)).tier()==2&&wire.readableBytes()==0,"Per-port sync");}finally{wire.release();}
        h.runAtTickTime(80,()->{
            var network=host.timeLogic().grid().getStorageService().getInventory();
            network.insert(TimeKey.INSTANCE,30_000_000,Actionable.MODULATE,host.timeLogic().source());
            for(var machine:java.util.List.of(a,b)){machine.setItem(0,new ItemStack(Items.IRON_ORE,64));machine.setItem(1,new ItemStack(Items.COAL,64));}
            run(a);run(b);
            h.assertTrue(progress(h,a)==128&&progress(h,b)==512,"Same interface accelerates different targets at different exact rates");
            h.assertTrue(cell.amountMilliBuckets().longValueExact()==29_997_500,"Only 0.5 B plus 2 B, extra face not charged");
            var player=GameTestPlayers.create(h);
            try{
                player.setPos(host.getBlockPos().getX()+.5,host.getBlockPos().getY()+.5,host.getBlockPos().getZ()+.5);
                host.openMenu(player,appeng.menu.locator.MenuLocators.forBlockEntity(host));var menu=(TimeTechInterfaceMenu)player.containerMenu;
                menu.changeVectorPort("1:2:2");h.assertTrue(links.settings(links.get(1)).tier()==0,"Closed page refuses port edit");
                menu.setVectorView(true);menu.changeVectorPort("1:2:2");
                h.assertTrue(links.settings(links.get(1)).tier()==2&&links.settings(links.get(2)).tier()==2,"Only requested port tier changes");
                menu.changeVectorPort("1:0:0"); // reject -> time, conflicts only on A
                h.assertTrue(WorkTimeCollection.conflict(a)&&!WorkTimeCollection.conflict(b),"Work collection conflict follows target's own mode");
                menu.changeVectorPort("1:1:0"); // enable items, preserving time
                h.assertTrue(WorkTimeCollection.conflict(a)&&links.settings(1).output()==VectorResourceMode.BOTH,"Item output switch preserves selected time acceleration");
                menu.changeVectorPort("1:2:2"); // selected multiplier cancels time
                h.assertTrue(!WorkTimeCollection.conflict(a)&&links.transfersTime(a.getBlockPos(),false)
                        &&!links.transfersTime(a.getBlockPos(),true)&&links.transfersTime(b.getBlockPos(),true),"Direction edits scoped to exact target");
                var rows=com.google.gson.JsonParser.parseString(menu.vectorPageData).getAsJsonArray();
                h.assertTrue(rows.get(0).getAsJsonObject().get("tier").getAsInt()==2&&rows.get(1).getAsJsonObject().get("tier").getAsInt()==2,"Actual per-row page settings synchronized");
                menu.changeVectorPort("999:2:3");menu.changeVectorPort("1:2:99");menu.changeVectorPort("1:9:0");menu.changeVectorPort("invalid");
                h.assertTrue(links.settings(links.get(1)).tier()==2,"Malformed/unknown edits ignored");
                links.cycleMode(true);h.assertTrue(links.settings(links.get(2)).output()==VectorResourceMode.TIME,"Explicit row retains settings when defaults change");
                links.disconnect(1);h.assertTrue(links.settings(links.get(1)).tier()==links.accelerationTier(),"Disconnect clears row override");
                player.closeContainer();h.succeed();
            }finally{h.getLevel().getServer().getPlayerList().remove(player);}
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void perTargetActualItemDirections(GameTestHelper h) {
        var host=setup(h);var links=host.vectorConnections();
        h.setBlock(6,1,1,Blocks.CHEST);h.setBlock(6,1,3,Blocks.CHEST);
        var a=(ChestBlockEntity)h.getBlockEntity(new BlockPos(6,1,1));var b=(ChestBlockEntity)h.getBlockEntity(new BlockPos(6,1,3));
        link(host,a,Direction.UP);link(host,b,Direction.UP);
        links.cyclePortMode(1,false);links.cyclePortMode(1,false); // reject -> time -> items
        links.cyclePortMode(1,true);links.cyclePortMode(1,true); // time -> items -> both
        links.cyclePortMode(1,true); // reject
        links.cyclePortMode(2,true); // time -> items
        h.runAtTickTime(80,()->{
            int delay=1+(int)Math.floorMod(-h.getLevel().getGameTime(),10);
            h.runAfterDelay(delay,()->{
                // Advance to an output world tick without letting native AE refill between assertions.
                h.runAfterDelay((int)Math.floorMod(-h.getLevel().getGameTime(),10),()->{
                    a.setItem(0,new ItemStack(Items.IRON_INGOT,7));b.setItem(0,new ItemStack(Items.IRON_INGOT,9));
                    var gold=appeng.api.stacks.AEItemKey.of(Items.GOLD_INGOT);
                    host.getConfig().setStack(4,new appeng.api.stacks.GenericStack(gold,13));host.getStorage().setStack(4,new appeng.api.stacks.GenericStack(gold,13));
                    var saved=new net.minecraft.nbt.CompoundTag();links.save(saved);links.load(saved);
                    links.tick();
                    h.assertTrue(a.getItem(0).isEmpty()&&b.getItem(0).getCount()==9,"Only input-enabled target extracted");
                    h.assertTrue(b.getItem(1).is(Items.GOLD_INGOT)&&b.getItem(1).getCount()==13,"Only output-enabled target receives real stock");
                    h.succeed();
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=120)
    public static void interfaceTierMatrixAndLegacyMigration(GameTestHelper h) {
        int[] masks={1,7,15},starts={0,0,0};
        for(int variant=0;variant<3;variant++){
            var pos=new BlockPos(2,1,1+variant*2);
            h.setBlock(pos,variant==0?TimeTechInterfaceRegistration.TIME_BLOCK.get():variant==1?TimeTechInterfaceRegistration.CATCHUP_BLOCK.get():TimeTechInterfaceRegistration.SURPASS_BLOCK.get());
            var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(pos);configure(host);var links=host.vectorConnections();
            h.assertTrue(links.accelerationMask()==masks[variant]&&links.accelerationTier()==starts[variant],"Interface mask and initial tier");
            h.setBlock(7,1,1+variant*2,Blocks.CHEST);var target=h.getBlockEntity(new BlockPos(7,1,1+variant*2));link(host,target,Direction.UP);
            for(int tier=0;tier<4;tier++){
                boolean allowed=(masks[variant]&(1<<tier))!=0;
                h.assertTrue(links.supportsAcceleration(tier)==allowed&&links.setPortAcceleration(1,tier)==allowed,"Exact per-interface allowed matrix variant="+variant+" tier="+tier);
                var tag=new net.minecraft.nbt.CompoundTag();links.save(tag);var data=tag.getCompound("Ae2tsVector");data.putInt("AccelerationTier",tier);
                data.getList("Ports",10).getCompound(0).getCompound("Settings").putInt("Tier",tier);
                var clone=new VectorConnections(host);clone.load(tag);
                h.assertTrue(clone.accelerationTier()==(allowed?tier:starts[variant])&&clone.settings(clone.get(1)).tier()==(allowed?tier:starts[variant]),"Legacy global and per-port settings normalize to supported start");
                var wire=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
                try{clone.write(wire);var copy=new VectorConnections(host);copy.read(wire);h.assertTrue(copy.settings(copy.get(1)).tier()==clone.settings(clone.get(1)).tier()&&wire.readableBytes()==0,"Compatible tier network roundtrip");}finally{wire.release();}
            }
            host.getConfig().clear();
            for(int tier=0;tier<4;tier++)h.assertTrue(links.canAccelerate(tier)==((masks[variant]&(1<<tier))!=0),"Empty configuration preserves exact interface tier permissions");
        }
        h.succeed();
    }
}
