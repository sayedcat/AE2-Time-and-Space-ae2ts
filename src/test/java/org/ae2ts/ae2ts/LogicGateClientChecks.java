package org.ae2ts.ae2ts;

import appeng.api.stacks.*;
import appeng.core.definitions.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.SpacetimeLogicGateRegistration;
import org.ae2ts.ae2ts.logic.*;
import java.nio.file.*;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class LogicGateClientChecks {
    private static boolean done, opened;
    private static int stage, frames, observedStage = -1;
    private static long started, deadline;
    private static java.util.concurrent.CompletableFuture<Void> work;
    private static SpacetimeLogicGateBlockEntity host;
    private static final StringBuilder report = new StringBuilder();
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); report.append("PASS ").append(message).append('\n'); }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event) throws Exception {
        var mc = Minecraft.getInstance();
        if (done || !Boolean.getBoolean("ae2ts.logicGateChecks") || mc.getOverlay() != null) return;
        mc.options.pauseOnLostFocus = false;
        try {
            if (!opened) {
                org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1100, 760);
                check(mc.getItemRenderer().getModel(new ItemStack(SpacetimeLogicGateRegistration.ITEM.get()), null, null, 0) != mc.getModelManager().getMissingModel(), "Approved item model bakes");
                check(appeng.client.gui.style.StyleManager.loadStyleDoc("/screens/ae2ts_logic_gate.json") != null, "AE screen style loads");
                opened = true; deadline = System.nanoTime() + 180_000_000_000L;
                mc.createWorldOpenFlows().openWorld("FlowScreenCheck", mc::stop); return;
            }
            if (System.nanoTime() > deadline) throw new AssertionError("Timeout at stage " + stage);
            if (mc.level == null || mc.player == null) return;
            if (work != null) { if (!work.isDone()) return; work.join(); work = null; frames = 0; }
            if (observedStage != stage) { observedStage = stage; started = System.nanoTime(); frames = 0; }
            if (++frames < 35 || System.nanoTime() - started < 600_000_000L) return;
            if (stage == 0) {
                if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
                if (mc.screen != null) return;
                server(p -> {
                    p.closeContainer(); p.setGameMode(net.minecraft.world.level.GameType.CREATIVE); p.setNoGravity(true);
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
                    p.connection.teleport(142.5, 191, 4.5, 180, 12);
                    var level = p.serverLevel(); var pos = new BlockPos(141, 190, 0);
                    level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                    level.setBlockAndUpdate(pos, SpacetimeLogicGateRegistration.BLOCK.get().defaultBlockState());
                    level.setBlockAndUpdate(pos.west(), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
                    level.setBlockAndUpdate(pos.east(), AEBlocks.DRIVE.block().defaultBlockState());
                    var drive = (appeng.blockentity.storage.DriveBlockEntity) level.getBlockEntity(pos.east());
                    drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_4K.stack());
                    host = (SpacetimeLogicGateBlockEntity) level.getBlockEntity(pos);
                    host.markers.setItemDirect(0, new ItemStack(Items.OAK_LOG)); host.markers.setItemDirect(1, new ItemStack(Items.OAK_PLANKS));
                    host.configure(0, 0, 10); host.configure(1, 0, 64);
                }); stage = 1; return;
            }
            if (stage == 1) { rightClick(); stage = 2; return; }
            if (stage == 10) { if (mc.screen != null) return; rightClick(); stage = 11; return; }
            if (stage == 13) {
                if (mc.screen != null || !jadeStatus("online")) return;
                capture("logic-gate-jade-online.png");
                server(p -> p.serverLevel().setBlockAndUpdate(new BlockPos(140, 190, 0), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
                stage = 14; return;
            }
            if (stage == 14) {
                if (!jadeStatus("offline")) return;
                capture("logic-gate-jade-offline.png");
                server(p -> p.serverLevel().setBlockAndUpdate(new BlockPos(140, 190, 0), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState()));
                stage = 15; return;
            }
            if (stage == 15) {
                if (!jadeStatus("online")) return;
                capture("logic-gate-jade-restored.png"); done = true; finish(); return;
            }
            if (!(mc.screen instanceof SpacetimeLogicGateScreen screen)) return;
            var menu = screen.getMenu(); int x = screen.getGuiLeft(), y = screen.getGuiTop();
            var boxes = screen.children().stream().filter(c -> c instanceof EditBox).map(c -> (EditBox)c).toList();
            if (stage == 2) {
                if (!menu.online || !menu.target(0).equals("10") || !menu.target(1).equals("64")) return;
                check(menu.slots.size() == 100 && boxes.size() == 64, "32 paired rows with native ghost slots and player inventory");
                check(menu.slots.get(0).x == 10 && menu.slots.get(1).x == 164 && menu.slots.get(2).y == 60, "Both sides align on matching rows");
                check(menu.slots.get(0).getItem().is(Items.OAK_LOG) && menu.slots.get(1).getItem().is(Items.OAK_PLANKS), "Independent input and crafting markers synchronize");
                check(screen.children().stream().noneMatch(c -> c instanceof Button b && b.getMessage().getString().equals("合成")), "Craft button column is removed");
                check(screen.children().stream().anyMatch(c -> c instanceof Button b && b.visible && b.getX() == x + 92 && b.getY() == y + 42 && b.getMessage().getString().equals(">=")), "Left side retains comparison button");
                check(screen.getGuiTop() >= 0 && screen.getGuiTop() + 272 <= mc.getWindow().getGuiScaledHeight(), "Paired screen fits window");
                capture("logic-gate-menu.png");
                check(screen.children().stream().noneMatch(c -> c instanceof Button b && b.getX() == x + 118), "Middle toggle column is removed");
                check(screen.children().stream().filter(c -> c instanceof Button b && b.visible && (b.getMessage().getString().equals("√") || b.getMessage().getString().equals("×"))).count() == 6, "Only one visible switch per paired row");
                boxes.get(0).setFocused(true); boxes.get(0).setValue("12"); click(screen, x + 284, y + 50); stage = 3; return;
            }
            if (stage == 3) {
                if (menu.enabled(0) || !menu.target(0).equals("12")) return;
                check(!menu.enabled(1) && menu.enabled(2) && menu.enabled(3), "Right cross disables both halves of this pair and preserves next pair");
                capture("logic-gate-disabled.png"); click(screen, x + 284, y + 50); stage = 4; return;
            }
            if (stage == 4) {
                if (!menu.enabled(1)) return;
                check(menu.enabled(0), "Right check enables the entire paired row");
                check(screen.mouseScrolled(x + 60, y + 90, 0, -100), "Wheel scroll handled over input side");
                check(menu.slots.get(62).isActive() && menu.slots.get(63).isActive() && !menu.slots.get(0).isActive() && !menu.slots.get(1).isActive(), "One scrollbar keeps both halves on the same final row");
                var targets = appeng.integration.modules.itemlists.DropTargets.getTargets(screen);
                check(targets.size() == 12, "Only twelve visible marker slots accept JEI drops");
                check(targets.get(10).drop(new GenericStack(AEItemKey.of(Items.DIAMOND), 64)), "JEI ghost drop marks last condition");
                check(targets.get(11).drop(new GenericStack(AEItemKey.of(Items.EMERALD), 64)), "JEI ghost drop independently marks paired last output");
                boxes.get(62).setFocused(true); boxes.get(62).setValue("7");
                boxes.get(63).setFocused(true); boxes.get(63).setValue("32"); stage = 5; return;
            }
            if (stage == 5) {
                if (!menu.slots.get(62).getItem().is(Items.DIAMOND) || !menu.slots.get(63).getItem().is(Items.EMERALD) || !menu.target(62).equals("7") || !menu.target(63).equals("32")) return;
                check(menu.target(0).equals("12") && menu.target(1).equals("64"), "Editing last pair preserves first pair");
                capture("logic-gate-last-pair.png");
                click(screen, x + 310, y + 45); screen.mouseReleased(x + 310, y + 45, 0);
                check(menu.slots.get(0).isActive() && menu.slots.get(1).isActive(), "Dragging shared scrollbar returns both lists to first pair");
                click(screen, x + 104, y + 50); stage = 6; return;
            }
            if (stage == 6) {
                if (menu.rule(0) != org.ae2ts.ae2ts.request.NetworkRequestRule.EQUAL) return;
                check(menu.target(1).equals("64"), "Cycling left comparator preserves right crafting quantity");
                server(p -> { check(host.markers.getStackInSlot(62).getCount() == 1 && host.markers.getStackInSlot(63).getCount() == 1, "JEI markers store one ghost each without consuming real items"); p.closeContainer(); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY); });
                stage = 10; return;
            }
            if (stage == 11) {
                check(menu.target(0).equals("12") && menu.target(1).equals("64") && menu.enabled(0) && menu.enabled(1), "Empty hand reopens persisted paired settings");
                capture("logic-gate-final.png");
                org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),
                        (x + 284) * (double) mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth(),
                        (y + 50) * (double) mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight());
                server(p -> check(host.node.getNode().getMaxChannels() == 8
                        && !host.node.getNode().hasFlag(appeng.api.networking.GridFlags.REQUIRE_CHANNEL), "Live client world gate consumes no channel and carries eight"));
                stage = 12; return;
            }
            if (stage == 12) {
                capture("logic-gate-switch-hover.png");
                server(p -> { p.closeContainer(); p.connection.teleport(141.5, 188.88, 3.5, 180, 0); });
                mc.options.hideGui = false; stage = 13;
            }
        } catch (Throwable ex) { report.append("FAILED ").append(ex).append('\n'); ex.printStackTrace(); done = true; finish(); }
    }
    private static boolean jadeStatus(String expected) {
        var accessor = snownee.jade.impl.ObjectDataCenter.get();
        if (!(accessor instanceof snownee.jade.api.BlockAccessor block) || !block.getPosition().equals(new BlockPos(141, 190, 0))) return false;
        var data = snownee.jade.impl.ObjectDataCenter.getServerData();
        if (data == null || !expected.equals(data.getString("ae2ts:device_status"))) return false;
        var tooltip = new snownee.jade.impl.Tooltip();
        org.ae2ts.ae2ts.integration.jade.TimeMachineJadePlugin.Provider.INSTANCE.appendTooltip(tooltip, block, null);
        String label = (expected.equals("online") ? appeng.core.localization.InGameTooltip.DeviceOnline : appeng.core.localization.InGameTooltip.DeviceOffline).text().getString();
        check(tooltip.getMessage().contains(label), "Jade localized " + expected + " follows synchronized server node");
        return true;
    }
    private static void click(SpacetimeLogicGateScreen screen, int x, int y) { check(screen.mouseClicked(x, y, 0), "Native button click at " + (x - screen.getGuiLeft()) + "," + (y - screen.getGuiTop())); screen.mouseReleased(x, y, 0); }
    private static void rightClick() {
        var mc = Minecraft.getInstance(); var pos = new BlockPos(141, 190, 0);
        var hit = new net.minecraft.world.phys.BlockHitResult(pos.getCenter().add(0, 0, .5), Direction.SOUTH, pos, false);
        check(mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, hit).consumesAction(), "Real block right-click opens AE menu");
    }
    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action) {
        var mc = Minecraft.getInstance(); var uuid = mc.player.getUUID(); work = new java.util.concurrent.CompletableFuture<>();
        mc.getSingleplayerServer().execute(() -> { try { action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid)); work.complete(null); } catch (Throwable ex) { work.completeExceptionally(ex); } });
    }
    private static void capture(String name) throws Exception { var mc = Minecraft.getInstance(); try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) { image.writeToFile(Path.of(name)); } }
    private static void finish() throws Exception { Files.writeString(Path.of("logic-gate-client-result.txt"), report.toString()); Minecraft.getInstance().stop(); }
}
