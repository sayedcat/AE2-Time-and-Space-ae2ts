package org.ae2ts.ae2ts.dimension.portal;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.LuxCrystalBlockRegistration;
import org.ae2ts.ae2ts.dimension.TimeCollapseDimension;
import org.ae2ts.ae2ts.equipment.gravity.GravityBlackHole;

public final class TimeCollapsePortalStructure {
    public static final int CENTER_INDEX = 21;
    public static final List<BlockPos> OFFSETS = loadOffsets();

    private static List<BlockPos> loadOffsets() {
        try (var in = TimeCollapsePortalStructure.class.getResourceAsStream("/ae2ts/blueprints/time_collapse_portal.json")) {
            var json = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(
                    java.util.Objects.requireNonNull(in), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            var offsets = new java.util.ArrayList<BlockPos>();
            for (var entry : json.getAsJsonArray("offsets")) {
                var row = entry.getAsJsonArray();
                var pos = new BlockPos(row.get(0).getAsInt(), row.get(1).getAsInt(), row.get(2).getAsInt());
                if (Math.abs(pos.getX()) > 3 || Math.abs(pos.getY()) > 3 || Math.abs(pos.getZ()) > 3 || offsets.contains(pos)) {
                    throw new IllegalStateException("Invalid collapse offset " + pos);
                }
                offsets.add(pos);
            }
            if (offsets.size() != 43 || json.get("center_index").getAsInt() != CENTER_INDEX
                    || !offsets.get(CENTER_INDEX).equals(BlockPos.ZERO)) {
                throw new IllegalStateException("Invalid collapse blueprint");
            }
            return List.copyOf(offsets);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot load collapse blueprint", e);
        }
    }

    // The persisted consumption mask is indexed by the original construction order.
    static final List<BlockPos> LEGACY_OFFSETS = List.of(
            new BlockPos(-3, -1, 0),
            new BlockPos(-3, 0, -1),
            new BlockPos(-3, 0, 0),
            new BlockPos(-3, 0, 1),
            new BlockPos(-3, 1, 0),
            new BlockPos(-2, -2, 0),
            new BlockPos(-2, 0, -2),
            new BlockPos(-2, 0, 2),
            new BlockPos(-2, 2, 0),
            new BlockPos(-1, -3, 0),
            new BlockPos(-1, 0, -3),
            new BlockPos(-1, 0, 3),
            new BlockPos(-1, 3, 0),
            new BlockPos(0, -3, -1),
            new BlockPos(0, -3, 0),
            new BlockPos(0, -3, 1),
            new BlockPos(0, -2, -2),
            new BlockPos(0, -2, 2),
            new BlockPos(0, -1, -3),
            new BlockPos(0, -1, 3),
            new BlockPos(0, 0, -3),
            new BlockPos(0, 0, 0),
            new BlockPos(0, 0, 3),
            new BlockPos(0, 1, -3),
            new BlockPos(0, 1, 3),
            new BlockPos(0, 2, -2),
            new BlockPos(0, 2, 2),
            new BlockPos(0, 3, -1),
            new BlockPos(0, 3, 0),
            new BlockPos(0, 3, 1),
            new BlockPos(1, -3, 0),
            new BlockPos(1, 0, -3),
            new BlockPos(1, 0, 3),
            new BlockPos(1, 3, 0),
            new BlockPos(2, -2, 0),
            new BlockPos(2, 0, -2),
            new BlockPos(2, 0, 2),
            new BlockPos(2, 2, 0),
            new BlockPos(3, -1, 0),
            new BlockPos(3, 0, -1),
            new BlockPos(3, 0, 0),
            new BlockPos(3, 0, 1),
            new BlockPos(3, 1, 0));

    public static BlockState expected(BlockPos offset) {
        return offset.equals(BlockPos.ZERO) ? LuxCrystalBlockRegistration.BLOCK.get().defaultBlockState()
                : Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK.get().defaultBlockState();
    }

    public static java.util.Map<net.minecraft.world.level.block.Block,Integer> materials() {
        var result=new java.util.LinkedHashMap<net.minecraft.world.level.block.Block,Integer>();
        for(var offset:OFFSETS)result.merge(expected(offset).getBlock(),1,Integer::sum);
        return java.util.Collections.unmodifiableMap(result);
    }

    public static boolean matches(ServerLevel level, BlockPos center) {
        for (BlockPos offset : OFFSETS) {
            BlockPos pos = center.offset(offset);
            if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.getBlockState(pos).equals(expected(offset))) return false;
        }
        return true;
    }

    public static boolean activateFromImpact(GravityBlackHole shot, BlockPos center) {
        if (!(shot.level() instanceof ServerLevel level) || shot.isRemoved() || shot.bloomTicks()>=0
                || !(shot.getOwner() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
                || player.level()!=level || level.dimension().equals(TimeCollapseDimension.KEY)
                || new net.minecraft.world.phys.AABB(center).distanceToSqr(shot.position())>.01
                || !level.getBlockState(center).is(LuxCrystalBlockRegistration.BLOCK.get()) || !matches(level,center)) return false;
            // Respect existing protection hooks before any part of the structure is consumed.
            for (BlockPos offset : OFFSETS) {
                BlockPos pos = center.offset(offset);
                if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, net.minecraft.core.Direction.UP, player.getMainHandItem())
                        || net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
                        new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(level, pos, level.getBlockState(pos), player)).isCanceled()) return false;
            }
            level.setBlockAndUpdate(center, TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState());
            return level.getBlockEntity(center) instanceof TimeCollapsePortalBlockEntity;
    }

    private TimeCollapsePortalStructure() {}
}
