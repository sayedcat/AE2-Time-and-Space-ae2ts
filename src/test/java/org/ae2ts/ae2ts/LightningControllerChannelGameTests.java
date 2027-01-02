package org.ae2ts.ae2ts;

import appeng.api.networking.pathing.ChannelMode;
import appeng.blockentity.networking.ControllerBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.me.service.PathingService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.block.SpacetimeControllerEntity;

/** Uses the optional addon's real channel counter without linking it in standalone tests. */
@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class LightningControllerChannelGameTests {
    @GameTest(template = "empty", batch = "ltChannels", timeoutTicks = 180)
    public static void wirelessController(GameTestHelper h) {
        verify(h, "wireless_overloaded_controller");
    }

    @GameTest(template = "empty", batch = "ltChannels", timeoutTicks = 180)
    public static void advancedWirelessController(GameTestHelper h) {
        verify(h, "advanced_wireless_overloaded_controller");
    }

    private static int count(ControllerBlockEntity controller, String method) {
        try {
            return (int) controller.getClass().getMethod(method).invoke(controller);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(method, ex);
        }
    }

    private static void verify(GameTestHelper h, String name) {
        if (!ModList.get().isLoaded("ae2lt") || !ModList.get().isLoaded("thunderbolt")) {
            h.succeed();
            return;
        }
        var pos = new BlockPos(2, 2, 2);
        var block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("ae2lt", name)).orElseThrow();
        h.setBlock(pos, block);
        h.setBlock(pos.west(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(pos.east(), AEBlocks.DRIVE.block());
        var controller = (ControllerBlockEntity) h.getBlockEntity(pos);
        var drive = (DriveBlockEntity) h.getBlockEntity(pos.east());
        h.runAtTickTime(15, () -> {
            var grid = controller.getMainNode().getGrid();
            var service = (PathingService) grid.getPathingService();
            service.setForcedChannelMode(ChannelMode.DEFAULT);
            h.runAfterDelay(40, () -> {
                int max = count(controller, "getGridMaxChannels");
                int used = count(controller, "getGridUsedChannels");
                int found = 0;
                for (var node : grid.getMachineNodes(ControllerBlockEntity.class)) {
                    if (node == controller.getGridNode()) found++;
                }
                String status = name + " default=" + used + "/" + max + " nodes=" + found
                        + " drive=" + drive.getMainNode().isActive() + " state=" + service.getControllerState();
                System.out.println("LT_CHANNELS " + status);
                h.assertTrue(max > 0 && found == 1, status);
                h.assertTrue(used == 1 && drive.getMainNode().isActive(), status);
                service.setForcedChannelMode(ChannelMode.X2);
                int doubled = count(controller, "getGridMaxChannels");
                h.assertTrue(doubled == Math.min(Integer.MAX_VALUE, 2L * max), name + " X2=" + doubled);
                service.setForcedChannelMode(ChannelMode.INFINITE);
                h.assertTrue(count(controller, "getGridMaxChannels") == -1, name + " infinite");
                service.setForcedChannelMode(ChannelMode.DEFAULT);
                h.runAfterDelay(40, () -> {
                    h.assertTrue(count(controller, "getGridMaxChannels") == max && drive.getMainNode().isActive(),
                            name + " restores finite capacity and channel routing");
                    // A conflicting spacetime controller downgrades to a cable.
                    // It must still route to the drive without increasing the displayed capacity.
                    h.setBlock(pos.east(), Ae2ts.SPACETIME_CONTROLLER.get());
                    h.setBlock(pos.east(2), AEBlocks.DRIVE.block());
                    h.runAfterDelay(40, () -> {
                        var relay = (SpacetimeControllerEntity) h.getBlockEntity(pos.east());
                        var remote = (DriveBlockEntity) h.getBlockEntity(pos.east(2));
                        int mixedMax = count(controller, "getGridMaxChannels");
                        int mixedUsed = count(controller, "getGridUsedChannels");
                        String mixed = name + " mixed=" + mixedUsed + "/" + mixedMax
                                + " relay=" + relay.fallback() + " drive=" + remote.getMainNode().isActive();
                        System.out.println("LT_CHANNELS " + mixed);
                        h.assertTrue(relay.fallback() && mixedMax == max && mixedUsed == 1
                                && remote.getMainNode().isActive(), mixed);
                        h.succeed();
                    });
                });
            });
        });
    }
}
