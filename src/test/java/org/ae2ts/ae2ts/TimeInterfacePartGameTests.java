package org.ae2ts.ae2ts;

import appeng.api.AECapabilities;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.core.definitions.*;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.vector.VectorItem;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeInterfacePartGameTests {
    @GameTest(template="empty",timeoutTicks=180)
    public static void defaultPartMenu128ActuallyAcceleratesAndCancels(GameTestHelper h){
        var part=place(h,0);
        h.setBlock(2,2,1,net.minecraft.world.level.block.Blocks.FURNACE);
        var furnace=(net.minecraft.world.level.block.entity.FurnaceBlockEntity)h.getBlockEntity(new BlockPos(2,2,1));
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_256K.toStack());
        h.runAtTickTime(80,()->{
            var inv=part.timeLogic().grid().getStorageService().getInventory();var source=part.timeLogic().source();inv.insert(TimeKey.INSTANCE,100000,Actionable.MODULATE,source);
            var player=GameTestPlayers.create(h);player.setPos(part.getBlockEntity().getBlockPos().getX()+.5,part.getBlockEntity().getBlockPos().getY()+.5,part.getBlockEntity().getBlockPos().getZ()+.5);
            var menu=new TimeTechInterfaceMenu(77,player.getInventory(),part);player.containerMenu=menu;menu.setPartAcceleration(0);
            furnace.setItem(0,new ItemStack(Items.IRON_ORE,64));furnace.setItem(1,new ItemStack(Items.COAL,64));
            org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.tick(furnace,()->net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.serverTick(furnace.getLevel(),furnace.getBlockPos(),furnace.getBlockState(),furnace));
            h.assertTrue(furnace.saveWithoutMetadata(h.getLevel().registryAccess()).getShort("CookTime")==128,"Default input plus actual menu 128x click advances furnace by 128 ticks");
            h.assertTrue(inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,source)==99500,"Exactly 500mB paid, no self collection");
            var saved=new CompoundTag();part.writeToNBT(saved,h.getLevel().registryAccess());part.readFromNBT(saved,h.getLevel().registryAccess());
            h.assertFalse(org.ae2ts.ae2ts.vector.work.WorkTimeCollection.conflict(furnace),"Reloading selected acceleration has no self conflict");
            menu.setPartAcceleration(0);h.assertTrue(part.transfersTime(furnace.getBlockPos(),false)&&!part.transfersTime(furnace.getBlockPos(),true),"Cancel resumes configured collection");
            player.closeContainer();player.getServer().getPlayerList().remove(player);h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void surpassPartInfinitySwitchPersistenceAndScope(GameTestHelper h) {
        var part = place(h,2);
        h.runAtTickTime(80,()->{
            var player = GameTestPlayers.create(h);
            player.setPos(part.getBlockEntity().getBlockPos().getCenter());
            part.openMenu(player,MenuLocators.forPart(part));
            var menu = (TimeTechInterfaceMenu)player.containerMenu;
            h.assertTrue(menu.supportsInfinityMode() && !part.infinityMode(),"Surpass part defaults off");
            var input = part.resourceMode(false); var output = part.resourceMode(true);
            menu.setInfinityMode(true); menu.setInfinityMode(true);
            h.assertTrue(part.infinityMode() && menu.infinityMode,"Target-state action enables and synchronizes idempotently");
            h.assertTrue(part.resourceMode(false)==input && part.resourceMode(true)==output
                    && part.accelerationTier()==0 && part.getReturnInventory().isEmpty()
                    && part.getStorage().isEmpty(),"Switch does not alter IO, acceleration or inventories");
            var saved = new CompoundTag(); part.writeToNBT(saved,h.getLevel().registryAccess());
            menu.setInfinityMode(false);
            h.assertTrue(!part.infinityMode() && !menu.infinityMode,"Can switch off");
            part.readFromNBT(saved,h.getLevel().registryAccess()); menu.broadcastChanges();
            h.assertTrue(part.infinityMode() && menu.infinityMode,"NBT restores and synchronizes enabled state");
            for(boolean packed : new boolean[]{false,true}) {
                if(packed) part.getReturnInventory().setStack(0,new GenericStack(TimeKey.INSTANCE,123456));
                var drops = new java.util.ArrayList<ItemStack>(); part.addPartDrop(drops,true);
                menu.setInfinityMode(false);
                part.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,drops.getFirst().getComponents(),player);
                h.assertTrue(part.infinityMode(),"Dismantled item retains switch with and without packed inventory");
            }
            saved.remove("Ae2tsPartInfinityMode"); part.readFromNBT(saved,h.getLevel().registryAccess());
            h.assertTrue(!part.infinityMode(),"Old saves default off");
            menu.setInfinityMode(true); player.closeContainer(); menu.setInfinityMode(false);
            h.assertTrue(part.infinityMode(),"Closed menu cannot edit switch");
            var cable = PartHelper.getPartHost(h.getLevel(),part.getBlockEntity().getBlockPos());
            for(var item : java.util.List.of(TimeTechInterfaceRegistration.TIME_PART.get(),TimeTechInterfaceRegistration.CATCHUP_PART.get())) {
                var other = cable.addPart(item,item==TimeTechInterfaceRegistration.TIME_PART.get()?Direction.NORTH:Direction.SOUTH,player);
                other.openMenu(player,MenuLocators.forPart(other));
                var otherMenu = (TimeTechInterfaceMenu)player.containerMenu;
                otherMenu.setInfinityMode(true);
                saved.putBoolean("Ae2tsPartInfinityMode",true); other.readFromNBT(saved,h.getLevel().registryAccess());
                h.assertTrue(!otherMenu.supportsInfinityMode() && !other.infinityMode(),"Other parts reject action and forged NBT");
            }
            for(var block : java.util.List.of(TimeTechInterfaceRegistration.TIME_BLOCK.get(),TimeTechInterfaceRegistration.CATCHUP_BLOCK.get(),TimeTechInterfaceRegistration.SURPASS_BLOCK.get())) {
                h.setBlock(4,1,1,block);
                var host = (TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
                host.openMenu(player,MenuLocators.forBlockEntity(host));
                var blockMenu = (TimeTechInterfaceMenu)player.containerMenu;
                blockMenu.setInfinityMode(true); blockMenu.broadcastChanges();
                boolean surpass=block==TimeTechInterfaceRegistration.SURPASS_BLOCK.get();
                h.assertTrue(blockMenu.supportsInfinityMode()==surpass && blockMenu.infinityMode==surpass,"Only surpass block form supports infinity switch");
            }
            player.closeContainer(); player.getServer().getPlayerList().remove(player); h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void timePartAccelerationSettings(GameTestHelper h) { accelerationSettings(h,0); }
    @GameTest(template="empty",timeoutTicks=180)
    public static void catchupPartAccelerationSettings(GameTestHelper h) { accelerationSettings(h,1); }
    @GameTest(template="empty",timeoutTicks=180)
    public static void surpassPartAccelerationSettings(GameTestHelper h) { accelerationSettings(h,2); }
    private static void accelerationSettings(GameTestHelper h,int type) {
        var part=place(h,type);
        h.runAtTickTime(80,()->{
            int mask=new int[]{1,7,15}[type], highest=new int[]{0,2,3}[type];
            h.assertTrue(part.accelerationMask()==mask&&part.accelerationTier()==0,"Part-specific supported tiers and default 128x");
            var player=GameTestPlayers.create(h);player.setPos(part.getBlockEntity().getBlockPos().getCenter());
            part.openMenu(player,MenuLocators.forPart(part));var menu=(TimeTechInterfaceMenu)player.containerMenu;
            mode(part,false,org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS);
            mode(part,true,org.ae2ts.ae2ts.vector.VectorResourceMode.TIME);
            part.getConfig().setStack(0,new GenericStack(TimeKey.INSTANCE,400000));
            mode(part,true,org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT);
            menu.setPartAcceleration(highest);
            h.assertTrue(part.resourceMode(true)==org.ae2ts.ae2ts.vector.VectorResourceMode.TIME,"Multiplier click enables acceleration without output items");
            menu.cycleVectorMode(true);
            h.assertTrue(part.resourceMode(true)==org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH,"Output items does not cancel acceleration");
            menu.setPartAcceleration(highest);
            h.assertTrue(part.resourceMode(true)==org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS,"Second multiplier click cancels acceleration and keeps item output");
            menu.setPartAcceleration(highest);part.getConfig().clear();menu.setPartAcceleration(highest);
            h.assertTrue(part.resourceMode(true)==org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS,"Can disable acceleration with no configured time remaining");
            for(int tier=0;tier<4;tier++) {
                part.getConfig().clear();
                long required=50_000L<<tier;
                // The threshold must sum independent time configuration slots, ignoring non-time resources.
                for(int i=0;i<8;i++)part.getConfig().setStack(i,new GenericStack(TimeKey.INSTANCE,required/8));
                part.getConfig().setStack(0,new GenericStack(TimeKey.INSTANCE,required/8-1));
                part.getConfig().setStack(8,new GenericStack(AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),8_000_000));
                h.assertTrue(part.canAccelerate(tier)==part.supportsAcceleration(tier)&&part.setAccelerationTier(tier)==part.supportsAcceleration(tier),"Configuration amount never gates supported tier");
                part.getConfig().setStack(0,new GenericStack(TimeKey.INSTANCE,required/8));
                boolean supported=(mask&(1<<tier))!=0;
                menu.setPartAcceleration(tier);
                h.assertTrue(part.canAccelerate(tier)==supported,"Unsupported tiers rejected even with sufficient time");
                if(supported)h.assertTrue(part.accelerationTier()==tier&&menu.vectorAccelerationTier==tier,"Menu sets and syncs valid tier");
            }
            part.getConfig().clear();
            for(int i=0;i<8;i++)part.getConfig().setStack(i,new GenericStack(TimeKey.INSTANCE,(50_000L<<highest)/8));
            h.assertTrue(part.setAccelerationTier(highest),"Highest supported tier selected");
            menu.broadcastChanges();
            h.assertTrue(menu.vectorAccelerationMask==mask&&menu.vectorConfiguredTime==(50_000L<<highest),"Configuration and type mask synchronize");
            var saved=new CompoundTag();part.writeToNBT(saved,h.getLevel().registryAccess());
            part.setAccelerationTier(0);part.readFromNBT(saved,h.getLevel().registryAccess());
            h.assertTrue(part.accelerationTier()==highest,"Selected tier persists in NBT");
            var drops=new java.util.ArrayList<ItemStack>();part.addPartDrop(drops,true);
            part.setAccelerationTier(0);part.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,drops.getFirst().getComponents(),player);
            h.assertTrue(part.accelerationTier()==highest,"Selected tier survives dismantle settings");
            part.getConfig().clear();mode(part,true,org.ae2ts.ae2ts.vector.VectorResourceMode.TIME);
            h.assertTrue(part.accelerationTier()==highest&&part.timeAccelerationTier(part.adjacentPort().target())==highest,"Cleared configuration preserves acceleration without downgrading");
            for(int illegal:new int[]{-1,4,Integer.MAX_VALUE,type==0?1:type==1?3:4}) {
                saved.putInt("Ae2tsPartAccelerationTier",illegal);part.readFromNBT(saved,h.getLevel().registryAccess());
                h.assertTrue(part.accelerationTier()==0,"Illegal or unsupported saved tier normalizes to 128x");
            }
            saved.remove("Ae2tsPartAccelerationTier");part.readFromNBT(saved,h.getLevel().registryAccess());
            h.assertTrue(part.accelerationTier()==0,"Old saves default to 128x");
            player.closeContainer();player.getServer().getPlayerList().remove(player);h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void adjacentPart256xRealPayment(GameTestHelper h) { higherAcceleration(h,1); }
    @GameTest(template="empty",timeoutTicks=180)
    public static void adjacentPart512xRealPayment(GameTestHelper h) { higherAcceleration(h,2); }
    @GameTest(template="empty",timeoutTicks=180)
    public static void adjacentPart1024xRealPayment(GameTestHelper h) { higherAcceleration(h,3); }
    private static void higherAcceleration(GameTestHelper h,int tier) {
        var part=place(h,tier==3?2:1);
        h.setBlock(2,2,1,net.minecraft.world.level.block.Blocks.FURNACE);
        var furnace=(net.minecraft.world.level.block.entity.FurnaceBlockEntity)h.getBlockEntity(new BlockPos(2,2,1));
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_256K.toStack());
        h.runAtTickTime(80,()->{
            mode(part,false,org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS);
            mode(part,true,org.ae2ts.ae2ts.vector.VectorResourceMode.TIME);
            long cost=500L<<tier;
            for(int i=0;i<8;i++)part.getConfig().setStack(i,new GenericStack(TimeKey.INSTANCE,cost/8));
            h.assertTrue(part.setAccelerationTier(tier),"Requested tier accepted from total configured time");
            var inv=part.timeLogic().grid().getStorageService().getInventory();
            inv.insert(TimeKey.INSTANCE,2*cost,Actionable.MODULATE,part.timeLogic().source());
            furnace.setItem(0,new ItemStack(Items.IRON_ORE,64));furnace.setItem(1,new ItemStack(Items.COAL,64));
            org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.tick(furnace,()->net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.serverTick(furnace.getLevel(),furnace.getBlockPos(),furnace.getBlockState(),furnace));
            int progress=furnace.getItem(2).getCount()*200+furnace.saveWithoutMetadata(h.getLevel().registryAccess()).getShort("CookTime");
            h.assertTrue(progress==(128<<tier),"Real furnace advances selected multiplier: "+progress);
            h.assertTrue(inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,part.timeLogic().source())==cost,"Exactly one selected-tier payment");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=220)
    public static void creativeTimeAutomaticStockAllSixForms(GameTestHelper h) {
        var part=place(h,0);
        var hosts=new java.util.ArrayList<TimeTechInterfaceHost>();hosts.add(part);
        var cable=PartHelper.getPartHost(h.getLevel(),h.absolutePos(POS));
        hosts.add(cable.addPart(TimeTechInterfaceRegistration.CATCHUP_PART.get(),Direction.NORTH,null));
        hosts.add(cable.addPart(TimeTechInterfaceRegistration.SURPASS_PART.get(),Direction.SOUTH,null));
        var blocks=java.util.List.of(TimeTechInterfaceRegistration.TIME_BLOCK.get(),TimeTechInterfaceRegistration.CATCHUP_BLOCK.get(),TimeTechInterfaceRegistration.SURPASS_BLOCK.get());
        for(int i=0;i<3;i++){h.setBlock(3+i,1,1,blocks.get(i));hosts.add((TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(3+i,1,1)));}
        h.setBlock(6,1,1,AEBlocks.DRIVE.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(6,1,1));
        drive.getInternalInventory().setItemDirect(0,ModItem.CREATIVE_TIME_CELL.toStack());
        h.runAtTickTime(80,()->{
            for(var host:hosts){
                h.assertTrue(host.timeLogic().online(),"Every form online");
                host.getConfig().createMenuWrapper().setItemDirect(0,TimeKey.INSTANCE.wrapForDisplayOrFilter());
                h.assertTrue(host.getConfig().getAmount(0)==1000,"Time display filter requests one full B");
                host.getConfig().createMenuWrapper().setItemDirect(0,TimeKey.INSTANCE.wrapForDisplayOrFilter());
                h.assertTrue(host.getConfig().getAmount(0)==1000,"Dropping the same zero-amount display icon never clears the filter");
            }
            h.runAfterDelay(30,()->{
                for(var host:hosts){
                    h.assertTrue(host.getConfig().getKey(0)==TimeKey.INSTANCE,"Display filter remains actual time key");
                    h.assertTrue(host.getStorage().getAmount(0)==host.getConfig().getAmount(0),"Creative time automatically stocked from display filter: "+host.getMainMenuIcon());
                    host.getConfig().setStack(0,new GenericStack(TimeKey.INSTANCE,1_000_000));
                }
                h.runAfterDelay(30,()->{
                    for(var host:hosts)h.assertTrue(host.getStorage().getAmount(0)==1_000_000,"All forms replenish 1000 B from creative drive");
                    for(var host:hosts){
                        host.getConfig().clear();
                        host.getReturnInventory().setStack(0,new GenericStack(TimeKey.INSTANCE,123_456));
                    }
                    h.runAfterDelay(30,()->{
                        for(var host:hosts){
                            h.assertTrue(host.getStorage().isEmpty(),"Cancelled time stock returns to creative network for all six forms");
                            h.assertTrue(host.getReturnInventory().isEmpty(),"Returned time buffer drains into creative sink for all six forms");
                        }
                        var cell=(org.ae2ts.ae2ts.storage.TimeStorageCellInventory)appeng.api.storage.StorageCells.getCellInventory(drive.getInternalInventory().getStackInSlot(0),null);
                        h.assertTrue(cell.amountMilliBuckets().equals(cell.capacityMilliBuckets()),"Creative balance stays fixed after returns");
                        drive.getInternalInventory().setItemDirect(0,ItemStack.EMPTY);
                        h.runAfterDelay(10,()->{
                            for(var host:hosts)host.getReturnInventory().setStack(0,new GenericStack(TimeKey.INSTANCE,789));
                            h.runAfterDelay(10,()->{
                                for(var host:hosts)h.assertTrue(host.getReturnInventory().getAmount(0)==789,"Unmounted creative cell cannot void returned time");
                                h.succeed();
                            });
                        });
                    });
                });
            });
        });
    }
    private static void mode(TimeTechInterfacePart part, boolean output, org.ae2ts.ae2ts.vector.VectorResourceMode mode) {
        for(int i=0;i<4 && part.resourceMode(output)!=mode;i++) part.cycleMode(output);
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void adjacentDirectionalModesAndMenuPersist(GameTestHelper h) {
        var part=place(h,1);
        h.setBlock(2,2,1,net.minecraft.world.level.block.Blocks.CHEST);
        h.setBlock(2,1,2,net.minecraft.world.level.block.Blocks.CHEST);
        var target=(net.minecraft.world.level.block.entity.ChestBlockEntity)h.getBlockEntity(new BlockPos(2,2,1));
        var other=(net.minecraft.world.level.block.entity.ChestBlockEntity)h.getBlockEntity(new BlockPos(2,1,2));
        mode(part,false,org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT);
        h.runAtTickTime(80,()->{
            target.setItem(0,new ItemStack(Items.IRON_INGOT,7));other.setItem(0,new ItemStack(Items.GOLD_INGOT,9));
            part.transferAdjacent();
            h.assertTrue(target.getItem(0).getCount()==7,"Reject prevents adjacent extraction");
            mode(part,false,org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS);
            h.runAfterDelay(2,()->{
                h.assertTrue(target.getItem(0).isEmpty()&&other.getItem(0).getCount()==9,"Only forward neighbor is extracted");
                h.assertTrue(part.getReturnInventory().getKey(0).equals(AEItemKey.of(Items.IRON_INGOT))&&part.getReturnInventory().getAmount(0)==7,"Actual items reach return buffer");
                var player=GameTestPlayers.create(h);player.setPos(part.getBlockEntity().getBlockPos().getCenter());
                part.openMenu(player,MenuLocators.forPart(part));var menu=(TimeTechInterfaceMenu)player.containerMenu;
                menu.cycleVectorMode(false);menu.cycleVectorMode(true);menu.broadcastChanges();
                h.assertTrue(menu.vectorInputMode==2&&menu.vectorOutputMode==1&&menu.vectorInput&&menu.vectorOutput,"Part IO buttons update independent modes and sync");
                mode(part,false,org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT);
                mode(part,true,org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS);
                var gold=AEItemKey.of(Items.GOLD_INGOT);part.getConfig().setStack(0,new GenericStack(gold,4));part.getStorage().setStack(0,new GenericStack(gold,4));
                var tag=new CompoundTag();part.writeToNBT(tag,h.getLevel().registryAccess());
                part.cycleMode(true);part.readFromNBT(tag,h.getLevel().registryAccess());
                h.assertTrue(part.resourceMode(false)==org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT&&part.resourceMode(true)==org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS,"Both directional modes persist");
                player.closeContainer();player.getServer().getPlayerList().remove(player);
                h.runAfterDelay(12,()->{
                    int goldCount=0;
                    for(int slot=0;slot<target.getContainerSize();slot++)
                        if(target.getItem(slot).is(Items.GOLD_INGOT)) goldCount+=target.getItem(slot).getCount();
                    h.assertTrue(goldCount==4&&part.getStorage().getAmount(0)==0,
                            "Real stocked items output to forward target on ten-tick cycle across rotating slots: target="+goldCount+", stock="+part.getStorage().getAmount(0));h.succeed();
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void adjacentTimeCollectionConflictAccelerationAndRemoval(GameTestHelper h) {
        var part=place(h,0);
        h.setBlock(2,2,1,net.minecraft.world.level.block.Blocks.FURNACE);
        var furnace=(net.minecraft.world.level.block.entity.FurnaceBlockEntity)h.getBlockEntity(new BlockPos(2,2,1));
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_256K.toStack());
        h.runAtTickTime(80,()->{
            var work=org.ae2ts.ae2ts.vector.work.WorkTimeCollection.participants(furnace,false);
            h.assertTrue(work.contains(part),"Adjacent part subscribes without a vector");
            org.ae2ts.ae2ts.vector.work.WorkTimeCollection.progressed(furnace,100);
            h.assertTrue(part.getReturnInventory().getAmount(0)==50_000,"100 base ticks collected as 50 B");part.getReturnInventory().clear();
            mode(part,true,org.ae2ts.ae2ts.vector.VectorResourceMode.TIME);
            org.ae2ts.ae2ts.vector.work.WorkTimeCollection.progressed(furnace,100);
            h.assertTrue(part.getReturnInventory().isEmpty()&&!org.ae2ts.ae2ts.vector.work.WorkTimeCollection.conflict(furnace),"Selected acceleration suspends own collection without minting time");
            mode(part,false,org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS);
            part.getConfig().setStack(0,new GenericStack(TimeKey.INSTANCE,1_000_000));
            var inv=part.timeLogic().grid().getStorageService().getInventory();
            h.assertTrue(inv.insert(TimeKey.INSTANCE,2_000_000,Actionable.MODULATE,part.timeLogic().source())==2_000_000,"Part funds real time cell");
            furnace.setItem(0,new ItemStack(Items.IRON_ORE,64));furnace.setItem(1,new ItemStack(Items.COAL,64));
            org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.tick(furnace,()->net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.serverTick(furnace.getLevel(),furnace.getBlockPos(),furnace.getBlockState(),furnace));
            h.assertTrue(furnace.saveWithoutMetadata(h.getLevel().registryAccess()).getShort("CookTime")==128,"Adjacent time output applies configured 128x acceleration");
            h.assertTrue(inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,part.timeLogic().source())==1_999_500,"Exactly 0.5 B paid once");
            var cable=PartHelper.getPartHost(h.getLevel(),part.getBlockEntity().getBlockPos());cable.removePartFromSide(Direction.UP);
            h.assertTrue(org.ae2ts.ae2ts.vector.work.WorkTimeCollection.participants(furnace,true).isEmpty(),"Removed part no longer accelerates");h.succeed();
        });
    }
    private static final BlockPos POS=new BlockPos(2,1,1);
    @GameTest(template="empty",timeoutTicks=180)
    public static void adjacentUnknownTickerNeedsNoProgressAdapter(GameTestHelper h) {
        var part=place(h,0);var pos=new BlockPos(2,2,1);
        h.setBlock(pos,net.minecraft.world.level.block.Blocks.CHEST);
        var machine=h.getBlockEntity(pos);
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_256K.toStack());
        h.runAtTickTime(80,()->{
            mode(part,false,org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS);
            mode(part,true,org.ae2ts.ae2ts.vector.VectorResourceMode.TIME);
            part.getConfig().setStack(0,new GenericStack(TimeKey.INSTANCE,50_000));
            var inv=part.timeLogic().grid().getStorageService().getInventory();var source=part.timeLogic().source();
            inv.insert(TimeKey.INSTANCE,100_000,Actionable.MODULATE,source);
            h.assertTrue(org.ae2ts.ae2ts.vector.work.WorkProgressObservers.before(machine)==null,"No special observer for adjacent target");
            int[] calls={0};org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.tick(machine,()->calls[0]++);
            h.assertTrue(calls[0]==128&&inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,source)==99_500,"Adjacent part accelerates unknown native ticker with one exact payment");
            var cable=PartHelper.getPartHost(h.getLevel(),part.getBlockEntity().getBlockPos());cable.removePartFromSide(Direction.UP);
            org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.tick(machine,()->calls[0]++);
            h.assertTrue(calls[0]==129,"Removing part immediately ends generic acceleration");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void blockAndPartFormsConvertWithOwnedData(GameTestHelper h){
        var part=place(h,1);
        h.runAtTickTime(80,()->{
            part.getReturnInventory().setStack(0,new GenericStack(TimeKey.INSTANCE,123_456));
            part.getReturnInventory().setStack(1,new GenericStack(AEItemKey.of(Items.IRON_INGOT),Integer.MAX_VALUE));
            part.getStorage().setStack(0,new GenericStack(AEItemKey.of(Items.GOLD_INGOT),321));
            var drops=new java.util.ArrayList<ItemStack>();part.addPartDrop(drops,true);var packed=drops.getFirst();
            for(String kind:new String[]{"time","catchup","surpass"}){
                var partItem=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("ae2ts:me_"+kind+"_interface_part"));
                var blockItem=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("ae2ts:me_"+kind+"_interface"));
                var source=new ItemStack(partItem);source.applyComponents(packed.getComponentsPatch());
                for(String direction:new String[]{"to_block","to_part"}){
                    var recipe=h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("ae2ts:me_"+kind+"_interface_"+direction)).orElseThrow();
                    @SuppressWarnings("unchecked") var crafting=(net.minecraft.world.item.crafting.Recipe<net.minecraft.world.item.crafting.CraftingInput>)recipe.value();
                    var input=net.minecraft.world.item.crafting.CraftingInput.of(2,2,java.util.List.of(ItemStack.EMPTY,source,ItemStack.EMPTY,ItemStack.EMPTY));
                    h.assertTrue(crafting.matches(input,h.getLevel()),"Native-style single ingredient conversion works anywhere in 2x2 grid");
                    var output=crafting.assemble(input,h.getLevel().registryAccess());
                    h.assertTrue(output.is(direction.equals("to_block")?blockItem:partItem)&&output.getCount()==1,"Each tier converts to its corresponding other form");
                    h.assertTrue(output.getComponentsPatch().equals(source.getComponentsPatch()),"Conversion preserves packed resource data and custom components");
                    var extra=net.minecraft.world.item.crafting.CraftingInput.of(2,1,java.util.List.of(source,new ItemStack(Items.DIRT)));
                    h.assertTrue(!crafting.matches(extra,h.getLevel()),"Extra ingredients cannot match shape conversion");
                    source=output;
                }
            }
            var recipe=h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("ae2ts:me_catchup_interface_to_block")).orElseThrow();
            @SuppressWarnings("unchecked") var crafting=(net.minecraft.world.item.crafting.Recipe<net.minecraft.world.item.crafting.CraftingInput>)recipe.value();
            var blockStack=crafting.assemble(net.minecraft.world.item.crafting.CraftingInput.of(1,1,java.util.List.of(packed)),h.getLevel().registryAccess());
            var block=new TimeTechInterfaceBlockEntity(h.absolutePos(new BlockPos(4,1,1)),TimeTechInterfaceRegistration.CATCHUP_BLOCK.get().defaultBlockState());block.setLevel(h.getLevel());
            try{
                block.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,blockStack.getComponents(),null);
                h.assertTrue(block.getReturnInventory().getAmount(0)==123_456&&block.getReturnInventory().getAmount(1)==Integer.MAX_VALUE&&block.timeLogic().ownedItemCount()==321,"Converted block restores every real resource from former part");
            }finally{block.setRemoved();}
            h.succeed();
        });
    }
    private static TimeTechInterfacePart place(GameTestHelper h, int tier) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var level=h.getLevel();var pos=h.absolutePos(POS);
        PartHelper.setPart(level,pos,null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
        var item=switch(tier){case 0->TimeTechInterfaceRegistration.TIME_PART.get();case 1->TimeTechInterfaceRegistration.CATCHUP_PART.get();default->TimeTechInterfaceRegistration.SURPASS_PART.get();};
        var part=PartHelper.setPart(level,pos,Direction.UP,null,item);
        h.assertTrue(part!=null,"Part installs on native glass cable");return part;
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void timePartStockReturnAndMenu(GameTestHelper h){stock(h,0);}
    @GameTest(template="empty",timeoutTicks=180)
    public static void catchupPartStockReturnAndMenu(GameTestHelper h){stock(h,1);}
    @GameTest(template="empty",timeoutTicks=180)
    public static void surpassPartStockReturnAndMenu(GameTestHelper h){stock(h,2);}
    private static void stock(GameTestHelper h,int tier){
        var part=place(h,tier);int limit=2048<<tier;
        h.runAtTickTime(80,()->{
            h.assertTrue(part.getMainNode().isActive(),"Real cable-mounted interface online");
            var iron=AEItemKey.of(Items.IRON_INGOT);
            part.getConfig().setStack(0,new GenericStack(iron,Long.MAX_VALUE));
            h.assertTrue(part.getConfig().getAmount(0)==limit,"Per-tier config cap");
            for (var key : new AEKey[]{AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER), TimeKey.INSTANCE}) {
                int slot=key==TimeKey.INSTANCE?2:1;
                part.getConfig().setStack(slot,new GenericStack(key,Long.MAX_VALUE));
                h.assertTrue(part.getConfig().getAmount(slot)==1000L*limit&&part.getStorage().getMaxAmount(key)==1000L*limit,"Fluid/time B units share exact per-tier capacity");
            }
            h.assertTrue(part.getStorage().insert(0,iron,limit+100,Actionable.MODULATE)==limit,"Per-tier real stock cap");
            var inv=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,part.getBlockEntity().getBlockPos(),Direction.UP);
            h.assertTrue(inv!=null&&inv.getSlots()==18,"Selected face exposes stock plus nine return slots");
            h.assertTrue(inv.insertItem(9,new ItemStack(Items.GOLD_INGOT,7),false).isEmpty(),"External automation inserts into real return row");
            h.assertTrue(inv.extractItem(9,7,false).isEmpty(),"Return row rejects extraction");
            part.returnItemsToNetwork();
            h.assertTrue(part.getReturnInventory().getAmount(0)==7,"Network without storage retains return resources");
            var tag=new CompoundTag();part.writeToNBT(tag,h.getLevel().registryAccess());
            part.getReturnInventory().clear();part.readFromNBT(tag,h.getLevel().registryAccess());
            h.assertTrue(part.getReturnInventory().getAmount(0)==7,"Part NBT restores returns");
            var player=GameTestPlayers.create(h);player.setPos(part.getBlockEntity().getBlockPos().getCenter());
            part.openMenu(player,MenuLocators.forPart(part));
            h.assertTrue(player.containerMenu instanceof TimeTechInterfaceMenu,"Part opens shared custom interface menu");
            var menu=(TimeTechInterfaceMenu)player.containerMenu;
            h.assertTrue(!menu.supportsVector()&&menu.getSlots(TimeTechInterfaceMenu.RETURN).size()==9,"Part has return row and no vector controls");
            menu.setVectorView(true);menu.cycleVectorMode(true);menu.changeVectorPort("1:2:3");menu.disconnectVector(1);
            h.assertTrue(!menu.vectorViewOpen,"Forged vector menu actions rejected");
            menu.toggleUnlimited(0);
            h.assertTrue(part.timeLogic().isUnlimited(0)==(tier>0),"Only catchup/surpass permit unlimited mode");
            menu.openSetAmountMenu(0);
            h.assertTrue(player.containerMenu instanceof appeng.menu.implementations.SetStockAmountMenu,"Native amount submenu opens for part");
            var amount=(appeng.menu.implementations.SetStockAmountMenu)player.containerMenu;
            h.assertTrue(amount.getMaxAmount()==limit,"Amount submenu respects tier");amount.confirm(100);
            h.assertTrue(player.containerMenu instanceof TimeTechInterfaceMenu&&part.getConfig().getAmount(0)==100,"Amount confirm returns to part menu");
            player.closeContainer();player.getServer().getPlayerList().remove(player);h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void partRealFiniteStockingAndUnlimitedItems(GameTestHelper h){
        var part=place(h,1);h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        var cellStack=AEItems.ITEM_CELL_1K.stack();
        var cell=appeng.api.storage.StorageCells.getCellInventory(cellStack,null);
        var iron=AEItemKey.of(Items.IRON_INGOT);
        cell.insert(iron,2000,Actionable.MODULATE,appeng.api.networking.security.IActionSource.empty());
        drive.getInternalInventory().setItemDirect(0,cellStack);
        h.runAtTickTime(80,()->{
            part.getConfig().setStack(0,new GenericStack(iron,100));
            h.runAfterDelay(4,()->{
                h.assertTrue(part.getStorage().getAmount(0)==100,"Real grid ticker automatically stocks exact configured amount");
                var storage=part.getMainNode().getGrid().getStorageService().getInventory();
                h.assertTrue(storage.extract(iron,Long.MAX_VALUE,Actionable.SIMULATE,part.timeLogic().source())==1900,"Finite stock is removed from actual drive balance once");
                part.timeLogic().setUnlimited(0,true);
                h.assertTrue(part.getStorage().extract(0,iron,150,Actionable.MODULATE)==150,"Unlimited mode consumes local stock before network");
                h.assertTrue(storage.extract(iron,Long.MAX_VALUE,Actionable.SIMULATE,part.timeLogic().source())==1850,"Only remaining fifty items are extracted from network");h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void partRealTickerReturnsAndUnlimitedTime(GameTestHelper h){
        var part=place(h,2);h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_1K.toStack());
        h.runAtTickTime(80,()->{
            part.getReturnInventory().setStack(0,new GenericStack(TimeKey.INSTANCE,50_000));
            h.runAfterDelay(3,()->{
                h.assertTrue(part.getReturnInventory().isEmpty(),"Real grid ticker wakes from idle and returns time");
                var grid=part.getMainNode().getGrid();var storage=grid.getStorageService().getInventory();
                h.assertTrue(storage.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,part.timeLogic().source())==50_000,"Part is authorized real time-network machine source");
                part.getConfig().setStack(0,new GenericStack(TimeKey.INSTANCE,1000));part.timeLogic().setUnlimited(0,true);
                h.assertTrue(part.getStorage().extract(0,TimeKey.INSTANCE,10_000,Actionable.SIMULATE)==10_000,"Unlimited time simulation reads real network without consuming");
                h.assertTrue(part.getStorage().extract(0,TimeKey.INSTANCE,10_000,Actionable.MODULATE)==10_000,"Unlimited time part extracts real time");
                h.assertTrue(storage.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,part.timeLogic().source())==40_000,"Finite source balance decreases exactly once");h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void partPackedRemovalRestoresWithoutProjection(GameTestHelper h){
        var part=place(h,1);
        h.runAtTickTime(80,()->{
            part.getReturnInventory().setStack(0,new GenericStack(TimeKey.INSTANCE,123_456));
            part.getReturnInventory().setStack(1,new GenericStack(AEItemKey.of(Items.IRON_INGOT),Integer.MAX_VALUE));
            part.getConfig().setStack(0,new GenericStack(AEItemKey.of(Items.GOLD_INGOT),200));
            part.getStorage().setStack(0,new GenericStack(AEItemKey.of(Items.GOLD_INGOT),321));
            part.timeLogic().setUnlimited(0,true);
            var saved=new CompoundTag();part.writeToNBT(saved,h.getLevel().registryAccess());part.timeLogic().setUnlimited(0,false);
            part.readFromNBT(saved,h.getLevel().registryAccess());h.assertTrue(part.timeLogic().isUnlimited(0),"Unlimited flag persists in part NBT");
            var drops=new java.util.ArrayList<ItemStack>();part.addPartDrop(drops,true);part.addAdditionalDrops(drops,true);
            h.assertTrue(drops.size()==1&&drops.getFirst().is(TimeTechInterfaceRegistration.CATCHUP_PART.get()),"Large/nonitem resources pack in one part item");
            part.clearContent();var host=PartHelper.getPartHost(h.getLevel(),h.absolutePos(POS));host.removePartFromSide(Direction.UP);
            var replacement=host.addPart(TimeTechInterfaceRegistration.CATCHUP_PART.get(),Direction.UP,null);
            replacement.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,drops.getFirst().getComponents(),null);
            h.assertTrue(replacement.getReturnInventory().getAmount(0)==123_456&&replacement.getReturnInventory().getAmount(1)==Integer.MAX_VALUE,"Reinstalled part restores exact mixed-resource returns");
            h.assertTrue(replacement.timeLogic().ownedItemCount()==321,"Only real local stock survives packed dismantle");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void partRejectsVectorAsSourceAndTarget(GameTestHelper h){
        var part=place(h,0);var blockPos=new BlockPos(4,1,1);h.setBlock(blockPos,TimeTechInterfaceRegistration.TIME_BLOCK.get());
        h.runAtTickTime(80,()->{
            var player=GameTestPlayers.create(h);player.setShiftKeyDown(true);var tool=new ItemStack(ModItem.VECTOR.get());
            var pos=h.absolutePos(POS);
            h.assertTrue(VectorItem.use(player,tool,pos,Direction.UP)==net.minecraft.world.InteractionResult.FAIL,"Part cannot create main vector port");
            h.assertTrue(VectorItem.use(player,tool,h.absolutePos(blockPos),Direction.UP)==net.minecraft.world.InteractionResult.CONSUME,"Full block still creates main port");
            h.assertTrue(VectorItem.use(player,tool,pos,Direction.UP)==net.minecraft.world.InteractionResult.CONSUME,"Selecting a part cancels pending source without pairing");
            var source=(TimeTechInterfaceBlockEntity)h.getBlockEntity(blockPos);
            int number=source.vectorConnections().reserve(Direction.UP);
            h.assertTrue(!source.vectorConnections().connect(number,pos,Direction.UP),"Direct server connection cannot bypass part rejection");
            h.assertTrue(source.vectorConnections().ports().stream().noneMatch(org.ae2ts.ae2ts.vector.VectorConnections.Port::connected),"No vector was paired to part");
            player.getServer().getPlayerList().remove(player);h.succeed();
        });
    }
}
