package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.vector.VectorResourceMode;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class InfinityOreGameTests {
    private static final BlockPos POS = new BlockPos(2,3,2);
    private static TimeTechInterfacePart setup(GameTestHelper h, boolean creative) {
        h.setBlock(1,3,2,AEBlocks.CREATIVE_ENERGY_CELL.block());
        PartHelper.setPart(h.getLevel(),h.absolutePos(POS),null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
        var part = PartHelper.setPart(h.getLevel(),h.absolutePos(POS),Direction.DOWN,null,TimeTechInterfaceRegistration.SURPASS_PART.get());
        fillColumn(h,part);
        for(boolean output : new boolean[]{false,true})
            while(part.resourceMode(output)!=VectorResourceMode.REJECT) part.cycleMode(output);
        h.setBlock(3,3,2,AEBlocks.DRIVE.block());
        drive(h).getInternalInventory().setItemDirect(0,creative ? ModItem.CREATIVE_TIME_CELL.toStack() : ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack());
        return part;
    }
    private static void fillColumn(GameTestHelper h, TimeTechInterfacePart part) {
        var target = part.adjacentPort().target();
        for(int y=target.getY();y>=h.getLevel().getMinBuildHeight();y--)
            h.getLevel().setBlock(new BlockPos(target.getX(),y,target.getZ()),Blocks.STONE.defaultBlockState(),2);
    }
    private static appeng.blockentity.storage.DriveBlockEntity drive(GameTestHelper h) {
        return (appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,3,2));
    }
    private static MEStorage network(TimeTechInterfacePart p) { return p.timeLogic().grid().getStorageService().getInventory(); }
    private static long time(TimeTechInterfacePart p) {
        return network(p).extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,p.timeLogic().source());
    }
    private static void fund(TimeTechInterfacePart p,long amount) {
        if(network(p).insert(TimeKey.INSTANCE,amount,Actionable.MODULATE,p.timeLogic().source())!=amount)
            throw new AssertionError("Actual time cell must accept funding");
    }
    private static void cycle(GameTestHelper h,Runnable action) {
        long delay=Math.floorMod(-h.getLevel().getGameTime(),10);
        h.runAfterDelay(delay==0?10:delay,action);
    }
    private static final class Sink implements MEStorage {
        final KeyCounter counts = new KeyCounter();
        final Set<AEItemKey> whitelist;
        final long capacity, perCall;
        long calls, maxRequest;
        Sink(Collection<AEItemKey> keys,long capacity,long perCall) { this.whitelist=Set.copyOf(keys);this.capacity=capacity;this.perCall=perCall; }
        public Component getDescription() { return Component.literal("Real mounted insertion-only test storage"); }
        public long insert(AEKey key,long amount,Actionable action,IActionSource source) {
            if(!(key instanceof AEItemKey item) || !whitelist.contains(item)) return 0;
            long accepted=Math.min(Math.min(capacity-counts.get(key),amount),perCall);
            if(action==Actionable.MODULATE) { calls++; maxRequest=Math.max(maxRequest,amount); counts.add(key,accepted); }
            return accepted;
        }
        public void getAvailableStacks(KeyCounter out) { out.addAll(counts); }
    }
    private static Sink sink(TimeTechInterfaceHost part,Collection<AEItemKey> keys,long cap,long perCall) {
        var sink=new Sink(keys,cap,perCall);
        part.timeLogic().grid().getStorageService().addGlobalStorageProvider(mounts->mounts.mount(sink));
        return sink;
    }

    private static TimeTechInterfaceBlockEntity blockSetup(GameTestHelper h,boolean creative) {
        h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_RANDOMTICKING).set(0,h.getLevel().getServer());
        h.setBlock(POS,TimeTechInterfaceRegistration.SURPASS_BLOCK.get());
        h.setBlock(POS.below(),AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(POS.above(),AEBlocks.DRIVE.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(POS.above());
        drive.getInternalInventory().setItemDirect(0,creative?ModItem.CREATIVE_TIME_CELL.toStack():ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack());
        return (TimeTechInterfaceBlockEntity)h.getBlockEntity(POS);
    }
    private static BlockPos plant(GameTestHelper h,BlockPos pos,Block crop) {
        h.setBlock(pos.below(),Blocks.FARMLAND);h.setBlock(pos,crop);return h.absolutePos(pos);
    }

    @GameTest(template="empty",timeoutTicks=200)
    public static void blockInfinityCropThresholdLongCountsAndRange(GameTestHelper h) {
        var block=blockSetup(h,false);block.setInfinityMode(true);
        for(var direction:Direction.Plane.HORIZONTAL)plant(h,POS.relative(direction),Blocks.WHEAT);
        var above=plant(h,POS.above(3),Blocks.WHEAT);var diagonal=plant(h,POS.offset(1,0,1),Blocks.WHEAT);
        var far=plant(h,POS.east(2),Blocks.WHEAT);
        h.runAtTickTime(80,()->{
            var inv=block.timeLogic().grid().getStorageService().getInventory();var source=block.timeLogic().source();
            long threshold=TimeInfinityOreProduction.TIME_THRESHOLD_MB;
            inv.insert(TimeKey.INSTANCE,threshold,Actionable.MODULATE,source);
            var wheat=AEItemKey.of(Items.WHEAT);var seed=AEItemKey.of(Items.WHEAT_SEEDS);
            var sink=sink(block,List.of(wheat,seed),Long.MAX_VALUE,Long.MAX_VALUE);sink.counts.set(wheat,37);
            h.runAfterDelay(12,()->{
                h.assertTrue(sink.counts.get(wheat)==37&&block.getReturnInventory().isEmpty(),"Exact threshold rejects infinity without paid fallback");
                h.assertTrue(inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,source)==threshold,"No time charged below threshold");
                inv.insert(TimeKey.INSTANCE,1,Actionable.MODULATE,source);
                h.runAfterDelay(12,()->{
                    h.assertTrue(sink.counts.get(wheat)==Long.MAX_VALUE&&sink.counts.get(seed)==Long.MAX_VALUE,"Four crops share exact network long limit without overflow");
                    h.assertTrue(sink.calls==2&&block.getReturnInventory().isEmpty(),"Duplicate products inserted once; no finite return overflow");
                    h.assertTrue(inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,source)==threshold+1,"No real time consumed");
                    for(var pos:List.of(above,diagonal,far))h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),pos),"No vertical, diagonal or distant crop targeting");
                    h.runAfterDelay(12,()->{
                        for(var direction:Direction.Plane.HORIZONTAL)h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),h.absolutePos(POS.relative(direction))),"All full-network crops resume growth");
                        block.setInfinityMode(false);
                        h.runAfterDelay(12,()->{
                            h.assertTrue(!block.getReturnInventory().isEmpty()&&inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,source)<threshold+1,"Switch off restores 10k B / 5M paid buffered production");h.succeed();
                        });
                    });
                });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=220)
    public static void blockInfinityPartialAcceptanceFreezeResumeAndOffline(GameTestHelper h) {
        var block=blockSetup(h,true);var pos=plant(h,POS.east(),Blocks.POTATOES);block.setInfinityMode(true);
        h.runAtTickTime(80,()->{
            var potato=AEItemKey.of(Items.POTATO);var poison=AEItemKey.of(Items.POISONOUS_POTATO);
            var sink=sink(block,List.of(potato,poison),50,25);
            h.runAfterDelay(12,()->{
                h.assertTrue(sink.counts.get(potato)>0&&sink.counts.get(poison)>0,"Common and rare crop products accepted partially");
                h.assertTrue(TimeCropProduction.frozen(h.getLevel(),pos),"Actual accepted output pauses growth");
                var state=h.getLevel().getBlockState(pos);((CropBlock)state.getBlock()).growCrops(h.getLevel(),pos,state);
                h.assertTrue(h.getLevel().getBlockState(pos).equals(state),"Real crop growth blocked during accepted interval");
                h.runAfterDelay(22,()->{
                    h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),pos)&&sink.counts.get(potato)==50,"Full network resumes natural growth");
                    ((CropBlock)state.getBlock()).growCrops(h.getLevel(),pos,state);
                    h.assertTrue(h.getLevel().getBlockState(pos).getValue(CropBlock.AGE)>0,"Native growth actually resumes");
                    sink.counts.set(potato,0);sink.counts.set(poison,0);
                    h.runAfterDelay(12,()->{
                        h.assertTrue(TimeCropProduction.frozen(h.getLevel(),pos),"New room resumes production and freezing");
                        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(POS.above());drive.getInternalInventory().setItemDirect(0,ItemStack.EMPTY);
                        h.runAfterDelay(2,()->{
                            h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),pos)&&block.getReturnInventory().isEmpty(),"Time source removal releases freeze without rejected buffer");
                            h.setBlock(POS.below(),Blocks.AIR);
                            h.runAfterDelay(12,()->{
                                h.assertTrue(!block.getMainNode().isActive()&&!TimeCropProduction.frozen(h.getLevel(),pos),"Offline block never freezes crops");h.succeed();
                            });
                        });
                    });
                });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=140)
    public static void blockInfinityMenuPersistenceAndDrops(GameTestHelper h) {
        var block=blockSetup(h,true);
        h.runAtTickTime(80,()->{
            var player=GameTestPlayers.create(h);player.setPos(block.getBlockPos().getCenter());
            block.openMenu(player,appeng.menu.locator.MenuLocators.forBlockEntity(block));
            var menu=(TimeTechInterfaceMenu)player.containerMenu;
            h.assertTrue(menu.supportsInfinityMode()&&!menu.infinityMode,"Surpass block defaults off with supported switch");
            menu.setInfinityMode(true);menu.setInfinityMode(true);
            h.assertTrue(block.infinityMode()&&menu.infinityMode,"Server menu toggle is synchronized and idempotent");
            var saved=block.saveWithoutMetadata(h.getLevel().registryAccess());
            menu.setInfinityMode(false);block.loadTag(saved,h.getLevel().registryAccess());menu.broadcastChanges();
            h.assertTrue(menu.infinityMode,"Block NBT restores switch");
            for(boolean packed:new boolean[]{false,true}) {
                block.getReturnInventory().clear();
                if(packed)block.getReturnInventory().setStack(0,new GenericStack(TimeKey.INSTANCE,123456));
                var drops=new ArrayList<ItemStack>();
                var params=new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel())
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,block.getBlockPos().getCenter())
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL,ItemStack.EMPTY)
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY,block);
                drops.addAll(block.getBlockState().getDrops(params));block.addAdditionalDrops(h.getLevel(),block.getBlockPos(),drops);
                var carried=drops.stream().filter(s->s.is(TimeTechInterfaceRegistration.SURPASS_BLOCK.get().asItem())).toList();
                h.assertTrue(carried.size()==1,"Exactly one dropped interface, including packed inventory");
                block.setInfinityMode(false);block.getReturnInventory().clear();
                block.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,carried.getFirst().getComponents(),player);
                h.assertTrue(block.infinityMode(),"Mining/dismantled item preserves switch");
                if(packed)h.assertTrue(block.getReturnInventory().getAmount(0)==123456,"Packed real return balance preserved");
            }
            var wrench=block.exportSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,player);
            block.setInfinityMode(false);block.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,wrench,player);
            h.assertTrue(block.infinityMode(),"Native dismantle export preserves switch");
            saved.remove("Ae2tsPartInfinityMode");block.loadTag(saved,h.getLevel().registryAccess());
            h.assertTrue(!block.infinityMode(),"Old saves default off");
            menu.setInfinityMode(true);player.closeContainer();menu.setInfinityMode(false);
            h.assertTrue(block.infinityMode(),"Closed menu cannot edit block");
            player.getServer().getPlayerList().remove(player);h.succeed();
        });
    }

    @GameTest(template="empty",timeoutTicks=180)
    public static void strictTimeThresholdAndLongSaturation(GameTestHelper h) {
        var part=setup(h,false);
        h.runAtTickTime(80,()->{
            var ores=TimeDimensionOres.ores(h.getLevel());
            h.assertTrue(ores.contains(AEItemKey.of(Items.DIAMOND_ORE)),"Overworld generation provides diamond ore");
            var sink=sink(part,ores,Long.MAX_VALUE,Long.MAX_VALUE);
            var diamond=AEItemKey.of(Items.DIAMOND_ORE);sink.counts.set(diamond,37);
            long threshold=TimeInfinityOreProduction.TIME_THRESHOLD_MB;
            fund(part,threshold);
            cycle(h,()->{
                part.setInfinityMode(true);part.infinityProduction().tick();
                h.assertTrue(sink.calls==0&&time(part)==threshold,"Exactly int max B is insufficient and not consumed");
                fund(part,1);
                h.runAfterDelay(10,()->{
                    part.infinityProduction().tick();
                    for(var key:ores)h.assertTrue(sink.counts.get(key)==Long.MAX_VALUE,"Every ore reaches exact long limit: "+key);
                    h.assertTrue(time(part)==threshold+1&&sink.maxRequest==Long.MAX_VALUE,"mB boundary is exact; no time charged; empty types request full long");
                    h.assertTrue(part.getReturnInventory().isEmpty(),"No generated ore is stored in int-sized returns");
                    long calls=sink.calls;part.infinityProduction().tick();
                    h.assertTrue(sink.calls==calls,"No duplicate attempt in same tick");
                    h.runAfterDelay(10,()->{
                        h.assertTrue(sink.calls==calls,"Full types do not overflow or receive more");
                        network(part).extract(TimeKey.INSTANCE,1,Actionable.MODULATE,part.timeLogic().source());
                        sink.counts.set(diamond,0);
                        h.runAfterDelay(10,()->{
                            h.assertTrue(sink.counts.get(diamond)==0,"Drops back to threshold stops production");h.succeed();
                        });
                    });
                });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=180)
    public static void groundedFullColumnAndFacing(GameTestHelper h) {
        var part=setup(h,true);
        h.runAtTickTime(80,()->{
            var target=part.adjacentPort().target();var bottom=new BlockPos(target.getX(),h.getLevel().getMinBuildHeight(),target.getZ());
            h.assertTrue(part.infinityProduction().grounded(),"Continuous column reaches actual dimension minimum");
            for(var state:List.of(Blocks.AIR.defaultBlockState(),Blocks.OAK_SLAB.defaultBlockState(),Blocks.OAK_STAIRS.defaultBlockState(),Blocks.WATER.defaultBlockState(),Blocks.SHORT_GRASS.defaultBlockState())) {
                h.getLevel().setBlock(target,state,2);
                h.assertTrue(!part.infinityProduction().grounded(),"Nonfull target rejects grounding: "+state);
            }
            h.getLevel().setBlock(target,Blocks.GLASS.defaultBlockState(),2);
            h.assertTrue(part.infinityProduction().grounded(),"Full glass counts despite transparency");
            h.getLevel().setBlock(bottom,Blocks.AIR.defaultBlockState(),2);
            h.assertTrue(!part.infinityProduction().grounded(),"Missing bottommost block rejects grounding");
            h.getLevel().setBlock(bottom,Blocks.STONE.defaultBlockState(),2);
            var gap=target.below();h.getLevel().setBlock(gap,Blocks.AIR.defaultBlockState(),2);
            h.assertTrue(!part.infinityProduction().grounded(),"A gap below the contact block rejects grounding");
            fillColumn(h,part);
            var host=PartHelper.getPartHost(h.getLevel(),h.absolutePos(POS));
            for(var face:List.of(Direction.UP,Direction.NORTH,Direction.SOUTH,Direction.EAST)) {
                var other=host.addPart(TimeTechInterfaceRegistration.SURPASS_PART.get(),face,null);
                h.assertTrue(other!=null&&!other.infinityProduction().grounded(),"Non-downward part never grounded: "+face);
            }
            h.succeed();
        });
    }

    @GameTest(template="empty",timeoutTicks=200)
    public static void partialStorageRetrySwitchAndBrokenGround(GameTestHelper h) {
        var part=setup(h,true);
        h.runAtTickTime(80,()->{
            var diamond=AEItemKey.of(Items.DIAMOND_ORE);var sink=sink(part,List.of(diamond),100,25);
            cycle(h,()->{
                part.setInfinityMode(true);part.infinityProduction().tick();
                h.assertTrue(sink.counts.get(diamond)==25,"Insert only actual accepted amount");
                part.infinityProduction().tick();
                h.assertTrue(sink.counts.get(diamond)==25,"Manual repeated tick does not repeat partial insert");
                h.runAfterDelay(10,()->{
                    h.assertTrue(sink.counts.get(diamond)==50,"Real grid ticker retries even with both IO directions rejected");
                    var target=part.adjacentPort().target();h.getLevel().setBlock(target,Blocks.AIR.defaultBlockState(),2);
                    h.runAfterDelay(10,()->{
                        h.assertTrue(sink.counts.get(diamond)==50,"Broken contact pauses production");fillColumn(h,part);
                        h.runAfterDelay(10,()->{
                            h.assertTrue(sink.counts.get(diamond)==75,"Repair resumes without catch-up");part.setInfinityMode(false);
                            h.runAfterDelay(10,()->{
                                h.assertTrue(sink.counts.get(diamond)==75,"Switch off pauses");part.setInfinityMode(true);
                                h.runAfterDelay(10,()->{
                                    h.assertTrue(sink.counts.get(diamond)==100&&part.getReturnInventory().isEmpty(),"Re-enabling wakes ticker, fills capacity, leaves no rejected buffer");
                                    h.assertTrue(time(part)==Long.MAX_VALUE,"Creative time never consumed");h.succeed();
                                });
                            });
                        });
                    });
                });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=180)
    public static void multipleInterfacesFreshCountAndOffline(GameTestHelper h) {
        var first=setup(h,true);
        PartHelper.setPart(h.getLevel(),h.absolutePos(new BlockPos(2,3,3)),null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
        var second=PartHelper.setPart(h.getLevel(),h.absolutePos(new BlockPos(2,3,3)),Direction.DOWN,null,TimeTechInterfaceRegistration.SURPASS_PART.get());
        fillColumn(h,second);
        h.runAtTickTime(80,()->{
            h.assertTrue(second.getMainNode().isActive()&&first.timeLogic().grid()==second.timeLogic().grid(),"Both sources use one actual grid");
            var diamond=AEItemKey.of(Items.DIAMOND_ORE);var sink=sink(first,List.of(diamond),Long.MAX_VALUE,Long.MAX_VALUE);
            sink.counts.set(diamond,Long.MAX_VALUE-7);
            cycle(h,()->{
                first.setInfinityMode(true);second.setInfinityMode(true);
                first.infinityProduction().tick();second.infinityProduction().tick();
                h.assertTrue(sink.counts.get(diamond)==Long.MAX_VALUE&&sink.calls==1&&sink.maxRequest==7,"Same-tick interfaces fill exactly missing seven; insertion-only storage counted");
                drive(h).getInternalInventory().setItemDirect(0,ItemStack.EMPTY);sink.counts.set(diamond,0);
                h.runAfterDelay(10,()->{
                    h.assertTrue(sink.counts.get(diamond)==0,"Unloaded creative source no longer satisfies threshold");
                    drive(h).getInternalInventory().setItemDirect(0,ModItem.CREATIVE_TIME_CELL.toStack());
                    h.setBlock(1,3,2,Blocks.AIR);
                    h.runAfterDelay(15,()->{
                        h.assertTrue(!first.getMainNode().isActive()&&!second.getMainNode().isActive(),"Unpowered grid offline");
                        h.assertTrue(sink.counts.get(diamond)==0,"Offline sources cannot produce");h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=180)
    public static void nativeItemCellCapacityAndRemoval(GameTestHelper h) {
        var part=setup(h,true);drive(h).getInternalInventory().setItemDirect(1,AEItems.ITEM_CELL_1K.stack());
        h.runAtTickTime(80,()->cycle(h,()->{
            part.setInfinityMode(true);part.infinityProduction().tick();
            var stored=network(part).getAvailableStacks();
            long count=0;for(var ore:TimeDimensionOres.ores(h.getLevel()))count+=stored.get(ore);
            h.assertTrue(count>0&&count<8192&&part.getReturnInventory().isEmpty(),"Native finite cell accepts its actual capacity, no giant-buffer overflow");
            PartHelper.getPartHost(h.getLevel(),h.absolutePos(POS)).removePartFromSide(Direction.DOWN);
            h.runAfterDelay(12,()->{
                // Removed source's node is no longer active, even if its old object is called.
                part.infinityProduction().tick();
                h.assertTrue(!part.getMainNode().isActive(),"Removed interface cannot keep producing");h.succeed();
            });
        }));
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void dimensionWorldgenCatalogAndModdedOres(GameTestHelper h) {
        var server=h.getLevel().getServer();
        var overworld=TimeDimensionOres.ores(h.getLevel());
        var nether=TimeDimensionOres.ores(server.getLevel(Level.NETHER));
        var end=TimeDimensionOres.ores(server.getLevel(Level.END));
        h.assertTrue(overworld.contains(AEItemKey.of(Items.DIAMOND_ORE))&&overworld.contains(AEItemKey.of(Items.IRON_ORE)),"Overworld includes normal ores");
        h.assertTrue(overworld.contains(AEItemKey.of(Items.EMERALD_ORE)),"Nested selector from biome modifier is traversed");
        var encoded=BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2ts:spatial_crystal_block"));
        h.assertTrue(overworld.contains(AEItemKey.of(encoded)),"Tagged mod block exposed by a non-ore feature codec is discovered");
        h.assertTrue(!nether.contains(AEItemKey.of(encoded)),"Codec-exposed mod ore stays in its declared biome dimension");
        h.assertTrue(!overworld.contains(AEItemKey.of(Items.NETHER_QUARTZ_ORE)),"Nether-only ore not leaked into overworld");
        h.assertTrue(nether.contains(AEItemKey.of(Items.NETHER_QUARTZ_ORE))&&nether.contains(AEItemKey.of(Items.ANCIENT_DEBRIS)),"Nether ores and ancient debris included");
        h.assertTrue(!nether.contains(AEItemKey.of(Items.DIAMOND_ORE))&&end.isEmpty(),"Dimension isolation; ore-free end stays empty");
        h.assertTrue(!overworld.contains(AEItemKey.of(Items.GRANITE))&&!overworld.contains(AEItemKey.of(Items.DIRT)),"Stone veins and dirt are not ores");
        h.assertTrue(TimeDimensionOres.ores(server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,ResourceLocation.parse("ae2ts:time_collapse_field")))).isEmpty(),"Empty custom dimension does not inherit overworld ores");
        if(net.neoforged.fml.ModList.get().isLoaded("mekanism")) {
            for(String id:List.of("osmium_ore","deepslate_osmium_ore","tin_ore","lead_ore","uranium_ore")) {
                var item=BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("mekanism",id));
                h.assertTrue(item!=Items.AIR&&overworld.contains(AEItemKey.of(item)),"Real MEK biome-modifier ore detected: "+id);
                h.assertTrue(!nether.contains(AEItemKey.of(item)),"MEK overworld ore does not leak to Nether: "+id);
            }
        }
        h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=220)
    public static void infinityMotherThresholdWithoutGroundingAndPaidFallback(GameTestHelper h) {
        var part=setup(h,false);
        h.runAtTickTime(80,()->{
            part.setInfinityMode(true);
            var target=part.adjacentPort().target();
            h.getLevel().setBlock(target,Blocks.BUDDING_AMETHYST.defaultBlockState(),2);
            h.getLevel().setBlock(target.below(),Blocks.AIR.defaultBlockState(),2);
            var shard=AEItemKey.of(Items.AMETHYST_SHARD);
            var sink=sink(part,List.of(shard),Long.MAX_VALUE,Long.MAX_VALUE);
            sink.counts.set(shard,37);
            long threshold=TimeInfinityOreProduction.TIME_THRESHOLD_MB;
            fund(part,threshold);
            h.runAfterDelay(12,()->{
                h.assertTrue(sink.counts.get(shard)==37&&time(part)==threshold&&part.getReturnInventory().isEmpty(),"Infinity at exact threshold never falls back to paid production");
                fund(part,1);
                h.runAfterDelay(12,()->{
                    h.assertTrue(!part.infinityProduction().grounded()&&sink.counts.get(shard)==Long.MAX_VALUE,"Mother product fills to long max without ground");
                    h.assertTrue(time(part)==threshold+1&&sink.maxRequest==Long.MAX_VALUE-37&&sink.calls==1,"Exact missing amount, no charge or overflow");
                    h.assertTrue(!TimePartAttachedProduction.frozen(h.getLevel(),target),"Mother rock keeps growing");
                    var random=net.minecraft.util.RandomSource.create(12345);
                    for(int i=0;i<100;i++)h.getLevel().getBlockState(target).randomTick(h.getLevel(),target,random);
                    h.assertTrue(Arrays.stream(Direction.values()).anyMatch(d->h.getLevel().getBlockState(target.relative(d)).getBlock() instanceof AmethystClusterBlock),"Natural mother growth remains active");
                    part.setInfinityMode(false);
                    h.runAfterDelay(12,()->{
                        h.assertTrue(time(part)<threshold+1&&!part.getReturnInventory().isEmpty(),"Switch off restores ordinary paid 5M production with buffered rejected output");h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=220)
    public static void infinitySpawnerPartialAcceptanceFreezeAndFullResume(GameTestHelper h) {
        var part=setup(h,true);
        h.runAtTickTime(80,()->{
            part.setInfinityMode(true);
            var target=part.adjacentPort().target();
            h.getLevel().setBlock(target,Blocks.SPAWNER.defaultBlockState(),2);
            h.getLevel().setBlock(target.below(),Blocks.AIR.defaultBlockState(),2);
            var sp=(net.minecraft.world.level.block.entity.SpawnerBlockEntity)h.getLevel().getBlockEntity(target);
            sp.getSpawner().setEntityId(net.minecraft.world.entity.EntityType.SKELETON,h.getLevel(),h.getLevel().random,target);
            var bone=AEItemKey.of(Items.BONE);var arrow=AEItemKey.of(Items.ARROW);
            var sink=sink(part,List.of(bone,arrow),50,25);
            cycle(h,()->{
                part.attachedProduction().tick();
                h.assertTrue(sink.counts.get(bone)==25&&sink.counts.get(arrow)==25,"Partial network acceptance stores only real amounts");
                h.assertTrue(TimePartAttachedProduction.frozen(h.getLevel(),target),"Accepted batch freezes attached spawner");
                var tag=sp.getSpawner().save(new net.minecraft.nbt.CompoundTag());tag.putShort("Delay",(short)20);sp.getSpawner().load(h.getLevel(),target,tag);
                sp.getSpawner().serverTick(h.getLevel(),target);
                h.assertTrue(sp.getSpawner().save(new net.minecraft.nbt.CompoundTag()).getShort("Delay")==20,"Real native countdown paused");
                long calls=sink.calls;part.attachedProduction().tick();part.infinityProduction().tick();
                h.assertTrue(sink.calls==calls&&part.getReturnInventory().isEmpty(),"No duplicate batch or finite-buffer overflow");
                h.runAfterDelay(10,()->{
                    part.attachedProduction().tick();
                    h.assertTrue(sink.counts.get(bone)==50&&TimePartAttachedProduction.frozen(h.getLevel(),target),"Second partial batch accepted");
                    h.runAfterDelay(10,()->{
                        part.attachedProduction().tick();
                        h.assertTrue(!TimePartAttachedProduction.frozen(h.getLevel(),target),"Full network restores spawning at next production interval");
                        var player=GameTestPlayers.create(h);player.setPos(target.getCenter());
                        var resumed=sp.getSpawner().save(new net.minecraft.nbt.CompoundTag());resumed.putShort("Delay",(short)20);
                        sp.getSpawner().load(h.getLevel(),target,resumed);
                        sp.getSpawner().serverTick(h.getLevel(),target);
                        h.assertTrue(sp.getSpawner().save(new net.minecraft.nbt.CompoundTag()).getShort("Delay")==19,"Full network resumes native countdown");
                        player.getServer().getPlayerList().remove(player);
                        sink.counts.set(bone,0);sink.counts.set(arrow,0);
                        h.runAfterDelay(10,()->{
                            part.attachedProduction().tick();
                            h.assertTrue(sink.counts.get(bone)==25&&TimePartAttachedProduction.frozen(h.getLevel(),target),"New network room resumes production and freeze");
                            drive(h).getInternalInventory().setItemDirect(0,ItemStack.EMPTY);
                            h.runAfterDelay(2,()->{
                                h.assertTrue(!TimePartAttachedProduction.frozen(h.getLevel(),target),"Loss of time source releases infinity freeze immediately");
                                h.assertTrue(part.getReturnInventory().isEmpty(),"No unpaid batch or rejected debt");h.succeed();
                            });
                        });
                    });
                });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=180)
    public static void infinitySpawnerRareLootLongCountsAndReplacement(GameTestHelper h) {
        var part=setup(h,true);
        h.runAtTickTime(80,()->{
            part.setInfinityMode(true);
            // Side-mounted target does not require downward orientation or a ground column.
            var host=PartHelper.getPartHost(h.getLevel(),h.absolutePos(POS));
            var side=host.addPart(TimeTechInterfaceRegistration.SURPASS_PART.get(),Direction.NORTH,null);
            side.setInfinityMode(true);
            var target=side.adjacentPort().target();h.getLevel().setBlock(target,Blocks.SPAWNER.defaultBlockState(),2);
            var sp=(net.minecraft.world.level.block.entity.SpawnerBlockEntity)h.getLevel().getBlockEntity(target);
            sp.getSpawner().setEntityId(net.minecraft.world.entity.EntityType.ZOMBIE,h.getLevel(),h.getLevel().random,target);
            var products=TimePartAttachedProduction.spawnerProducts(h.getLevel(),target,sp);
            h.assertTrue(products.contains(AEItemKey.of(Items.IRON_INGOT))&&products.contains(AEItemKey.of(Items.CARROT)),"Rare entity drops retained");
            h.assertTrue(products.stream().noneMatch(k->TimePartAttachedProduction.equipment(k.toStack())),"Weapons and armor remain excluded");
            var sink=sink(part,products,Long.MAX_VALUE,Long.MAX_VALUE);
            h.runAfterDelay(12,()->{
                for(var key:products)h.assertTrue(sink.counts.get(key)==Long.MAX_VALUE,"All non-equipment drops fill exactly to long max");
                h.assertTrue(side.getReturnInventory().isEmpty()&&!side.infinityProduction().grounded()&&time(part)==Long.MAX_VALUE,"Any mounting face, no buffer, no charge");
                h.getLevel().setBlock(target,Blocks.AIR.defaultBlockState(),2);
                h.getLevel().setBlock(target,Blocks.SPAWNER.defaultBlockState(),2);
                h.assertTrue(!TimePartAttachedProduction.frozen(h.getLevel(),target),"Replacement cannot inherit previous entity freeze");
                side.setInfinityMode(false);
                h.assertTrue(!TimePartAttachedProduction.frozen(h.getLevel(),target),"Toggle releases infinity lease");h.succeed();
            });
        });
    }
}
