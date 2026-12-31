package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.StorageCells;
import appeng.api.util.AEColor;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.ae2ts.ae2ts.request.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NetworkRequestGameTests {
    private static NetworkRequestBlockEntity setup(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,NetworkRequestRegistration.BLOCK.get());
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        drive.getInternalInventory().setItemDirect(0,AEItems.ITEM_CELL_4K.stack());
        return (NetworkRequestBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
    }
    @GameTest(template="empty",timeoutTicks=140)
    public static void actualNetworkAdmissionOutputAndCache(GameTestHelper h){
        var be=setup(h);var iron=AEItemKey.of(Items.IRON_INGOT);var gold=AEItemKey.of(Items.GOLD_INGOT);
        be.markers.setItemDirect(0,new ItemStack(Items.IRON_INGOT));be.markers.setItemDirect(1,new ItemStack(Items.IRON_INGOT));
        be.configure(0,2,100);be.configure(1,0,80);
        h.runAtTickTime(60,()->{
            h.assertTrue(be.node.isActive()&&be.node.getNode().hasFlag(appeng.api.networking.GridFlags.REQUIRE_CHANNEL),"Real AE node requires a channel and comes online");
            var storage=(appeng.me.storage.NetworkStorage)be.node.getGrid().getStorageService().getInventory();
            var source=IActionSource.ofMachine((DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1)));
            h.assertTrue(storage.insert(iron,150,Actionable.SIMULATE,source)==150&&NetworkRequestGate.stock(storage,iron)==0&&be.cached(iron)==0,"Admission simulation has no real/cache mutation");
            h.assertTrue(storage.insert(iron,150,Actionable.MODULATE,source)==150&&NetworkRequestGate.stock(storage,iron)==100&&be.cached(iron)==50,"Incoming cap stores 100 and privately buffers 50 exactly once");
            h.assertTrue(storage.extract(iron,30,Actionable.SIMULATE,source)==30&&NetworkRequestGate.stock(storage,iron)==100,"Output simulation checks pre-request stock without mutation");
            h.assertTrue(storage.extract(iron,30,Actionable.MODULATE,source)==30&&NetworkRequestGate.stock(storage,iron)==70,"Qualified output proceeds from current stock");
            h.assertTrue(storage.extract(iron,1,Actionable.SIMULATE,source)==0&&storage.extract(iron,1,Actionable.MODULATE,source)==0,"Machine source cannot extract below output threshold in either mode");
            h.assertTrue(storage.extract(iron,1,Actionable.MODULATE,IActionSource.empty())==0,"Unattributed sources cannot bypass output rules");
            h.assertTrue(storage.insert(gold,8,Actionable.MODULATE,source)==8&&storage.extract(gold,3,Actionable.MODULATE,source)==3,"Unmarked items retain AE behavior");
            for(var face:Direction.values())h.assertTrue(h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,be.getBlockPos(),face)==null,"Private cache has no external inventory on "+face);
            var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());
            var restored=new NetworkRequestBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.loadWithComponents(saved,h.getLevel().registryAccess());
            h.assertTrue(restored.cached(iron)==50&&restored.target(0)==100&&restored.target(1)==80&&restored.key(1).equals(iron),"Cache, markers, rules and thresholds survive NBT reload");
            h.assertTrue(restored.clearRemaining()==be.clearRemaining(),"Cache deadline persists rather than restarting on reload");
            h.runAfterDelay(21,()->{
                h.assertTrue(NetworkRequestGate.stock(storage,iron)==100&&be.cached(iron)==20,"Private cache retries only allowed deficit without exceeding cap or recaching duplicates");
                // Removing the middle block also splits AE's network; inspect the live drive grid after recomputation.
                h.setBlock(3,2,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,Blocks.AIR);
                h.runAfterDelay(10,()->{
                    var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
                    var live=drive.getMainNode().getGrid().getStorageService().getInventory();
                    h.assertTrue(live.extract(iron,90,Actionable.MODULATE,source)==90,"Removing gate releases output restriction on the surviving actual network");h.succeed();
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=120)
    public static void equalAtLeastAndMenuValidation(GameTestHelper h){
        var be=setup(h);var iron=AEItemKey.of(Items.IRON_INGOT);be.markers.setItemDirect(0,new ItemStack(Items.IRON_INGOT));
        h.runAtTickTime(60,()->{
            var storage=(appeng.me.storage.NetworkStorage)be.node.getGrid().getStorageService().getInventory();var source=IActionSource.empty();
            be.configure(0,1,100);
            h.assertTrue(storage.insert(iron,40,Actionable.MODULATE,source)==40&&NetworkRequestGate.stock(storage,iron)==0&&be.cached(iron)==40,"Equal rule waits for enough material without leaking a partial amount");
            h.assertTrue(storage.insert(iron,120,Actionable.MODULATE,source)==120&&NetworkRequestGate.stock(storage,iron)==100&&be.cached(iron)==60,"Equal admits exact deficit and caches remainder");
            be.configure(0,0,200);
            h.assertTrue(storage.insert(iron,50,Actionable.MODULATE,source)==50&&NetworkRequestGate.stock(storage,iron)==100,"At least rejects admission that would remain below target");
            h.assertTrue(storage.insert(iron,100,Actionable.MODULATE,source)==100&&NetworkRequestGate.stock(storage,iron)==200,"At least admits a batch meeting target");
            be.markers.setItemDirect(1,new ItemStack(Items.IRON_INGOT));be.configure(1,1,200);
            h.assertTrue(storage.extract(iron,1,Actionable.MODULATE,source)==1&&storage.extract(iron,1,Actionable.MODULATE,source)==0,"Equal output evaluates each request against fresh inventory");
            be.configure(1,2,199);h.assertTrue(storage.extract(iron,1,Actionable.MODULATE,source)==1,"At most output uses correct mathematical direction");
            be.configure(0,1,1_000_000);
            h.assertTrue(storage.insert(iron,1_000_000,Actionable.MODULATE,source)==1_000_000
                    &&NetworkRequestGate.stock(storage,iron)==198,"Insufficient physical storage cannot partially violate equal admission condition");
            var player=GameTestPlayers.create(h);player.setPos(be.getBlockPos().getCenter());
            h.assertTrue(appeng.menu.MenuOpener.open(NetworkRequestRegistration.MENU.get(),player,appeng.menu.locator.MenuLocators.forBlockEntity(be)),"Native AE menu opens on actual gate");
            var menu=(NetworkRequestMenu)player.containerMenu;menu.configure("0:2:1234");
            h.assertTrue(be.target(0)==1234&&be.rule(0)==NetworkRequestRule.AT_MOST,"Server applies permitted menu rule");
            for(var invalid:java.util.List.of("0:2:-1","0:2:9223372036854775808","64:0:1","0:7:1","garbage","x".repeat(65)))menu.configure(invalid);
            h.assertTrue(be.target(0)==1234&&be.target(1)==199,"Invalid and overflowing UI requests do not alter rules");
            menu.clicked(0,0,net.minecraft.world.inventory.ClickType.PICKUP,player);
            player.closeContainer();menu.configure("0:2:9");h.assertTrue(be.target(0)==1234,"Closed menus cannot configure devices");
            player.getServer().getPlayerList().remove(player);h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=120)
    public static void multipleGatesAndProviderSources(GameTestHelper h){
        var first=setup(h);h.setBlock(2,1,2,NetworkRequestRegistration.BLOCK.get());
        var second=(NetworkRequestBlockEntity)h.getBlockEntity(new BlockPos(2,1,2));
        h.setBlock(1,1,2,AEBlocks.PATTERN_PROVIDER.block());
        var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)h.getBlockEntity(new BlockPos(1,1,2));
        var key=AEItemKey.of(Items.IRON_INGOT);
        first.markers.setItemDirect(0,new ItemStack(Items.IRON_INGOT));second.markers.setItemDirect(0,new ItemStack(Items.IRON_INGOT));
        first.configure(0,2,100);second.configure(0,2,60);
        first.markers.setItemDirect(1,new ItemStack(Items.IRON_INGOT));first.configure(1,0,100);
        h.runAtTickTime(60,()->{
            var storage=(appeng.me.storage.NetworkStorage)first.node.getGrid().getStorageService().getInventory();
            var source=IActionSource.ofMachine(provider);
            h.assertTrue(storage.insert(key,150,Actionable.MODULATE,source)==150&&NetworkRequestGate.stock(storage,key)==60
                    &&first.cached(key)+second.cached(key)==90,"Multiple gates intersect caps and buffer withheld items only once");
            h.assertTrue(storage.extract(key,1,Actionable.SIMULATE,source)==0&&storage.extract(key,1,Actionable.MODULATE,source)==0,
                    "Actual pattern-provider machine source cannot bypass output gate");
            first.configure(0,0,80);
            h.assertTrue(storage.insert(key,20,Actionable.MODULATE,source)==20&&NetworkRequestGate.stock(storage,key)==60,
                    "Conflicting lower/upper rules admit nothing into network");
            var isolated=new appeng.me.storage.NetworkStorage();
            h.assertTrue(isolated.insert(key,20,Actionable.MODULATE,source)==0,"Rules and buffers do not leak to another network");
            h.succeed();
        });
    }
    private static void nextRetry(GameTestHelper h,NetworkRequestBlockEntity be){
        do {
            NetworkRequestBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        } while(be.clearRemaining()%20!=0);
    }

    @GameTest(template="empty",batch="request_retry",timeoutTicks=120)
    public static void retriesPastBlockedRulesAfterReload(GameTestHelper h){
        var be=setup(h);
        h.runAtTickTime(60,()->{
            var storage=(appeng.me.storage.NetworkStorage)be.node.getGrid().getStorageService().getInventory();
            var source=IActionSource.empty();
            for(int i=0;i<32;i++){
                var stack=new ItemStack(Items.PAPER);
                stack.set(DataComponents.CUSTOM_NAME,Component.literal("Blocked "+i));
                be.markers.setItemDirect(i*2,stack);
                be.configure(i*2,NetworkRequestRule.AT_MOST.ordinal(),0);
                h.assertTrue(storage.insert(AEItemKey.of(stack),1,Actionable.MODULATE,source)==1,"Buffer rule "+i);
            }
            var first=be.markers.getStackInSlot(0).copy();
            var diamond=AEItemKey.of(Items.DIAMOND);
            be.markers.setItemDirect(0,new ItemStack(Items.DIAMOND));
            storage.insert(diamond,64,Actionable.MODULATE,source);
            be.markers.setItemDirect(0,first);
            h.assertTrue(be.cacheEntries().size()==33&&be.cached(diamond)==64,"Real admission queued the 33rd key");
            nextRetry(h,be);
            h.assertTrue(be.cached(diamond)==64&&be.cacheEntries().keySet().iterator().next().equals(AEItemKey.of(first)),
                    "First retry respects the 32-key budget and keeps the menu order stable");
            be.loadWithComponents(be.itemData(),h.getLevel().registryAccess());
            nextRetry(h,be);
            h.assertTrue(be.cached(diamond)==0&&NetworkRequestGate.stock(storage,diamond)==64,
                    "Retry resumes at the 33rd key after reload, even with all 32 rules blocked");
            h.assertTrue(be.cacheEntries().size()==32&&be.cacheTotal().intValueExact()==32,"Blocked stock remains private");
            h.succeed();
        });
    }

    @GameTest(template="empty",batch="request_retry",timeoutTicks=120)
    public static void retriesLastSlotOfFullCache(GameTestHelper h){
        var be=setup(h);
        h.runAtTickTime(60,()->{
            // Only item storage is attached. All 255 fluids stay pending.
            for(int i=0;i<255;i++){
                var fluid=new FluidStack(Fluids.WATER,1);
                fluid.set(DataComponents.CUSTOM_NAME,Component.literal("Water "+i));
                be.buffer(AEFluidKey.of(fluid),1,false);
            }
            var diamond=AEItemKey.of(Items.DIAMOND);
            be.buffer(diamond,64,false);
            h.assertTrue(be.cacheEntries().size()==256&&be.buffer(AEItemKey.of(Items.DIRT),1,true)==0,"Full cache");
            for(int i=0;i<7;i++)nextRetry(h,be);
            h.assertTrue(be.cached(diamond)==64,"At most 32 keys per ordinary retry");
            nextRetry(h,be);
            var storage=(appeng.me.storage.NetworkStorage)be.node.getGrid().getStorageService().getInventory();
            h.assertTrue(be.cacheEntries().size()==255&&be.cached(diamond)==0&&NetworkRequestGate.stock(storage,diamond)==64,
                    "The final slot gets a turn on retry eight");
            var gold=AEItemKey.of(Items.GOLD_INGOT);
            be.buffer(gold,8,false);
            var tag=be.itemData();
            tag.putInt("ClearRemaining",21);
            be.loadWithComponents(tag,h.getLevel().registryAccess());
            nextRetry(h,be);
            h.assertTrue(be.clearRemaining()==20&&be.cached(gold)==8&&be.buffer(gold,1,true)==0,
                    "The last second rejects even additions to an existing key");
            nextRetry(h,be);
            h.assertTrue(be.cacheEntries().isEmpty()&&NetworkRequestGate.stock(storage,gold)==8,
                    "The final pass reaches the tail before blocked fluids expire");
            h.succeed();
        });
    }

    @GameTest(template="empty",batch="request_retry",timeoutTicks=120)
    public static void retryBeforeExpiryAndReturnLateExcessToSender(GameTestHelper h){
        var be=setup(h);
        h.runAtTickTime(60,()->{
            var storage=(appeng.me.storage.NetworkStorage)be.node.getGrid().getStorageService().getInventory();
            var iron=AEItemKey.of(Items.IRON_INGOT);
            var gold=AEItemKey.of(Items.GOLD_INGOT);
            be.markers.setItemDirect(0,iron.toStack(1));
            be.markers.setItemDirect(2,gold.toStack(1));
            be.configure(0,NetworkRequestRule.AT_MOST.ordinal(),30);
            be.configure(2,NetworkRequestRule.AT_MOST.ordinal(),3);
            be.buffer(iron,75,false);
            var tag=be.itemData();
            tag.putInt("ClearRemaining",1);
            be.loadWithComponents(tag,h.getLevel().registryAccess());
            h.assertTrue(be.cached(iron)==75,"Loading near expiry does not discard saved stock");
            var source=IActionSource.empty();
            h.assertTrue(storage.insert(gold,10,Actionable.SIMULATE,source)==3&&NetworkRequestGate.stock(storage,gold)==0,
                    "Simulation leaves late excess with the sender");
            h.assertTrue(storage.insert(gold,10,Actionable.MODULATE,source)==3&&be.cached(gold)==0,
                    "Only the amount that can go straight into storage is accepted");
            nextRetry(h,be);
            h.assertTrue(NetworkRequestGate.stock(storage,iron)==30&&NetworkRequestGate.stock(storage,gold)==3,
                    "Final retry still obeys stock caps");
            h.assertTrue(be.cacheEntries().isEmpty()&&be.clearRemaining()==2400&&be.buffer(gold,7,false)==7,
                    "The blocked remainder expires and the next cycle accepts deposits");
            h.succeed();
        });
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void cacheDeletionBoundariesAndNbtItem(GameTestHelper h){
        var be=setup(h);var iron=AEItemKey.of(Items.IRON_INGOT);
        be.buffer(iron,75,false);
        var tag=be.saveWithoutMetadata(h.getLevel().registryAccess());tag.putInt("ClearRemaining",2);
        be.loadWithComponents(tag,h.getLevel().registryAccess());
        NetworkRequestBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(be.cached(iron)==75&&be.clearRemaining()==1,"Cache remains until exact deletion tick");
        NetworkRequestBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(be.cached(iron)==0&&be.clearRemaining()==2400,"Cache deletes at 2400 active loaded game ticks and resets deadline");
        h.assertTrue(be.buffer(iron,Long.MAX_VALUE,false)==Long.MAX_VALUE&&be.buffer(iron,1,false)==0,"Long-capacity buffer returns overflow to sender");
        var restored=new NetworkRequestBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.loadWithComponents(be.itemData(),h.getLevel().registryAccess());
        h.assertTrue(restored.cached(iron)==Long.MAX_VALUE,"Break-item data preserves large private cache without mass drops");
        h.assertTrue(NetworkRequestRule.AT_MOST.incoming(Long.MAX_VALUE-2,Long.MAX_VALUE,100)==2
                &&NetworkRequestRule.AT_LEAST.incoming(0,Long.MAX_VALUE,Long.MAX_VALUE)==Long.MAX_VALUE,"Admission arithmetic does not overflow at long boundary");
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=150)
    public static void multipleRulesGenericCacheAndManualActions(GameTestHelper h){
        var be=setup(h);var iron=AEItemKey.of(Items.IRON_INGOT);var gold=AEItemKey.of(Items.GOLD_INGOT);
        var water=appeng.api.stacks.AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER);
        be.markers.setItemDirect(62,new ItemStack(Items.IRON_INGOT));be.configure(62,2,100);
        be.markers.setItemDirect(63,new ItemStack(Items.IRON_INGOT));be.configure(63,0,90);
        be.markers.setItemDirect(2,new ItemStack(Items.GOLD_INGOT));be.configure(2,2,25);
        be.markers.setItemDirect(4,appeng.api.stacks.GenericStack.wrapInItemStack(water,1));be.configure(4,2,1000);
        h.runAtTickTime(60,()->{
            var storage=(appeng.me.storage.NetworkStorage)be.node.getGrid().getStorageService().getInventory();var source=IActionSource.empty();
            h.assertTrue(storage.insert(iron,150,Actionable.MODULATE,source)==150&&NetworkRequestGate.stock(storage,iron)==100&&be.cached(iron)==50,"32nd incoming rule enforces cap");
            h.assertTrue(storage.extract(iron,20,Actionable.MODULATE,source)==20&&storage.extract(iron,1,Actionable.MODULATE,source)==0,"32nd outgoing rule independently gates extraction");
            h.assertTrue(storage.insert(gold,30,Actionable.MODULATE,source)==30&&NetworkRequestGate.stock(storage,gold)==25&&be.cached(gold)==5,"Second item uses independent incoming rule");
            h.assertTrue(be.admitCache(iron)==50&&be.cached(iron)==0&&NetworkRequestGate.stock(storage,iron)==130,"Manual admission overrides own cap once and inserts real material");
            h.assertTrue(storage.insert(water,1500,Actionable.MODULATE,source)==500&&be.cached(water)==500,"Fluid admission caches only rule-withheld portion; absent physical fluid cell rejects rest");
            h.assertTrue(be.admitCache(water)==0&&be.cached(water)==500,"Insufficient physical capacity preserves unadmitted fluid");
            var saved=be.itemData();var copy=new NetworkRequestBlockEntity(be.getBlockPos(),be.getBlockState());copy.setLevel(h.getLevel());copy.loadWithComponents(saved,h.getLevel().registryAccess());
            h.assertTrue(copy.key(62).equals(iron)&&copy.key(63).equals(iron)&&copy.target(62)==100&&copy.key(4).equals(water)&&copy.cached(water)==500,"64 independent config slots and generic fluid cache survive NBT");
            var legacy=new net.minecraft.nbt.CompoundTag();var oldMarkers=new appeng.util.inv.AppEngInternalInventory(null,2,1);oldMarkers.setItemDirect(0,new ItemStack(Items.GOLD_INGOT));oldMarkers.writeToNBT(legacy,"Markers",h.getLevel().registryAccess());
            legacy.putInt("Rule0",2);legacy.putLong("Target0",77);var oldCache=new net.minecraft.nbt.ListTag();var oldRow=new net.minecraft.nbt.CompoundTag();oldRow.put("Key",gold.toTag(h.getLevel().registryAccess()));oldRow.putLong("Amount",8);oldCache.add(oldRow);legacy.put("Cache",oldCache);
            copy.loadWithComponents(legacy,h.getLevel().registryAccess());h.assertTrue(copy.key(0).equals(gold)&&copy.key(62)==null&&copy.target(0)==77&&copy.cached(gold)==8,"Old two-marker item-only saves migrate without duplication");
            var player=GameTestPlayers.create(h);player.setPos(be.getBlockPos().getCenter());appeng.menu.MenuOpener.open(NetworkRequestRegistration.MENU.get(),player,appeng.menu.locator.MenuLocators.forBlockEntity(be));
            var menu=(NetworkRequestMenu)player.containerMenu;menu.view("1:0");String token=menu.cacheToken(0);
            h.assertTrue(menu.cacheSize==2&&!token.equals("-1"),"Cache menu exposes real resource rows and server-issued actions");
            menu.cacheAction("delete:2147483647");h.assertTrue(be.cached(gold)==5,"Forged cache row cannot delete arbitrary resources");
            menu.cacheAction("delete:"+token);h.assertTrue(be.cached(gold)==0&&be.cached(water)==500,"Delete removes exactly selected resource");
            menu.cacheAction("delete:"+token);h.assertTrue(be.cached(water)==500,"Stale token never acts on shifted row");
            player.closeContainer();menu.cacheAction("delete:"+menu.cacheToken(0));h.assertTrue(be.cached(water)==500,"Closed menu cannot clear cache");
            player.getServer().getPlayerList().remove(player);h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=140)
    public static void feAdmissionAndPrivateCache(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("appflux")){h.succeed();return;}
        FluxChecks.run(h);
    }
    private static final class FluxChecks {
        static void run(GameTestHelper h){
            var be=setup(h);var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
            drive.getInternalInventory().setItemDirect(1,new ItemStack(com.glodblock.github.appflux.common.AFSingletons.FE_CELL_1k));
            var key=com.glodblock.github.appflux.common.me.key.FluxKey.of(com.glodblock.github.appflux.common.me.key.type.EnergyType.FE);
            be.markers.setItemDirect(60,appeng.api.stacks.GenericStack.wrapInItemStack(key,1));be.configure(60,2,10000);
            be.markers.setItemDirect(61,appeng.api.stacks.GenericStack.wrapInItemStack(key,1));be.configure(61,0,9000);
            h.runAtTickTime(60,()->{
                var storage=(appeng.me.storage.NetworkStorage)be.node.getGrid().getStorageService().getInventory();var source=IActionSource.empty();
                h.assertTrue(storage.insert(key,12000,Actionable.SIMULATE,source)==12000&&be.cached(key)==0,"FE simulation does not populate cache");
                h.assertTrue(storage.insert(key,12000,Actionable.MODULATE,source)==12000&&NetworkRequestGate.stock(storage,key)==10000&&be.cached(key)==2000,"Actual FE cell admission respects resource threshold and buffers excess");
                h.assertTrue(storage.extract(key,2000,Actionable.MODULATE,source)==2000&&storage.extract(key,1,Actionable.MODULATE,source)==0,"FE outgoing rule reads real current amount");
                var copy=new NetworkRequestBlockEntity(be.getBlockPos(),be.getBlockState());copy.setLevel(h.getLevel());copy.loadWithComponents(be.itemData(),h.getLevel().registryAccess());
                h.assertTrue(copy.key(60).equals(key)&&copy.cached(key)==2000,"FE key and private cache persist without wrapper item confusion");
                h.assertTrue(be.admitCache(key)==2000&&be.cached(key)==0&&NetworkRequestGate.stock(storage,key)==10000,"Manual FE admission returns actual energy to network");h.succeed();
            });
        }
    }
    @GameTest(template="empty",timeoutTicks=140)
    public static void independentRuleEnableAndPersistence(GameTestHelper h){
        var be=setup(h);var iron=AEItemKey.of(Items.IRON_INGOT);
        be.markers.setItemDirect(0,new ItemStack(Items.IRON_INGOT));be.configure(0,2,100);
        be.markers.setItemDirect(1,new ItemStack(Items.IRON_INGOT));be.configure(1,0,500);
        be.markers.setItemDirect(62,new ItemStack(Items.GOLD_INGOT));be.configure(62,2,0);
        h.runAtTickTime(60,()->{
            var storage=(appeng.me.storage.NetworkStorage)be.node.getGrid().getStorageService().getInventory();var source=IActionSource.empty();
            var player=GameTestPlayers.create(h);player.setPos(be.getBlockPos().getCenter());appeng.menu.MenuOpener.open(NetworkRequestRegistration.MENU.get(),player,appeng.menu.locator.MenuLocators.forBlockEntity(be));
            var menu=(NetworkRequestMenu)player.containerMenu;
            h.assertTrue(menu.enabled(0)&&menu.enabled(1)&&menu.enabled(62),"New and migrated rules start enabled");
            menu.toggle(0);
            h.assertTrue(!be.enabled(0)&&!menu.enabled(0)&&be.enabled(1)&&be.target(0)==100&&be.key(0).equals(iron),"Toggling one rule retains its config and independent output state");
            h.assertTrue(storage.insert(iron,150,Actionable.MODULATE,source)==150&&NetworkRequestGate.stock(storage,iron)==150&&be.cached(iron)==0,"Disabled incoming cap does not intercept or buffer real transfer");
            h.assertTrue(storage.extract(iron,1,Actionable.MODULATE,source)==0,"Outgoing rule remains active while incoming is disabled");
            menu.toggle(1);h.assertTrue(storage.extract(iron,25,Actionable.MODULATE,source)==25,"Disabled output allows actual extraction");
            menu.toggle(0);h.assertTrue(storage.insert(iron,20,Actionable.MODULATE,source)==20&&NetworkRequestGate.stock(storage,iron)==125&&be.cached(iron)==20,"Re-enabled incoming rule resumes original cap");
            menu.toggle(62);menu.toggle(-1);menu.toggle(64);
            var saved=be.itemData();var copy=new NetworkRequestBlockEntity(be.getBlockPos(),be.getBlockState());copy.setLevel(h.getLevel());copy.loadWithComponents(saved,h.getLevel().registryAccess());
            h.assertTrue(copy.enabled(0)&&!copy.enabled(1)&&!copy.enabled(62)&&copy.enabled(63)&&copy.target(0)==100&&copy.cached(iron)==20,"Independent switches survive saved data and break-item roundtrip");
            for(int i=0;i<64;i++)saved.remove("Enabled"+i);copy.loadWithComponents(saved,h.getLevel().registryAccess());
            h.assertTrue(copy.enabled(0)&&copy.enabled(1)&&copy.enabled(62),"Old saves lacking switches preserve all formerly active rules");
            player.closeContainer();menu.toggle(0);h.assertTrue(be.enabled(0),"Closed menu cannot toggle rule");player.getServer().getPlayerList().remove(player);h.succeed();
        });
    }
}
