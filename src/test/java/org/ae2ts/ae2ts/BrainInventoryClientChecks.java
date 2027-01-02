package org.ae2ts.ae2ts;

import appeng.api.config.Settings;
import appeng.api.config.TerminalStyle;
import appeng.api.networking.GridHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.blockentity.networking.CreativeEnergyCellBlockEntity;
import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import appeng.client.gui.me.common.RepoSlot;
import appeng.client.gui.widgets.SettingToggleButton;
import appeng.core.AEConfig;
import appeng.core.definitions.AEBlocks;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.client.BrainInventoryScreen;
import org.ae2ts.ae2ts.terminal.TerminalPartitionClient;

/** Opt-in integrated-server test, only for a separate, disposable VectorSmoke world. */
@EventBusSubscriber(modid = "ae2ts", value = Dist.CLIENT)
public final class BrainInventoryClientChecks {
    private static final BlockPos POS = new BlockPos(504, 240, 500);
    private static int stage;
    private static long deadline, next;
    private static CompletableFuture<Void> work;

    private static void server(Consumer<ServerPlayer> step) {
        var mc = Minecraft.getInstance();
        var server = mc.getSingleplayerServer();
        var player = mc.player.getUUID();
        work = server.submit(() -> step.accept(server.getPlayerList().getPlayer(player)));
    }

