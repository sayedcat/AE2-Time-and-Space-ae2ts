package org.ae2ts.ae2ts.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** One grid-aligned placement calculation for the outline and the server-side build. */
public final class SchedulerPlacement {
    private static final double AIR_DISTANCE = 6;

    public static AABB bounds(int id, Direction facing) {
        var box = SchedulerCatalog.entries().get(id).bounds();
        // All supported transforms are signed axis permutations. Rotate the last
        // occupied cell, not the exclusive maximum edge of the volume.
        var a = SchedulerCatalog.orientCell(id, BlockPos.containing(box.minX, box.minY, box.minZ), facing);
        var b = SchedulerCatalog.orientCell(id, BlockPos.containing(box.maxX-1, box.maxY-1, box.maxZ-1), facing);
        return AABB.encapsulatingFullBlocks(a, b);
    }

    public record Preview(SchedulerCatalog.Target target, BlockPos marker, AABB box, boolean controller) {}

    public static Preview follow(int id, Direction facing, Player player, BlockPos clicked, Direction face) {
        var level = player.level();
        if (clicked != null) {
            if (face == null || !level.hasChunkAt(clicked)) return null;
            var direct = SchedulerCatalog.controllerTarget(id, facing, level, clicked);
            if (direct != null) {
                return new Preview(direct, clicked, bounds(id, direct.facing()).move(clicked), true);
            }
        }

        // Air use supplies yaw in the vanilla use packet. Keep the marker at feet
        // height even when sneaking changes the camera height.
        float yaw = Mth.wrapDegrees(player.getYRot());
        var corner = clicked == null
                ? BlockPos.containing(player.position().add(Vec3.directionFromRotation(0, yaw).scale(AIR_DISTANCE)))
                : clicked.relative(face);
        return fromCorner(id, facing, corner, Direction.fromYRot(yaw));
    }

    public static Preview fromCorner(int id, Direction facing, BlockPos corner, Direction forward) {
        // Extend ahead and to the left from the highlighted near corner. The
        // blueprint's actual origin may be a port halfway up the opposite wall.
        var box = bounds(id, facing);
        var left = forward.getCounterClockWise();
        int dx = forward.getStepX() + left.getStepX();
        int dz = forward.getStepZ() + left.getStepZ();
        var localCorner = BlockPos.containing(dx > 0 ? box.minX : box.maxX - 1,
                box.minY, dz > 0 ? box.minZ : box.maxZ - 1);
        var origin = corner.subtract(localCorner);
        return new Preview(new SchedulerCatalog.Target(origin, SchedulerCatalog.placementFacing(id, facing)),
                corner, box.move(origin), false);
    }

    private SchedulerPlacement() {}
}
