package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.stacks.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.*;
import net.p3pp3rf1y.sophisticatedstorage.init.*;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedcore.inventory.*;
import net.p3pp3rf1y.sophisticatedcore.upgrades.filter.FilterUpgradeItem;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.vector.*;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class SophisticatedBulkGameTests {
    private static final BlockPos POS=new BlockPos(4,1,4);
    private static StorageBlockEntity barrel(GameTestHelper h,boolean limited) {
        h.setBlock(POS,limited?ModBlocks.LIMITED_NETHERITE_BARREL_1.get():ModBlocks.NETHERITE_BARREL.get());
        return (StorageBlockEntity)h.getBlockEntity(POS);
    }
    private static void seed(StorageBlockEntity barrel,int count){
        var inv=barrel.getStorageWrapper().getInventoryHandler();
        inv.setBaseSlotLimit(Integer.MAX_VALUE);
        inv.setSlotStack(0,new ItemStack(Items.OAK_LOG,count));inv.onContentsChanged(0);
    }
    private static long stored(TimeTechInterfaceBlockEntity host){long sum=0;for(int i=0;i<9;i++)sum+=host.getReturnInventory().getAmount(i);return sum;}
    private static VectorConnections.Port port(GameTestHelper h){return new VectorConnections.Port(1,Direction.UP,h.absolutePos(POS),Direction.UP);}
    @GameTest(template="empty",timeoutTicks=160) public static void catchupVectorFillsBulkBarrel(GameTestHelper h){export(h,1,false);}
    @GameTest(template="empty",timeoutTicks=160) public static void surpassVectorFillsBulkBarrel(GameTestHelper h){export(h,2,false);}
    @GameTest(template="empty",timeoutTicks=160) public static void catchupPartFillsBulkBarrel(GameTestHelper h){export(h,1,true);}
    @GameTest(template="empty",timeoutTicks=160) public static void surpassPartFillsBulkBarrel(GameTestHelper h){export(h,2,true);}
    private static void export(GameTestHelper h, int tier, boolean part) {
        var host = InterfaceUnlimitedVisibilityGameTests.place(h, tier, part);
        var target = part ? new BlockPos(2,2,1) : POS;
        h.setBlock(target, ModBlocks.LIMITED_NETHERITE_BARREL_1.get());
        var barrel = (StorageBlockEntity)h.getBlockEntity(target);
        h.runAtTickTime(80, () -> {
            var inv = barrel.getStorageWrapper().getInventoryHandler();
            inv.setBaseSlotLimit(Integer.MAX_VALUE);
            var key = AEItemKey.of(Items.IRON_INGOT);
            var counts = new KeyCounter();
            int amount = 2_100_000_000;
            counts.add(key, amount);
            InterfaceUnlimitedVisibilityGameTests.mount(host, counts);
            host.getConfig().setStack(0, new GenericStack(key, 7));
            host.timeLogic().setUnlimited(0, true);
            h.assertTrue(host.getStorage().getAmount(0) == amount, "First slot sees the full network balance");
            if (host instanceof TimeTechInterfacePart panel) {
                panel.cycleMode(false);
                panel.cycleOutputItems();
            } else {
                VectorEnergyGameTests.link(h, (TimeTechInterfaceBlockEntity) host, target, true);
            }
            h.succeedWhen(() -> {
                int received = inv.getSlotStack(0).getCount();
                h.assertTrue(received > 0, "Waiting for automatic output");
                long left = counts.get(key);
                barrel.clearContent();
                if (received != amount || left != 0) {
                    h.fail("First automatic output to real barrel received " + received + ", network left " + left);
                }
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=130) public static void screenshotTimeBarrelTransfersMillion(GameTestHelper h){rate(h,0,1_366_528,1_048_576,false);}
    @GameTest(template="empty",timeoutTicks=130) public static void catchupBarrelUsesTenMillion(GameTestHelper h){rate(h,1,20_000_000,10_000_000,false);}
    @GameTest(template="empty",timeoutTicks=130) public static void surpassBarrelDrainsRealIntMaximum(GameTestHelper h){rate(h,2,Integer.MAX_VALUE,Integer.MAX_VALUE,false);}
    @GameTest(template="empty",timeoutTicks=130) public static void limitedNetheriteBarrelSupportsBulk(GameTestHelper h){rate(h,0,1_366_528,1_048_576,true);}
    private static void rate(GameTestHelper h,int tier,int amount,long first,boolean limited){
        var host=VectorEnergyGameTests.host(h,tier);var barrel=barrel(h,limited);
        h.runAtTickTime(8,()->{
            seed(barrel,amount);var inv=barrel.getStorageWrapper().getInventoryHandler();
            var external=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,h.absolutePos(POS),Direction.UP);
            h.assertTrue(external!=null&&external.extractItem(0,Integer.MAX_VALUE,true).getCount()==64,"Outside vector scope native storage remains limited to one stack");
            VectorTransfer.pull(host,port(h),0,VectorResourceMode.ITEMS);
            h.assertTrue(stored(host)==first&&inv.getSlotStack(0).getCount()==amount-first,"Actual native barrel bulk debit and tier cap exact: got="+stored(host)+" source="+inv.getSlotStack(0).getCount());
            VectorTransfer.pull(host,port(h),1,VectorResourceMode.ITEMS);
            h.assertTrue(stored(host)==first,"Same real tick cannot exceed shared limit or duplicate empty barrel");
            h.assertTrue(!VectorBulkExtraction.active()&&external.extractItem(0,Integer.MAX_VALUE,true).getCount()<=64,"Scoped batch override leaves no native extraction change");
            h.runAfterDelay(1,()->{
                VectorTransfer.pull(host,port(h),2,VectorResourceMode.ITEMS);
                h.assertTrue(stored(host)==amount&&inv.getSlotStack(0).isEmpty(),"Next tick drains remaining real barrel content without duplication");h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=130) public static void actualVectorWorldTickerBulkAndDisconnect(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);var barrel=barrel(h,false);
        host.timeLogic().setTransferTenths(false, 10); // Check one tick of input regardless of the default interval.
        h.runAtTickTime(8,()->{
            seed(barrel,1_366_528);int n=VectorEnergyGameTests.link(h,host,POS,false);
            h.runAfterDelay(1,()->{
                h.assertTrue(stored(host)==1_048_576,"Real world vector ticker transfers full million instead of 64");
                host.vectorConnections().disconnect(n);
                h.runAfterDelay(2,()->{
                    h.assertTrue(stored(host)==1_048_576&&barrel.getStorageWrapper().getInventoryHandler().getSlotStack(0).getCount()==317_952,"Disconnect immediately stops batch extraction");barrel.clearContent();h.succeed();
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=130) public static void nativeOutputFilterAndBlockedSlotStillDenyExtraction(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);var barrel=barrel(h,false);
        h.runAtTickTime(8,()->{
            seed(barrel,1_366_528);var wrapper=barrel.getStorageWrapper();var inv=wrapper.getInventoryHandler();
            wrapper.getUpgradeHandler().setStackInSlot(0,ModItems.FILTER_UPGRADE.get().getDefaultInstance());
            var upgrades=wrapper.getUpgradeHandler().getTypeWrappers(FilterUpgradeItem.TYPE);
            var filter=upgrades.getFirst();
            filter.setDirection(net.p3pp3rf1y.sophisticatedcore.upgrades.filter.Direction.OUTPUT);
            filter.getFilterLogic().setAllowList(true);
            filter.getFilterLogic().getFilterHandler().setStackInSlot(0,new ItemStack(Items.DIAMOND));
            wrapper.refreshInventoryForInputOutput();h.getLevel().invalidateCapabilities(h.absolutePos(POS));
            VectorTransfer.pull(host,port(h),0,VectorResourceMode.ITEMS);
            h.assertTrue(stored(host)==0&&inv.getSlotStack(0).getCount()==1_366_528,"Real output filter prevents bulk extraction");
            filter.getFilterLogic().getFilterHandler().setStackInSlot(0,new ItemStack(Items.OAK_LOG));
            wrapper.refreshInventoryForInputOutput();h.getLevel().invalidateCapabilities(h.absolutePos(POS));
            inv.setSlotBlockedPredicate(slot->slot==0,slot->true);
            VectorTransfer.pull(host,port(h),1,VectorResourceMode.ITEMS);
            h.assertTrue(stored(host)==0,"Native blocked slot prevents extraction through batch path");
            inv.setSlotBlockedPredicate(slot->false,slot->false);
            VectorTransfer.pull(host,port(h),2,VectorResourceMode.ITEMS);
            h.assertTrue(stored(host)==1_048_576,"Permitted native filter and unblocked slot restore tiered bulk extraction");barrel.clearContent();h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=130) public static void fullReturnsAndNativeNbtKeepExactSource(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,2);var barrel=barrel(h,false);
        h.runAtTickTime(8,()->{
            seed(barrel,1_366_528);for(int i=0;i<9;i++)host.getReturnInventory().setStack(i,new GenericStack(AEItemKey.of(Items.DIAMOND),Integer.MAX_VALUE));
            VectorTransfer.pull(host,port(h),0,VectorResourceMode.ITEMS);
            h.assertTrue(barrel.getStorageWrapper().getInventoryHandler().getSlotStack(0).getCount()==1_366_528,"Full return slots never debit source barrel");
            var saved=barrel.saveWithFullMetadata(h.getLevel().registryAccess());
            barrel.clearContent(); // test replacement must not spawn thousands of native storage drops
            h.setBlock(POS,Blocks.STONE);var replacement=barrel(h,false);replacement.loadWithComponents(saved,h.getLevel().registryAccess());
            host.getReturnInventory().clear();
            h.runAfterDelay(2,()->{
                h.getLevel().invalidateCapabilities(h.absolutePos(POS));
                int before=replacement.getStorageWrapper().getInventoryHandler().getSlotStack(0).getCount();
                VectorTransfer.pull(host,port(h),0,VectorResourceMode.ITEMS);
                h.assertTrue(stored(host)==1_366_528&&replacement.getStorageWrapper().getInventoryHandler().getSlotStack(0).isEmpty(),"Complete native barrel NBT reload and replacement remain exact: before="+before+" received="+stored(host)+" after="+replacement.getStorageWrapper().getInventoryHandler().getSlotStack(0).getCount());h.succeed();
            });
        });
    }
    @GameTest(template="empty") public static void extractionScopeRestoresOnFailure(GameTestHelper h){
        var source=new net.neoforged.neoforge.items.ItemStackHandler(1){@Override public ItemStack extractItem(int slot,int amount,boolean simulate){throw new IllegalStateException("test");}};
        try{VectorBulkExtraction.extract(source,0,10,true);throw new AssertionError("Expected failure");}catch(IllegalStateException expected){}
        h.assertTrue(!VectorBulkExtraction.active(),"Native failure never leaks bulk override scope");h.succeed();
    }
}
