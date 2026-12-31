package org.ae2ts.ae2ts;

import appeng.api.networking.*;
import appeng.api.util.AECableType;
import appeng.core.definitions.AEBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.block.DenseGridBlockEntity;
import org.ae2ts.ae2ts.block.UnificationControllerEntity;
import org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class DenseGridGameTests {
    private record Line(BlockPos source, Direction direction, DenseGridBlockEntity first,
                        DenseGridBlockEntity second, List<IManagedGridNode> devices, CompoundTag saved) {}

    @GameTest(template = "empty", batch = "ripper_dense", timeoutTicks = 300)
    public static void bothBlocksCarryThirtyTwoInEveryDirection(GameTestHelper h) {
        var level = h.getLevel();
        var lines = new ArrayList<Line>();
        var ripper = UnificationSquareControllerRegistration.BLOCK.get();
        var assembly = Ae2ts.ME_INTERFACE_ASSEMBLY.get();
        for (var side : Direction.values()) {
            int i = side.get3DDataValue();
            var source = h.absolutePos(new BlockPos(3 + (i % 3) * 8, 130, 3 + (i / 3) * 8));
            level.setBlock(source, AEBlocks.CONTROLLER.block().defaultBlockState(), 3);
            level.setBlock(source.relative(side.getOpposite()), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(), 3);
            var a = source.relative(side);
            var b = a.relative(side);
            level.setBlock(a, (i % 2 == 0 ? ripper : assembly).defaultBlockState(), 3);
            level.setBlock(b, (i % 2 == 0 ? assembly : ripper).defaultBlockState(), 3);
            var first = (DenseGridBlockEntity) level.getBlockEntity(a);
            first.node().setOwningPlayerId(100 + i);
            lines.add(new Line(source, side, first, (DenseGridBlockEntity)level.getBlockEntity(b),
                    new ArrayList<>(), new CompoundTag()));
        }
        h.runAtTickTime(20, () -> {
            for (var line : lines) {
                for (var be : List.of(line.first, line.second)) {
                    for (var side : Direction.values()) {
                        h.assertTrue(GridHelper.getNodeHost(level, be.getBlockPos()) == be
                                && GridHelper.getExposedNode(level, be.getBlockPos(), side) == be.node().getNode()
                                && be.getCableConnectionType(side) == AECableType.DENSE_SMART, "Dense face " + side);
                    }
                }
                for (int i = 0; i < 33; i++) {
                    var device = GridHelper.createManagedNode(new Object(), new IGridNodeListener<Object>() {
                        @Override public void onSaveChanges(Object owner, IGridNode node) {}
                    }).setFlags(GridFlags.REQUIRE_CHANNEL).setIdlePowerUsage(0);
                    device.create(level, line.source.relative(line.direction, 3));
                    GridHelper.createConnection(line.second.node().getNode(), device.getNode());
                    line.devices.add(device);
                }
            }
        });
        h.runAtTickTime(95, () -> {
            for (var line : lines) {
                verify(h, level, line, line.first);
                line.saved.merge(line.first.saveWithoutMetadata(level.registryAccess()));
                level.removeBlock(line.first.getBlockPos(), false);
                h.assertTrue(!line.first.node().isReady() && line.first.isRemoved(), "Removed node disconnected");
            }
        });
        h.runAtTickTime(110, () -> {
            for (var line : lines) {
                var source = GridHelper.getNodeHost(level, line.source).getGridNode(line.direction);
                h.assertTrue(line.second.node().getGrid() != source.getGrid(), "Physical break split the grid");
                var pos = line.first.getBlockPos();
                level.setBlock(pos, line.first.getBlockState(), 3);
                level.getBlockEntity(pos).loadWithComponents(line.saved, level.registryAccess());
            }
        });
        h.runAtTickTime(185, () -> {
            try {
                for (var line : lines) {
                    var restored = (DenseGridBlockEntity) level.getBlockEntity(line.first.getBlockPos());
                    h.assertTrue(restored != line.first && restored.node().getNode().getOwningPlayerId()
                            == 100 + line.direction.get3DDataValue(), "Node ownership survived reload");
                    verify(h, level, line, restored);
                }
                h.succeed();
            } finally {
                for (var line : lines) line.devices.forEach(IManagedGridNode::destroy);
            }
        });
    }

    private static void verify(GameTestHelper h, ServerLevel level, Line line, DenseGridBlockEntity first) {
        var source = GridHelper.getNodeHost(level, line.source).getGridNode(line.direction);
        for (var be : List.of(first, line.second)) {
            var node = be.node().getNode();
            h.assertTrue(node.isActive() && node.getGrid() == source.getGrid() && node.getMaxChannels() == 32
                    && !node.hasFlag(GridFlags.REQUIRE_CHANNEL) && node.getUsedChannels() == 32,
                    "Dense capacity " + line.direction + " used=" + node.getUsedChannels());
            var link = node.getInWorldConnections().get(line.direction.getOpposite());
            h.assertTrue(link != null && link.getUsedChannels() == 32, "32 channels over the physical connection");
            if (be instanceof UnificationControllerEntity ripper)
                h.assertTrue(!ripper.formed() && ripper.unweaver().online(), "Unformed controller still on grid");
        }
        h.assertTrue(line.devices.stream().filter(IManagedGridNode::isActive).count() == 32, "Exactly 32 of 33 online");
    }
}
