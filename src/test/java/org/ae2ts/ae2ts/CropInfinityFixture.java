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

/** Reused crop-only infinity regression fixture; no ore-generation tests registered. */
public final class CropInfinityFixture {
    private static final BlockPos POS=new BlockPos(2,3,2);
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
}
