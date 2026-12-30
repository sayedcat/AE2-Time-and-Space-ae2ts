package org.ae2ts.ae2ts;

import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.vector.VectorResourceMode;
import org.ae2ts.ae2ts.vector.VectorTransfer;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class InterfaceUnlimitedVisibilityGameTests {
    @GameTest(template="empty",timeoutTicks=240) public static void surpassBlockUnlimitedListing(GameTestHelper h){test(h,2,false);}
    @GameTest(template="empty",timeoutTicks=240) public static void catchupBlockUnlimitedListing(GameTestHelper h){test(h,1,false);}
    @GameTest(template="empty",timeoutTicks=240) public static void surpassPartUnlimitedListing(GameTestHelper h){test(h,2,true);}
    @GameTest(template="empty",timeoutTicks=240) public static void catchupPartUnlimitedListing(GameTestHelper h){test(h,1,true);}
    static TimeTechInterfaceHost place(GameTestHelper h,int tier,boolean part) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var pos=new BlockPos(2,1,1);final TimeTechInterfaceHost host;
        if(part){
            PartHelper.setPart(h.getLevel(),h.absolutePos(pos),null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
            host=PartHelper.setPart(h.getLevel(),h.absolutePos(pos),Direction.UP,null,tier==2?TimeTechInterfaceRegistration.SURPASS_PART.get():TimeTechInterfaceRegistration.CATCHUP_PART.get());
        }else{
            h.setBlock(pos,tier==2?TimeTechInterfaceRegistration.SURPASS_BLOCK.get():TimeTechInterfaceRegistration.CATCHUP_BLOCK.get());
            host=(TimeTechInterfaceHost)h.getBlockEntity(pos);
        }
        return host;
    }
    static void mount(TimeTechInterfaceHost host, KeyCounter counts) {
        host.timeLogic().grid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
            public Component getDescription(){return Component.literal("Unlimited visibility source");}
            public void getAvailableStacks(KeyCounter out){out.addAll(counts);}
            public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)counts.add(k,n);return n;}
            public long extract(AEKey k,long n,Actionable a,IActionSource s){long take=Math.min(n,counts.get(k));if(a==Actionable.MODULATE)counts.remove(k,take);return take;}
        }));
    }
    private static void test(GameTestHelper h,int tier,boolean part) {
        var pos=new BlockPos(2,1,1);
        var host=place(h,tier,part);
        h.runAtTickTime(80,()->{
            var keys=new AEKey[]{AEItemKey.of(Items.IRON_INGOT),AEFluidKey.of(Fluids.WATER)};
            var counts=new KeyCounter();for(var key:keys)counts.add(key,9000);
            mount(host,counts);
            for(int i=0;i<keys.length;i++)host.getConfig().setStack(i,new GenericStack(keys[i],7));
            h.runAfterDelay(30,()->{
                var external=h.getLevel().getCapability(AECapabilities.ME_STORAGE,h.absolutePos(pos),part?Direction.UP:Direction.EAST);
                h.assertTrue(external!=null,"Actual exposed ME capability");
                for(var key:keys)h.assertTrue(external.getAvailableStacks().get(key)==7,"Finite listing reports old configured seven");
                for(int i=0;i<keys.length;i++)host.timeLogic().setUnlimited(i,true);
                for(var key:keys){
                    long visible=external.getAvailableStacks().get(key);
                    h.assertTrue(visible==9000,"Unlimited listing must immediately report actual network balance instead of old seven: "+visible);
                    long amount=external.extract(key,Math.min(1000,visible),Actionable.MODULATE,IActionSource.empty());
                    h.assertTrue(amount==1000 && counts.get(key)==8000,"Consumer driven by reported count transfers beyond old finite amount");
                }
                h.setBlock(4,1,1,TimeTechInterfaceRegistration.TIME_BLOCK.get());
                var target=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
                for(var key:keys)counts.add(key,50000);
                VectorTransfer.pushGeneric(host.getStorage(),target.getReturnInventory(),VectorResourceMode.ITEMS);
                h.assertTrue(target.getReturnInventory().getAmount(0)==58000 && target.getReturnInventory().getAmount(1)==58000,
                        "Unlimited vector output is not clamped to physical finite stock capacity");
                for(var key:keys)counts.add(key,8000);
                host.getConfig().setStack(2,new GenericStack(keys[0],3));host.timeLogic().setUnlimited(2,true);
                h.assertTrue(external.getAvailableStacks().get(keys[0])==8000,"Duplicate configured keys do not multiply projected network balance");
                var grid=host.timeLogic().grid();
                grid.getStorageService().addGlobalStorageProvider(m->m.mount(external));
                h.assertTrue(grid.getStorageService().getInventory().getAvailableStacks().get(keys[0])==8000,"Same-network mounted interface cannot duplicate network resources or recurse");
                for(int i=0;i<3;i++)host.timeLogic().setUnlimited(i,false);
                h.assertTrue(external.getAvailableStacks().get(keys[0])==0,"Finite mode restores real local quantity");
                h.succeed();
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=160) public static void catchupBlockBulkOutput(GameTestHelper h){bulk(h,1,false);}
    @GameTest(template="empty",timeoutTicks=160) public static void surpassBlockBulkOutput(GameTestHelper h){bulk(h,2,false);}
    @GameTest(template="empty",timeoutTicks=160) public static void catchupPartBulkOutput(GameTestHelper h){bulk(h,1,true);}
    @GameTest(template="empty",timeoutTicks=160) public static void surpassPartBulkOutput(GameTestHelper h){bulk(h,2,true);}

    private static class BulkSlot extends ItemStackHandler {
        BulkSlot() { super(1); }
        @Override public int getSlotLimit(int slot) { return Integer.MAX_VALUE; }
        @Override protected int getStackLimit(int slot, ItemStack stack) { return getSlotLimit(slot); }
    }

    private static void bulk(GameTestHelper h, int tier, boolean part) {
        var host = place(h, tier, part);
        h.runAtTickTime(80, () -> {
            var iron = AEItemKey.of(Items.IRON_INGOT);
            var counts = new KeyCounter();
            int amount = tier == 1 ? 2_100_000_000 : Integer.MAX_VALUE;
            counts.add(iron, amount - 7);
            mount(host, counts);
            host.getConfig().setStack(0, new GenericStack(iron, 7));
            var stock = host.getStorage();
            stock.setStack(0, new GenericStack(iron, 7));
            host.timeLogic().setUnlimited(0, true);
            var external = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                    host.getBlockEntity().getBlockPos(), part ? Direction.UP : Direction.EAST);
            h.assertTrue(stock.getAmount(0) == amount && external != null
                    && external.extractItem(0, amount, true).getCount() == amount
                    && counts.get(iron) == amount - 7, "Slot 1 and external simulated extraction agree without debit");
            var bulk = new BulkSlot();
            VectorTransfer.pushItems(stock, bulk, VectorResourceMode.ITEMS);
            int received = bulk.getStackInSlot(0).getCount();
            h.assertTrue(received == amount && counts.get(iron) == 0 && stock.getAmount(0) == 0,
                    "One output pass: displayed=" + amount + ", received=" + received + ", network=" + counts.get(iron));

            counts.add(iron, amount);
            var normal = new ItemStackHandler(1);
            normal.setStackInSlot(0, iron.toStack(51));
            VectorTransfer.pushItems(stock, normal, VectorResourceMode.ITEMS);
            VectorTransfer.pushItems(stock, normal, VectorResourceMode.ITEMS);
            h.assertTrue(normal.getStackInSlot(0).getCount() == 64 && counts.get(iron) == amount - 13,
                    "Partial room debits exactly 13 and a full slot takes nothing");
            bulk.setStackInSlot(0, iron.toStack(Integer.MAX_VALUE - 100));
            VectorTransfer.pushItems(stock, bulk, VectorResourceMode.ITEMS);
            h.assertTrue(bulk.getStackInSlot(0).getCount() == Integer.MAX_VALUE && counts.get(iron) == amount - 113,
                    "Partially occupied bulk slot fills to the integer limit without overflow");
            var shortReceiver = new BulkSlot() {
                @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                    if (simulate) return ItemStack.EMPTY;
                    int accepted = Math.min(1000, stack.getCount());
                    super.insertItem(slot, stack.copyWithCount(accepted), false);
                    return stack.copyWithCount(stack.getCount() - accepted);
                }
            };
            VectorTransfer.pushItems(stock, shortReceiver, VectorResourceMode.ITEMS);
            h.assertTrue(shortReceiver.getStackInSlot(0).getCount() == 1000 && stock.getAmount(0) == amount - 1113L,
                    "All rejected units remain available even above finite capacity");
            VectorTransfer.pushItems(stock, new BulkSlot(), VectorResourceMode.ITEMS);
            h.assertTrue(stock.getAmount(0) == 0 && counts.get(iron) == 0, "Restored local overflow can be shipped");
            host.getConfig().setStack(0, new GenericStack(iron, 128));
            stock.setStack(0, new GenericStack(iron, 128));
            var finite = new BulkSlot();
            VectorTransfer.pushItems(stock, finite, VectorResourceMode.ITEMS);
            h.assertTrue(finite.getStackInSlot(0).getCount() == 64 && stock.getAmount(0) == 64,
                    "Editing the configuration restores normal finite output");
            h.succeed();
        });
    }
}
