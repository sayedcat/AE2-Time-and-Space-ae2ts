package org.ae2ts.ae2ts.block;

import Item.ModItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import org.ae2ts.ae2ts.lens.LaserReceiverEntity;
import org.ae2ts.ae2ts.lens.SpectrumNetwork;

/** Only complete steps travel on the substrate. Partial exposure belongs to one continuous station visit. */
public final class LaserConveyorProcessing {
    private static final String ACTIVE = "Ae2tsLaserStation";
    private static final String PROGRESS = "ChipExposure";
    private static final String LAST_TICK = "ChipExposureTick";
    private static final String RELEASED = "ChipReleasedAt";

    private static LaserReceiverEntity station(ItemEntity item, BlockPos belt) {
        var level = item.level();
        if (!item.getItem().is(ModItem.CHIP_SUBSTRATE.get()) || !level.hasChunkAt(belt.above())
                || !(level.getBlockEntity(belt.above()) instanceof LaserReceiverEntity laser)
                || LaserProcessingCenterStructure.stationOrigin(level, belt) == null) return null;
        return laser;
    }

    private static SpectrumNetwork.Combined incidentLight(LaserReceiverEntity laser) {
        SpectrumNetwork.refresh(laser.getLevel());
        return laser.received();
    }

    // A port can reach a belt's center before the last exposure has finished.
    public static boolean awaitingExposure(ItemEntity item, BlockPos belt) {
        var tag = item.getPersistentData();
        if (tag.contains(RELEASED) && tag.getLong(RELEASED) == belt.asLong()) return false;
        var laser = station(item, belt);
        return laser != null && incidentLight(laser) != null;
    }

    public static boolean hold(ItemEntity item, BlockPos belt) {
        var tag = item.getPersistentData();
        if (tag.contains(RELEASED)) {
            if (tag.getLong(RELEASED) == belt.asLong()) return false;
            tag.remove(RELEASED);
        }
        if (!item.getItem().is(ModItem.CHIP_SUBSTRATE.get()) || ConveyorTransport.count(item) != 1
                || Math.abs(item.getX() - belt.getX() - .5) > .12 || Math.abs(item.getZ() - belt.getZ() - .5) > .12) {
            clear(tag);
            return false;
        }
        var laser = station(item, belt);
        if (laser == null) {
            clear(tag);
            return false;
        }
        var light = incidentLight(laser);
        if (light == null) {
            // Bypass before centering. Relighting must not recapture this visit.
            release(tag, belt);
            return false;
        }
        if (!tag.contains(ACTIVE) || tag.getLong(ACTIVE) != belt.asLong()) {
            clear(tag);
            tag.putLong(ACTIVE, belt.asLong());
        }
        center(item, belt);
        item.hasImpulse = true;
        int index = LaserAssemblySequence.stepIndex(item.getItem());
        var step = LaserAssemblySequence.STEPS.get(index);
        if (!step.matches(light)) {
            tag.remove(PROGRESS);
            tag.remove(LAST_TICK);
            laser.waitForLight(index, step.ticks());
            return true;
        }
        long now = item.level().getGameTime();
        long last = tag.contains(LAST_TICK) ? tag.getLong(LAST_TICK) : Long.MIN_VALUE;
        if (last == now) return true;
        int progress = last == now - 1 ? tag.getInt(PROGRESS) + 1 : 1;
        tag.putLong(LAST_TICK, now);
        tag.putInt(PROGRESS, progress);
        laser.processing(index, step.color(), progress, step.ticks());
        if (progress >= step.ticks()) {
            item.setItem(LaserAssemblySequence.advance(item.getItem(), index));
            release(tag, belt);
        }
        return true;
    }

    private static void release(CompoundTag tag, BlockPos belt) {
        clear(tag);
        tag.putLong(RELEASED, belt.asLong());
    }

    private static void clear(CompoundTag tag) {
        if (!tag.contains(ACTIVE)) return;
        tag.remove(ACTIVE);
        tag.remove(PROGRESS);
        tag.remove(LAST_TICK);
    }

    private static void center(ItemEntity item, BlockPos belt) {
        item.setPos(belt.getX() + .5, belt.getY() + 1.8 / 14., belt.getZ() + .5);
        item.setDeltaMovement(0, 0, 0);
    }

    public static void pin(ItemEntity item) {
        var tag = item.getPersistentData();
        if (!tag.contains(ACTIVE)) return;
        var belt = BlockPos.of(tag.getLong(ACTIVE));
        if (ConveyorTransport.contact(item) != null
                && BlockPos.containing(item.getX(), item.getY() - .02, item.getZ()).equals(belt)) center(item, belt);
        else clear(tag);
    }

    private LaserConveyorProcessing() {}
}
