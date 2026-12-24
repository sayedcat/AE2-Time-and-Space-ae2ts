package org.ae2ts.ae2ts.vector;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class VectorLinkGeometry {
    public static final int INPUT_COLOR = 0xFF48E0E8;
    public static final int OUTPUT_COLOR = 0xFFFFFFFF;
    public record Line(int number, Vec3 start, Vec3 end, float[] vertices,
            float[] inputArrow, float[] outputArrow, Vec3 laneOffset) {
        public float[] arrow(boolean output) { return output ? outputArrow : inputArrow; }
    }
    public static int color(boolean output) { return output ? OUTPUT_COLOR : INPUT_COLOR; }
    public static int arrowColor(boolean output) { return output ? 0x90FFFFFF : 0x9090DFE4; }
    private VectorLinkGeometry() {}
    public static Line create(BlockPos origin, VectorConnections.Port port) {
        var target = Vec3.atCenterOf(port.target()).add(Vec3.atLowerCornerOf(port.targetFace().getNormal()).scale(.505));
        var center = Vec3.atCenterOf(origin);
        var direction = target.subtract(center);
        double max = Math.max(Math.abs(direction.x), Math.max(Math.abs(direction.y), Math.abs(direction.z)));
        var start = center.add(direction.scale(.505 / max)).subtract(Vec3.atLowerCornerOf(origin));
        var end = target.subtract(Vec3.atLowerCornerOf(origin));
        var axis = end.subtract(start).normalize();
        var u = axis.cross(Math.abs(axis.y) < .9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize().scale(.03125);
        var v = axis.cross(u).normalize().scale(.03125);
        var corners = new Vec3[] {start.add(u).add(v), start.subtract(u).add(v), start.subtract(u).subtract(v), start.add(u).subtract(v),
                end.add(u).add(v), end.subtract(u).add(v), end.subtract(u).subtract(v), end.add(u).subtract(v)};
        int[] indices = {0,1,2,3, 7,6,5,4, 0,4,5,1, 1,5,6,2, 2,6,7,3, 3,7,4,0};
        var vertices = new float[72];
        for (int i = 0; i < indices.length; i++) {
            var p = corners[indices[i]];
            vertices[i*3] = (float)p.x; vertices[i*3+1] = (float)p.y; vertices[i*3+2] = (float)p.z;
        }
        double length = end.distanceTo(start);
        double arrowLength = Math.min(.2, length * .4);
        double arrowRadius = Math.min(.07, length * .14);
        return new Line(port.number(), start, end, vertices,
                arrow(start, axis, arrowLength, u.normalize().scale(arrowRadius), v.normalize().scale(arrowRadius)),
                arrow(end, axis.scale(-1), arrowLength, u.normalize().scale(arrowRadius), v.normalize().scale(arrowRadius)),
                u.normalize().scale(.11));
    }

    private static float[] arrow(Vec3 tip, Vec3 backward, double length, Vec3 u, Vec3 v) {
        var base = tip.add(backward.scale(length));
        var corners = new Vec3[]{tip, base.add(u).add(v), base.subtract(u).add(v),
                base.subtract(u).subtract(v), base.add(u).subtract(v)};
        int[] indices = {1,2,0,0, 2,3,0,0, 3,4,0,0, 4,1,0,0, 4,3,2,1};
        var vertices = new float[indices.length * 3];
        for (int i = 0; i < indices.length; i++) {
            var p = corners[indices[i]];
            vertices[i*3] = (float)p.x; vertices[i*3+1] = (float)p.y; vertices[i*3+2] = (float)p.z;
        }
        return vertices;
    }
}
