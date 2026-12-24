package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeCropGameTests {
    private static final BlockPos POS=new BlockPos(3,2,3);
    private static TimeTechInterfaceBlockEntity setup(GameTestHelper h,int type,boolean itemCell) {
        h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_RANDOMTICKING).set(0,h.getLevel().getServer());
        h.setBlock(3,1,3,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(POS,type==0?TimeTechInterfaceRegistration.TIME_BLOCK.get():type==1?TimeTechInterfaceRegistration.CATCHUP_BLOCK.get():TimeTechInterfaceRegistration.SURPASS_BLOCK.get());
        h.setBlock(3,3,3,AEBlocks.DRIVE.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(POS.above());
        drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_256K.toStack());
        if(itemCell)drive.getInternalInventory().setItemDirect(1,appeng.core.definitions.AEItems.ITEM_CELL_64K.stack());
        return (TimeTechInterfaceBlockEntity)h.getBlockEntity(POS);
    }
    private static BlockPos plant(GameTestHelper h,BlockPos pos,Block block) {
        h.setBlock(pos.below(),Blocks.FARMLAND);
        h.setBlock(pos,block);
        return h.absolutePos(pos);
    }
    private static void cycle(GameTestHelper h,Runnable action) {
        int delay=(int)Math.floorMod(-h.getLevel().getGameTime(),10);
        h.runAfterDelay(delay==0?10:delay,action);
    }
    private static long amount(TimeTechInterfaceBlockEntity host,net.minecraft.world.item.Item item) {
        long total=0;var key=AEItemKey.of(item);
        for(int i=0;i<9;i++)if(key.equals(host.getReturnInventory().getKey(i)))total+=host.getReturnInventory().getAmount(i);
        return total;
    }
    private static appeng.api.storage.MEStorage network(TimeTechInterfaceBlockEntity host) {return host.timeLogic().grid().getStorageService().getInventory();}
    private static long balance(TimeTechInterfaceBlockEntity host) {return network(host).extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,host.timeLogic().source());}
    @GameTest(template="empty",timeoutTicks=180)
    public static void wheatPaidBatchFreezesThenShortageResumes(GameTestHelper h) {
        var host=setup(h,0,false);var pos=plant(h,POS.east(),Blocks.WHEAT);
        h.runAtTickTime(80,()->{
            network(host).insert(TimeKey.INSTANCE,30_000,Actionable.MODULATE,host.timeLogic().source());
            cycle(h,()->{
            host.returnItemsToNetwork();host.returnItemsToNetwork();
            h.assertTrue(balance(host)==0,"One 300 B payment, duplicate calls cannot produce twice");
            h.assertTrue(amount(host,Items.WHEAT)==1000&&amount(host,Items.WHEAT_SEEDS)==1000,"Each distinct wheat product exactly 1000; full network retains returns");
            h.assertTrue(TimeCropProduction.frozen(h.getLevel(),pos),"Paid interval freezes crop");
            var state=h.getLevel().getBlockState(pos);
            for(int i=0;i<100;i++)state.randomTick(h.getLevel(),pos,h.getLevel().random);
            h.assertTrue(h.getLevel().getBlockState(pos).equals(state),"Random growth paused during paid interval");
            ((CropBlock)state.getBlock()).growCrops(h.getLevel(),pos,state);
            h.assertTrue(h.getLevel().getBlockState(pos).getValue(CropBlock.AGE)==0,"Bonemeal/direct age growth blocked without replacing crop");
            h.runAfterDelay(10,()->{
                host.returnItemsToNetwork();
                h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),pos),"Unfunded next interval resumes normal growth");
                ((CropBlock)state.getBlock()).growCrops(h.getLevel(),pos,state);
                h.assertTrue(h.getLevel().getBlockState(pos).getValue(CropBlock.AGE)>0,"Real age increases again");
                h.assertTrue(amount(host,Items.WHEAT)==1000&&balance(host)==0,"No unfunded production");h.succeed();
            });
        });});
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void fourDirectionsEachPayAndReturnToRealDrive(GameTestHelper h) {
        var host=setup(h,0,true);
        for(var d:Direction.Plane.HORIZONTAL)plant(h,POS.relative(d),Blocks.WHEAT);
        plant(h,POS.above(3),Blocks.WHEAT);plant(h,POS.offset(1,0,1),Blocks.WHEAT);plant(h,POS.east(2),Blocks.WHEAT);
        h.runAtTickTime(80,()->{
            network(host).insert(TimeKey.INSTANCE,120_000,Actionable.MODULATE,host.timeLogic().source());
            cycle(h,()->{
            host.returnItemsToNetwork();
            h.assertTrue(balance(host)==0,"Four horizontal crops cost 4 times 300 B; balance="+balance(host)+", products="+TimeCropProduction.products(h.getLevel(),h.absolutePos(POS.east()),h.getLevel().getBlockState(h.absolutePos(POS.east()))));
            var source=host.timeLogic().source();
            h.assertTrue(network(host).extract(AEItemKey.of(Items.WHEAT),Long.MAX_VALUE,Actionable.SIMULATE,source)==4000
                    &&network(host).extract(AEItemKey.of(Items.WHEAT_SEEDS),Long.MAX_VALUE,Actionable.SIMULATE,source)==4000,"Real item drive receives both products from four plants; wheat="+network(host).extract(AEItemKey.of(Items.WHEAT),Long.MAX_VALUE,Actionable.SIMULATE,source)+", seeds="+network(host).extract(AEItemKey.of(Items.WHEAT_SEEDS),Long.MAX_VALUE,Actionable.SIMULATE,source)+", buffered="+amount(host,Items.WHEAT)+"/"+amount(host,Items.WHEAT_SEEDS));
            for(var d:Direction.Plane.HORIZONTAL)h.assertTrue(TimeCropProduction.frozen(h.getLevel(),h.absolutePos(POS.relative(d))),"Each paid horizontal crop frozen");
            for(var pos:java.util.List.of(POS.above(3),POS.offset(1,0,1),POS.east(2)))h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),h.absolutePos(pos)),"No vertical, diagonal or two-block range");h.succeed();
        });});
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void rareDropsFullBatchReservationAndSavedReturns(GameTestHelper h) {
        var host=setup(h,0,false);var pos=plant(h,POS.east(),Blocks.POTATOES);
        h.runAtTickTime(80,()->cycle(h,()->{
            var products=TimeCropProduction.products(h.getLevel(),pos,h.getLevel().getBlockState(pos));
            h.assertTrue(products.contains(AEItemKey.of(Items.POTATO))&&products.contains(AEItemKey.of(Items.POISONOUS_POTATO)),"Mature loot enumeration includes rare poisonous potatoes without random omission");
            var buffer=host.getReturnInventory();
            for(int i=0;i<8;i++)buffer.setStack(i,new GenericStack(AEItemKey.of(Items.IRON_INGOT),Integer.MAX_VALUE));
            network(host).insert(TimeKey.INSTANCE,30_000,Actionable.MODULATE,host.timeLogic().source());
            host.returnItemsToNetwork();
            h.assertTrue(balance(host)==30_000&&!TimeCropProduction.frozen(h.getLevel(),pos),"One empty slot cannot reserve both products: no charge or freeze");
            buffer.clear();
            h.runAfterDelay(10,()->{
                host.returnItemsToNetwork();
                h.assertTrue(balance(host)==0&&amount(host,Items.POTATO)==1000&&amount(host,Items.POISONOUS_POTATO)==1000,"Next cycle produces each rare/normal product once");
                var saved=host.saveWithoutMetadata(h.getLevel().registryAccess());buffer.clear();host.loadTag(saved,h.getLevel().registryAccess());
                h.assertTrue(amount(host,Items.POTATO)==1000&&amount(host,Items.POISONOUS_POTATO)==1000,"Pending products persist in actual return NBT");h.succeed();
            });
        }));
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void surpassCropPartialNetworkRetainsAll5MProducts(GameTestHelper h) {
        var host=setup(h,2,true);plant(h,POS.east(),Blocks.WHEAT);
        h.runAtTickTime(80,()->{
            network(host).insert(TimeKey.INSTANCE,1_000_000,Actionable.MODULATE,host.timeLogic().source());
            cycle(h,()->{
                host.returnItemsToNetwork();host.returnItemsToNetwork();
                long stored=0;
                for(var item:new net.minecraft.world.item.Item[]{Items.WHEAT,Items.WHEAT_SEEDS}) {
                    long inNetwork=network(host).extract(AEItemKey.of(item),Long.MAX_VALUE,Actionable.SIMULATE,host.timeLogic().source());
                    stored+=inNetwork;
                    h.assertTrue(inNetwork+amount(host,item)==5_000_000,"Every 5M crop product is either in the real network or retained in returns");
                }
                h.assertTrue(balance(host)==0&&stored>0&&!host.getReturnInventory().isEmpty(),"One 10k B payment, actual partial insertion into full item cell, no second batch");h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void catchupFourCropsPay3000EachAndYield100k(GameTestHelper h) {
        fourCrops(h,1,300_000,100_000);
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void surpassFourCropsPay10kEachAndYield5M(GameTestHelper h) {
        fourCrops(h,2,1_000_000,5_000_000);
    }
    private static void fourCrops(GameTestHelper h,int tier,long cost,int yield) {
        var host=setup(h,tier,false);
        for(var d:Direction.Plane.HORIZONTAL)plant(h,POS.relative(d),Blocks.WHEAT);
        h.runAtTickTime(80,()->{
            network(host).insert(TimeKey.INSTANCE,cost-1,Actionable.MODULATE,host.timeLogic().source());
            cycle(h,()->{
                host.returnItemsToNetwork();
                h.assertTrue(balance(host)==cost-1&&host.getReturnInventory().isEmpty(),"Cannot produce below this interface's production cost");
                network(host).insert(TimeKey.INSTANCE,3*cost+1,Actionable.MODULATE,host.timeLogic().source());
                h.runAfterDelay(10,()->{
                    host.returnItemsToNetwork();host.returnItemsToNetwork();
                    h.assertTrue(balance(host)==0&&amount(host,Items.WHEAT)==4L*yield&&amount(host,Items.WHEAT_SEEDS)==4L*yield,"Four crops pay their per-target cost and each supplies exactly its batch once");
                    for(var d:Direction.Plane.HORIZONTAL)h.assertTrue(TimeCropProduction.frozen(h.getLevel(),h.absolutePos(POS.relative(d))),"Paid crop freezes");
                    var saved=host.saveWithoutMetadata(h.getLevel().registryAccess());host.getReturnInventory().clear();host.loadTag(saved,h.getLevel().registryAccess());
                    h.assertTrue(amount(host,Items.WHEAT)==4L*yield&&amount(host,Items.WHEAT_SEEDS)==4L*yield&&host.packReturnsInItem(),"Large returns persist and use packed dismantle");
                    h.runAfterDelay(10,()->{
                        host.returnItemsToNetwork();
                        for(var d:Direction.Plane.HORIZONTAL)h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),h.absolutePos(POS.relative(d))),"Unfunded crop resumes growth");
                        h.assertTrue(amount(host,Items.WHEAT)==4L*yield,"No unfunded second batch");h.succeed();
                    });
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void catchupCropReturns100kToRealDrive(GameTestHelper h) {
        var host=setup(h,1,true);plant(h,POS.east(),Blocks.WHEAT);
        h.runAtTickTime(80,()->{
            network(host).insert(TimeKey.INSTANCE,300_000,Actionable.MODULATE,host.timeLogic().source());
            cycle(h,()->{
                host.returnItemsToNetwork();
                for(var item:new net.minecraft.world.item.Item[]{Items.WHEAT,Items.WHEAT_SEEDS})h.assertTrue(network(host).extract(AEItemKey.of(item),Long.MAX_VALUE,Actionable.SIMULATE,host.timeLogic().source())==100_000,"Real drive receives exactly 100k of each catchup crop product");
                h.assertTrue(balance(host)==0&&host.getReturnInventory().isEmpty(),"Exactly 3000 B consumed and batch fully returned");h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void creativeSupplyAndOfflineResume(GameTestHelper h) {
        var host=setup(h,0,false);var pos=plant(h,POS.east(),Blocks.WHEAT);
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(POS.above());
        drive.getInternalInventory().setItemDirect(0,Item.ModItem.CREATIVE_TIME_CELL.toStack());
        h.runAtTickTime(80,()->cycle(h,()->{
            h.assertTrue(amount(host,Items.WHEAT)>0&&TimeCropProduction.frozen(h.getLevel(),pos),"Creative time supplies paid crop production");
            h.assertTrue(balance(host)==Long.MAX_VALUE,"Creative balance does not diminish");
            h.setBlock(POS.below(),Blocks.AIR);
            h.setBlock(POS.above(),Blocks.AIR);
            h.runAfterDelay(3,()->{
                h.assertTrue(!host.getMainNode().isActive()&&!TimeCropProduction.frozen(h.getLevel(),pos),"Unpowered interface immediately stops maintaining freeze");
                var state=h.getLevel().getBlockState(pos);
                ((CropBlock)state.getBlock()).growCrops(h.getLevel(),pos,state);
                h.assertTrue(h.getLevel().getBlockState(pos).getValue(CropBlock.AGE)>state.getValue(CropBlock.AGE),"Offline crop grows normally");h.succeed();
            });
        }));
    }
}
