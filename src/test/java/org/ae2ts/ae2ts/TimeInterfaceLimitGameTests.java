package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.SetStockAmountMenu;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeInterfaceLimitGameTests {
    @GameTest(template="empty", timeoutTicks=300) public static void timeLimitsAndUnlimited(GameTestHelper h) { test(h, 0); }
    @GameTest(template="empty", timeoutTicks=300) public static void catchupLimitsAndUnlimited(GameTestHelper h) { test(h, 1); }
    @GameTest(template="empty", timeoutTicks=300) public static void surpassLimitsAndUnlimited(GameTestHelper h) { test(h, 2); }

    private static void test(GameTestHelper h, int variant) {
        int units = 2048 << variant;
        var blocks = new TimeTechInterfaceBlock[]{TimeTechInterfaceRegistration.TIME_BLOCK.get(),
                TimeTechInterfaceRegistration.CATCHUP_BLOCK.get(), TimeTechInterfaceRegistration.SURPASS_BLOCK.get()};
        var pos = new BlockPos(2,1,1);
        h.setBlock(1,1,1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(pos, blocks[variant]);
        h.runAtTickTime(80, () -> {
            var be = (TimeTechInterfaceBlockEntity) h.getBlockEntity(pos);
            var keys = new AEKey[]{AEItemKey.of(Items.DIAMOND), AEFluidKey.of(Fluids.WATER), TimeKey.INSTANCE};
            var counts = new KeyCounter();
            for (var key : keys) counts.add(key, 12L * units * key.getAmountPerUnit());
            var grid = be.getGridNode(Direction.WEST).getGrid();
            var timeStack=Item.ModItem.TIME_STORAGE_CELL_1M.toStack();
            var timeCell=(org.ae2ts.ae2ts.storage.TimeStorageCellInventory)appeng.api.storage.StorageCells.getCellInventory(timeStack,null);
            timeCell.insert(TimeKey.INSTANCE,counts.get(TimeKey.INSTANCE),Actionable.MODULATE,IActionSource.empty());
            var timeWatcher=new appeng.me.storage.DriveWatcher(timeCell,()->{});
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(timeWatcher));
            grid.getStorageService().addGlobalStorageProvider(m -> m.mount(new MEStorage() {
                @Override public Component getDescription() { return Component.literal("Limited real source"); }
                @Override public long insert(AEKey k,long n,Actionable a,IActionSource s) { if(a==Actionable.MODULATE) counts.add(k,n); return n; }
                @Override public long extract(AEKey k,long n,Actionable a,IActionSource s) {
                    long actual=Math.min(Math.max(0,n),counts.get(k));
                    if(a==Actionable.MODULATE) counts.remove(k,actual); return actual;
                }
                @Override public void getAvailableStacks(KeyCounter out) { out.addAll(counts); }
            }));
            for(int i=0;i<3;i++) {
                var key=keys[i]; long cap=(long)units*key.getAmountPerUnit();
                h.assertTrue(be.getConfig().getMaxAmount(key)==cap && be.getStorage().getMaxAmount(key)==cap,"Tier and unit capacity");
                be.getConfig().setStack(i,new GenericStack(key,Long.MAX_VALUE));
                h.assertTrue(be.getConfig().getAmount(i)==cap,"Direct oversized settings clamp on server");
            }
            h.runAfterDelay(35, () -> {
                for(int i=0;i<3;i++) h.assertTrue(be.getStorage().getAmount(i)==(long)units*keys[i].getAmountPerUnit(),"Real finite stock at full cap: "+i);
                var contents = new java.util.ArrayList<net.minecraft.world.item.ItemStack>();
                be.addAdditionalDrops(h.getLevel(),be.getBlockPos(),contents);
                var packedStock=contents.stream().filter(s -> s.is(blocks[variant].asItem())).findFirst().orElseThrow();
                var unpackedStock=new TimeTechInterfaceBlockEntity(be.getBlockPos(),be.getBlockState());
                unpackedStock.setLevel(h.getLevel());
                try {
                    unpackedStock.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,packedStock.getComponents(),null);
                    for(int i=0;i<3;i++) h.assertTrue(unpackedStock.getStorage().getAmount(i)==(long)units*keys[i].getAmountPerUnit(),"Packed dismantling preserves large items/fluid/time exactly");
                } finally { unpackedStock.setRemoved(); }
                var player=GameTestPlayers.create(h);
                player.setPos(be.getBlockPos().getX()+.5,be.getBlockPos().getY()+.5,be.getBlockPos().getZ()+.5);
                try {
                    be.openMenu(player,MenuLocators.forBlockEntity(be));
                    var menu=(TimeTechInterfaceMenu)player.containerMenu;
                    menu.openSetAmountMenu(1);
                    var amount=(SetStockAmountMenu)player.containerMenu;
                    h.assertTrue(amount.getMaxAmount()==units*1000,"Amount submenu uses buckets");
                    amount.confirm(Integer.MAX_VALUE);
                    h.assertTrue(be.getConfig().getAmount(1)==units*1000L,"Submenu cannot bypass cap");
                    menu=(TimeTechInterfaceMenu)player.containerMenu;
                    for(int i=0;i<3;i++) menu.toggleUnlimited(i);
                    if (variant == 0) {
                        h.assertTrue(!menu.supportsUnlimited() && menu.unlimitedBits == 0,
                                "Time interface rejects unlimited menu actions");
                        for (int i=0;i<3;i++) {
                            be.timeLogic().setUnlimited(i,true);
                            h.assertTrue(!be.timeLogic().isUnlimited(i),"Time interface rejects direct unlimited enable");
                        }
                        var legacy=be.saveWithFullMetadata(h.getLevel().registryAccess());
                        legacy.putInt("Ae2tsUnlimitedSlots",7);
                        var restoredTime=new TimeTechInterfaceBlockEntity(be.getBlockPos(),be.getBlockState());
                        restoredTime.setLevel(h.getLevel());
                        try {
                            restoredTime.loadWithComponents(legacy,h.getLevel().registryAccess());
                            h.assertTrue(restoredTime.timeLogic().unlimitedBits()==0,"Old time interface unlimited flags are cleared");
                            for(int i=0;i<3;i++) h.assertTrue(restoredTime.getStorage().getAmount(i)==(long)units*keys[i].getAmountPerUnit(),
                                    "Removing legacy mode preserves owned resources");
                        } finally { restoredTime.setRemoved(); }
                        long before=counts.get(keys[0]);
                        h.assertTrue(be.getAutomationInventory().extract(0,keys[0],units*3L,Actionable.MODULATE)==units
                                        && counts.get(keys[0])==before,"Time interface stays within real finite local stock");
                        h.succeed();
                        return;
                    }
                    h.assertTrue(menu.supportsUnlimited(),"Catchup and surpass support unlimited mode");
                    h.assertTrue(menu.unlimitedBits==7,"All three flags synced");
                    long before=counts.get(keys[0]);
                    long removed=be.getAutomationInventory().extract(0,keys[0],units*3L,Actionable.MODULATE);
                    h.assertTrue(removed==units*3L && counts.get(keys[0])==before-units*2L,"Unlimited automation exceeds finite cap and consumes exact real stock");
                    before=counts.get(keys[0]);
                    var stockSlot=menu.getSlots(SlotSemantics.STORAGE).getFirst();
                    menu.clicked(stockSlot.index,0,ClickType.PICKUP,player);
                    h.assertTrue(menu.getCarried().is(Items.DIAMOND) && menu.getCarried().getCount()==64 && counts.get(keys[0])==before-64,"Wrapped unlimited stock gives actual items");
                    menu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
                    menu.quickMoveStack(player,stockSlot.index);
                    h.assertTrue(player.getInventory().countItem(Items.DIAMOND)==64,"Unlimited shift click works");
                    before=counts.get(keys[0]);
                    player.getInventory().setItem(1,net.minecraft.world.item.ItemStack.EMPTY);
                    menu.clicked(stockSlot.index,1,ClickType.SWAP,player);
                    h.assertTrue(player.getInventory().getItem(1).getCount()==64 && counts.get(keys[0])==before-64,"Hotbar swap consumes actual network items");
                    before=counts.get(keys[0]);
                    var wrapper=((appeng.menu.slot.AppEngSlot)stockSlot).getInventory();
                    h.assertTrue(wrapper.extractItem(0,1,true).getCount()==1 && counts.get(keys[0])==before,"Menu wrapper simulates real item, not wrapped placeholder");
                    h.assertTrue(wrapper.extractItem(0,1,false).is(Items.DIAMOND) && counts.get(keys[0])==before-1,"Menu wrapper extracts a real item");
                    for(int i=1;i<3;i++) {
                        var key=keys[i]; long cap=(long)units*1000;
                        before=key==TimeKey.INSTANCE?timeCell.amountMilliBuckets().longValueExact():counts.get(key);
                        h.assertTrue(be.getStorage().extract(i,key,cap*3,Actionable.SIMULATE)==cap*3 && (key==TimeKey.INSTANCE?timeCell.amountMilliBuckets().longValueExact():counts.get(key))==before,"Simulation consumes nothing");
                        h.assertTrue(be.getStorage().extract(i,key,cap*3,Actionable.MODULATE)==cap*3 && (key==TimeKey.INSTANCE?timeCell.amountMilliBuckets().longValueExact():counts.get(key))==before-cap*2,"Unlimited fluid/time consume real resources");
                    }
                    var saved=be.saveWithFullMetadata(h.getLevel().registryAccess());
                    var restored=new TimeTechInterfaceBlockEntity(be.getBlockPos(),be.getBlockState());
                    restored.setLevel(h.getLevel());
                    try {
                        restored.loadWithComponents(saved,h.getLevel().registryAccess());
                        h.assertTrue(restored.timeLogic().unlimitedBits()==7,"Unlimited modes persist");
                        h.assertTrue(restored.getStorage().getAmount(0)==0,"Virtual contents are not persisted or available offline");
                        var drops=new java.util.ArrayList<net.minecraft.world.item.ItemStack>();
                        restored.addAdditionalDrops(h.getLevel(),restored.getBlockPos(),drops);
                        h.assertTrue(drops.isEmpty(),"Virtual network contents do not become drops");
                    } finally { restored.setRemoved(); }
                    for(int i=0;i<3;i++) {
                        var key=keys[i]; counts.remove(key,counts.get(key));
                        if(key==TimeKey.INSTANCE)timeCell.extract(key,Long.MAX_VALUE,Actionable.MODULATE,IActionSource.empty());
                        h.assertTrue(be.getStorage().extract(i,key,1000,Actionable.MODULATE)==0,"Empty network never creates materials");
                        menu.toggleUnlimited(i);
                    }
                    h.assertTrue(be.timeLogic().unlimitedBits()==0,"Toggle back restores finite modes");
                    menu.toggleUnlimited(0);
                    be.getConfig().setStack(0,null);
                    h.assertTrue(!be.timeLogic().isUnlimited(0),"Clearing filter resets unlimited mode");
                    menu.toggleUnlimited(-1); menu.toggleUnlimited(99); menu.toggleUnlimited(0);
                    h.assertTrue(be.timeLogic().unlimitedBits()==0,"Invalid and empty slots cannot enable unlimited mode");
                    menu.toggleUnlimited(1);
                    be.getConfig().clear();
                    h.assertTrue(be.timeLogic().unlimitedBits()==0,"Clearing all configuration clears modes");
                    var vanilla = new appeng.blockentity.misc.InterfaceBlockEntity(appeng.core.definitions.AEBlockEntities.INTERFACE.get(),be.getBlockPos(),AEBlocks.INTERFACE.block().defaultBlockState());
                    try { h.assertTrue(vanilla.getConfig().getMaxAmount(keys[0])==64,"Vanilla interface capacity unchanged"); }
                    finally { vanilla.setRemoved(); }
                    h.succeed();
                } finally { player.closeContainer(); h.getLevel().getServer().getPlayerList().remove(player); }
            });
        });
    }
}
