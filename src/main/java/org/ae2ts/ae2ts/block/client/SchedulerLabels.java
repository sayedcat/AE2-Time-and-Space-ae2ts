package org.ae2ts.ae2ts.block.client;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import org.ae2ts.ae2ts.block.SchedulerCatalog;

/** Labels shared by the picker and the world preview. */
final class SchedulerLabels {
    static String name(int id) {
        return SchedulerCatalog.laser(id) ? "激光加工工厂" : SchedulerCatalog.entries().get(id).name();
    }

    static String axis(Direction direction) {
        return switch (direction) {
            case NORTH -> "北";
            case SOUTH -> "南";
            case EAST -> "东";
            case WEST -> "西";
            case UP -> "上";
            case DOWN -> "下";
        };
    }

    static String direction(int id, Direction facing) {
        var side = axis(SchedulerCatalog.indicatedDirection(id, facing));
        return switch (SchedulerCatalog.orientation(id)) {
            case FIXED -> "固定布局 · 无朝向";
            case UPRIGHT_EYE -> "固定布局 · 核心朝上";
            case HUB -> "仅控制器朝" + side;
            case BELT -> "履带向" + side + "输送";
            default -> "正面朝" + side;
        };
    }

    static String size(AABB box) {
        return "X " + (int) box.getXsize() + "   Y " + (int) box.getYsize() + "   Z " + (int) box.getZsize();
    }

    static String length(int id) {
        int n = SchedulerCatalog.laserLength(id);
        return "总长 " + n + " 格 · " + (n - 2) + " 工位";
    }

    private SchedulerLabels() {}
}
