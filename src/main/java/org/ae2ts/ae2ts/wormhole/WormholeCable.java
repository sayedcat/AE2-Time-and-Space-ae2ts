package org.ae2ts.ae2ts.wormhole;

import appeng.api.implementations.parts.ICablePart;
import appeng.api.util.AECableType;
import appeng.api.util.AEColor;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Only the visible cable core and its six branches. Never serialize a cable bus or its inventory. */
public final class WormholeCable {
    private static final AECableType[] TYPES = AECableType.values();
    private static final AEColor[] COLORS = AEColor.values();

    // 3 bits type, 5 bits dye, 6 x 3 bits connection type, 6 bits neighboring buses.
    static int capture(ICablePart part) {
        var type = part.getCableConnectionType();
        int bits = type.ordinal() | part.getCableColor().ordinal() << 3;
        var node = part.getGridNode();
        if (node != null) {
            for (var entry : node.getInWorldConnections().entrySet()) {
                int side = entry.getKey().ordinal();
                var branch = type;
                if (entry.getValue().getOtherSide(node).getOwner() instanceof ICablePart other) {
                    branch = AECableType.min(type, other.getCableConnectionType());
                    bits |= 1 << (26 + side);
                }
                bits |= branch.ordinal() << (8 + side * 3);
            }
        }
        return bits;
    }

    private static AECableType decode(int index) {
        return index < TYPES.length ? TYPES[index] : AECableType.NONE;
    }
    public static AECableType type(int bits) { return decode(bits & 7); }
    public static AEColor color(int bits) {
        int dye = (bits >>> 3) & 31;
        return dye < COLORS.length ? COLORS[dye] : AEColor.TRANSPARENT;
    }
    public static AECableType branch(int bits, Direction side) {
        return decode((bits >>> (8 + side.ordinal() * 3)) & 7);
    }
    public static boolean adjacent(int bits, Direction side) { return (bits & (1 << (26 + side.ordinal()))) != 0; }

    private static int inset(AECableType type) {
        return type.isDense() ? 3 : type == AECableType.GLASS ? 6 : 5;
    }

    public static VoxelShape shape(int bits) {
        int m = inset(type(bits));
        var shape = Block.box(m,m,m,16-m,16-m,16-m);
        for (var side : Direction.values()) {
            var branch = branch(bits,side);
            if (branch == AECableType.NONE) continue;
            int a = inset(branch), b = 16-a;
            var arm = switch (side) {
                case WEST -> Block.box(0,a,a,8,b,b);
                case EAST -> Block.box(8,a,a,16,b,b);
                case DOWN -> Block.box(a,0,a,b,8,b);
                case UP -> Block.box(a,8,a,b,16,b);
                case NORTH -> Block.box(a,a,0,b,b,8);
                case SOUTH -> Block.box(a,a,8,b,b,16);
            };
            shape = Shapes.or(shape, arm);
        }
        return shape;
    }

    private WormholeCable() {}
}