    private static void capture(String name) throws Exception {
        try (var image = net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())) {
            image.writeToFile(Path.of("brain-" + name + ".png"));
        }
    }

    private static void checkLayout(BrainInventoryScreen screen, int columns) {
        var slots = screen.getMenu().slots.stream().filter(RepoSlot.class::isInstance).toList();
        if (screen.getYSize() != 166 || slots.size() != columns * 8 ||
                slots.stream().map(s -> s.y).distinct().count() != 8 ||
                slots.stream().map(s -> s.x).distinct().count() != columns)
            throw new AssertionError("Expected " + columns + "x8 at " + AEConfig.instance().getTerminalStyle());
        var settings = screen.children().stream().filter(SettingToggleButton.class::isInstance)
                .map(w -> ((SettingToggleButton<?>) w).getSetting()).toList();
        if (settings.contains(Settings.TERMINAL_STYLE) || !settings.contains(Settings.SORT_DIRECTION))
            throw new AssertionError("Incorrect backpack toolbar: " + settings);
    }

    @SubscribeEvent public static void frame(RenderFrameEvent.Post event) throws Exception {
        if (!Boolean.getBoolean("ae2ts.brainInventoryChecks") || stage < 0) return;
        var mc = Minecraft.getInstance();
        mc.options.pauseOnLostFocus = false;
        mc.getToasts().clear();
        try {
            if (stage == 0 && mc.screen != null && mc.getOverlay() == null) {
                stage++;
                deadline = System.nanoTime() + 180_000_000_000L;
                mc.createWorldOpenFlows().openWorld("VectorSmoke", mc::stop);
                return;
            }
            if (stage > 0 && System.nanoTime() > deadline) throw new AssertionError("Timeout in step " + stage);
            if (mc.player == null || mc.level == null || mc.getOverlay() != null || mc.level.getGameTime() < next) return;
            if (work != null) {
                if (!work.isDone()) return;
                work.join();
                work = null;
            }
            switch (stage) {
                case 1 -> {
                    mc.setScreen(null);
                    server(p -> {
                        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                        p.getInventory().clearContent();
                        if (BrainInterfaceManager.hasImplant(p)) BrainInterfaceManager.uninstall(p);
                        p.getInventory().clearContent();
                        p.setNoGravity(true);
                        p.connection.teleport(500, 240, 500, 0, 0);
                        var l = p.serverLevel();
                        l.setBlockAndUpdate(POS.below(), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
                        l.setBlockAndUpdate(POS, AEBlocks.WIRELESS_ACCESS_POINT.block().defaultBlockState());
                    });
                }
                case 2 -> server(p -> {
                    var ap = (WirelessAccessPointBlockEntity) p.level().getBlockEntity(POS);
                    var power = (CreativeEnergyCellBlockEntity) p.level().getBlockEntity(POS.below());
                    if (ap.getActionableNode().getGrid() != power.getActionableNode().getGrid())
                        GridHelper.createConnection(power.getActionableNode(), ap.getActionableNode());
                });
                case 3 -> server(p -> {
                    var ap = (WirelessAccessPointBlockEntity) p.level().getBlockEntity(POS);
                    var storage = ap.getActionableNode().getGrid().getStorageService();
                    storage.addGlobalStorageProvider(m -> m.mount(new MEStorage() {
                        public Component getDescription() { return Component.literal("Preview"); }
                        public void getAvailableStacks(KeyCounter out) {
                            int count = 0;
                            for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
                                var key = AEItemKey.of(item);
                                if (item != Items.AIR && key != null) out.add(key, ++count * 73L);
                                if (count >= 144) break;
                            }
                        }
                    }));
                    storage.invalidateCache();
                    var item = Ae2ts.BRAIN_INTERFACE.toStack();
                    new BrainInterfaceItem.LinkHandler().link(item, GlobalPos.of(p.level().dimension(), POS));
                    BrainInterfaceManager.install(p, item);
                    if (!BrainInterfaceManager.hasImplant(p)) throw new AssertionError("Install failed");
                    p.getInventory().setItem(38, new ItemStack(Items.DIAMOND_CHESTPLATE));
                    p.getInventory().setItem(40, new ItemStack(Items.SHIELD));
                    p.getInventory().setItem(25, appeng.core.definitions.AEItems.NETWORK_TOOL.stack());
                    int i = 0;
                    for (var material : new net.minecraft.world.item.Item[]{ Items.DIAMOND_PICKAXE, Items.BOW, Items.COOKED_BEEF,
                            Items.ENDER_PEARL, Items.GOLD_INGOT, Items.PISTON, Items.REDSTONE, Items.OAK_PLANKS, Items.STRING,
                            Items.DIAMOND, Items.EMERALD, Items.COAL, Items.OAK_LOG, Items.ROTTEN_FLESH, Items.RAW_COPPER }) {
                        p.getInventory().setItem(i++, new ItemStack(material, Math.min(i * 3, material.getDefaultMaxStackSize())));
                    }
                });
                case 4 -> mc.setScreen(new InventoryScreen(mc.player));
                case 5 -> server(p -> {
                    var menu = (BrainInventoryMenu) p.containerMenu;
                    if (menu.isPlayerInventorySlotLocked(25)) throw new AssertionError("Network tool locked");
                    var cells = menu.getSlots(appeng.menu.SlotSemantics.CRAFTING_GRID);
                    for (int i = 0; i < 9; i++) {
                        var item = i < 3 ? Items.OAK_PLANKS : i == 4 ? Items.IRON_INGOT : i == 7 ? Items.REDSTONE : Items.COBBLESTONE;
                        cells.get(i).set(new ItemStack(item));
                    }
                    menu.slotsChanged(p.getInventory());
                    menu.broadcastChanges();
                });
                case 6 -> {
                    var screen = (BrainInventoryScreen) mc.screen;
                    checkLayout(screen, 9);
                    var config = AEConfig.instance();
                    var original = config.getTerminalStyle();
                    try {
                        for (var style : TerminalStyle.values()) {
                            config.setTerminalStyle(style);
                            screen.resize(mc, screen.width, screen.height);
                            checkLayout(screen, 9);
                            if (config.getTerminalStyle() != style) throw new AssertionError("Changed global style");
                        }
                    } finally {
                        config.setTerminalStyle(original);
                        screen.resize(mc, screen.width, screen.height);
                    }
                }
                case 7 -> {
                    var screen = (BrainInventoryScreen) mc.screen;
                    checkLayout(screen, 9);
                    capture("expanded");
                    if (screen.getMenu().slots.stream().noneMatch(s -> s instanceof RepoSlot r && r.hasItem()))
                        throw new AssertionError("No ME entries");
                    TerminalPartitionClient.open(screen);
                    if (!TerminalPartitionClient.active(screen)) throw new AssertionError("Partition panel missing");
                }
                case 8 -> {
                    capture("partition");
                    mc.screen.onClose();
                }
                case 9 -> mc.setScreen(new InventoryScreen(mc.player));
                case 10 -> {
                    var screen = (BrainInventoryScreen) mc.screen;
                    int x = screen.getGuiLeft() + 156, y = screen.getGuiTop() + 23;
                    var toggle = screen.children().stream()
                            .filter(w -> w instanceof net.minecraft.client.gui.components.Button && w.isMouseOver(x, y))
                            .map(net.minecraft.client.gui.components.Button.class::cast).findFirst().orElseThrow();
                    if (toggle.getTooltip() != null) throw new AssertionError("Hide button still shows a tooltip");
                    screen.mouseClicked(x, y, 0);
                }
                case 11 -> {
                    if (!((BrainInventoryMenu) mc.player.containerMenu).hidden()) throw new AssertionError("Toggle not received");
                    mc.screen.onClose();
                }
                case 12 -> mc.setScreen(new InventoryScreen(mc.player));
                case 13 -> {
                    if (!((BrainInventoryMenu) mc.player.containerMenu).hidden()) throw new AssertionError("Hidden not retained");
                    capture("compact");
                    var screen = (appeng.client.gui.AEBaseScreen<?>) mc.screen;
                    screen.mouseClicked(screen.getGuiLeft() + 156, screen.getGuiTop() + 23, 0);
                }
                case 14 -> {
                    if (!(mc.screen instanceof BrainInventoryScreen)) throw new AssertionError("Reopen");
                    checkLayout((BrainInventoryScreen) mc.screen, 9);
                    mc.options.guiScale().set(4);
                    mc.resizeDisplay();
                }
                case 15 -> {
                    var screen = (BrainInventoryScreen) mc.screen;
                    var slots = screen.getMenu().slots.stream().filter(RepoSlot.class::isInstance).toList();
                    if (slots.size() >= 72 || screen.getGuiLeft() < 0) throw new AssertionError("Narrow layout did not shrink");
                    checkLayout(screen, (int) slots.stream().map(s -> s.x).distinct().count());
                    var search = ((org.ae2ts.ae2ts.mixin.TerminalPartitionToolbarAccessor) (Object) screen).ae2ts$searchField();
                    if (search.getX() + search.getWidth() > screen.getGuiLeft() + slots.getLast().x + 16)
                        throw new AssertionError("Search field overlaps toolbar");
                    capture("narrow");
                    mc.screen.onClose();
                    mc.options.guiScale().set(3);
                    mc.resizeDisplay();
                    server(p -> p.setGameMode(net.minecraft.world.level.GameType.CREATIVE));
                }
                case 16 -> mc.setScreen(new InventoryScreen(mc.player));
                case 17 -> {
                    var screen = (BrainInventoryScreen) mc.screen;
                    checkLayout(screen, 9);
                    capture("creative-expanded");
                    screen.mouseClicked(screen.getGuiLeft()+156, screen.getGuiTop()+23, 0);
                }
                case 18 -> {
                    var screen = (CreativeModeInventoryScreen) mc.screen;
                    if (mc.player.containerMenu != screen.getMenu() || screen.getCurrentPage().getVisibleTabs().isEmpty())
                        throw new AssertionError("Missing vanilla creative tabs");
                    capture("creative-tabs");
                    server(p -> {
                        if (p.containerMenu != p.inventoryMenu || !BrainInventoryHost.terminalHidden(BrainInterfaceManager.installedStack(p)))
                            throw new AssertionError("Creative inventory still has server terminal menu");
                    });
                    screen.onClose();
                }
                case 19 -> mc.setScreen(new InventoryScreen(mc.player));
                case 20 -> {
                    var screen = (CreativeModeInventoryScreen) mc.screen;
                    int x = screen.getGuiLeft()-12, y = screen.getGuiTop()+10;
                    screen.getMenu().setCarried(new ItemStack(Items.DIAMOND));
                    screen.mouseClicked(x, y, 0);
                    screen.mouseReleased(x, y, 0);
                }
                case 21 -> {
                    var screen = (CreativeModeInventoryScreen) mc.screen;
                    if (!screen.getMenu().getCarried().is(Items.DIAMOND)) throw new AssertionError("Lost cursor stack");
                    screen.getMenu().setCarried(ItemStack.EMPTY);
                    mc.options.guiScale().set(4);
                    mc.resizeDisplay();
                }
                case 22 -> {
                    var screen = (CreativeModeInventoryScreen) mc.screen;
                    capture("creative-narrow");
                    if (!screen.mouseClicked(screen.getGuiLeft()-12, screen.getGuiTop()+10, 0))
                        throw new AssertionError("Missing creative reopen button");
                }
                case 23 -> {
                    var menu = (BrainInventoryMenu) mc.player.containerMenu;
                    if (menu.hidden() || !(mc.screen instanceof BrainInventoryScreen))
                        throw new AssertionError("Creative + failed to restore ME inventory");
                    server(p -> {
                        if (!(p.containerMenu instanceof BrainInventoryMenu opened) || opened.hidden()
                                || opened.getCraftingMatrix().getStackInSlot(0).isEmpty())
                            throw new AssertionError("Lost server menu or crafting contents");
                    });
                    mc.screen.onClose();
                }
                case 24 -> mc.setScreen(new InventoryScreen(mc.player));
                case 25 -> {
                    if (!(mc.screen instanceof BrainInventoryScreen)) throw new AssertionError("Expand state not retained");
                    Files.writeString(Path.of("results.txt"), "PASS survival inventory/partition/hide/reopen/resize and creative terminal/tabs/persist/cursor/+/crafting contents");
                    stage = -1;
                    mc.stop();
                    return;
                }
            }
            System.out.println("BRAIN INVENTORY STEP " + stage + " screen=" + mc.screen);
            next = mc.level.getGameTime() + (stage == 2 ? 65 : 12);
            stage++;
        } catch (Throwable ex) {
            Files.writeString(Path.of("results.txt"), "FAILED step " + stage + " " + ex);
            ex.printStackTrace();
            stage = -1;
            mc.stop();
        }
    }
}
