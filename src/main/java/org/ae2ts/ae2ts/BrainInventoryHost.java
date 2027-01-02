package org.ae2ts.ae2ts;

import appeng.api.config.Settings;
import appeng.api.config.SortDir;
import appeng.api.config.SortOrder;
import appeng.api.config.ViewItems;
import appeng.api.implementations.menuobjects.ItemMenuHost;
import appeng.api.inventories.ISegmentedInventory;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionHost;
import appeng.api.storage.ILinkStatus;
import appeng.api.storage.ITerminalHost;
import appeng.api.storage.MEStorage;
import appeng.api.storage.SupplierStorage;
import appeng.api.util.IConfigManager;
import appeng.api.util.KeyTypeSelection;
import appeng.api.util.KeyTypeSelectionHost;
import appeng.menu.ISubMenu;
import appeng.menu.MenuOpener;
import appeng.menu.locator.ItemMenuHostLocator;
import appeng.menu.locator.MenuLocators;
import appeng.parts.reporting.CraftingTerminalPart;
import appeng.util.inv.AppEngInternalInventory;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.BlockHitResult;

/** The implant occupies no player inventory slot. Only the server resolves its bound access point. */
public final class BrainInventoryHost extends ItemMenuHost<BrainInterfaceItem>
        implements ITerminalHost, IActionHost, ISegmentedInventory, KeyTypeSelectionHost {
    private static final String ID = "ae2ts:partition_terminal";
    private static final String HIDDEN = "ae2ts:hide_terminal";
    private final AppEngInternalInventory matrix;
    private final IConfigManager settings;
    private final MEStorage storage;
    private final boolean hidden;
    private final ItemStack implant;

    static void register() {
        MenuLocators.register(Locator.class, (l, buf) -> buf.writeUUID(l.id).writeBoolean(l.hidden),
                buf -> new Locator(buf.readUUID(), buf.readBoolean()));
    }

    static boolean terminalHidden(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean(HIDDEN);
    }

    static boolean open(ServerPlayer player) {
        var stack = BrainInterfaceManager.installedStack(player);
        if (!stack.is(Ae2ts.BRAIN_INTERFACE.get()) || !player.isAlive() || player.isSpectator()) return false;
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        // When hidden, creative uses the vanilla inventory. Only the + button requests an ME menu.
        boolean expand = player.isCreative() && tag.getBoolean(HIDDEN);
        if (!tag.hasUUID(ID) || expand) {
            if (!tag.hasUUID(ID)) tag.putUUID(ID, UUID.randomUUID());
            if (expand) tag.remove(HIDDEN);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            BrainInterfaceManager.saveInstalledStack(player, stack);
            if (expand) BrainInterfaceNetwork.sync(player);
        }
        return MenuOpener.open(BrainInventoryMenu.TYPE.get(), player, new Locator(tag.getUUID(ID), tag.getBoolean(HIDDEN)));
    }

    public static final class Locator implements ItemMenuHostLocator {
        private final UUID id;
        private final boolean hidden;
        private final ItemStack icon;
        private BrainInventoryHost host;

        private Locator(UUID id, boolean hidden) {
            this.id = id;
            this.hidden = hidden;
            icon = Ae2ts.BRAIN_INTERFACE.toStack();
            CustomData.update(DataComponents.CUSTOM_DATA, icon, t -> t.putUUID(ID, id));
        }

        @Override public BlockHitResult hitResult() { return null; }

        @Override public ItemStack locateItem(Player player) {
            if (!(player instanceof ServerPlayer server)) return icon;
            var stack = BrainInterfaceManager.installedStack(server);
            if (!stack.is(Ae2ts.BRAIN_INTERFACE.get())) return ItemStack.EMPTY;
            var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            return data.hasUUID(ID) && id.equals(data.getUUID(ID)) ? stack : ItemStack.EMPTY;
        }

        @Override public <T> T locate(Player player, Class<T> type) {
            if (locateItem(player).isEmpty()) return null;
            // AE2 returns through this same locator after amount/confirmation menus.
            // Keeping the host also preserves the identity used by memory crafting.
            if (host == null) host = new BrainInventoryHost(player, this);
            return host.getPlayer() == player && host.isValid() && type.isInstance(host) ? type.cast(host) : null;
        }
    }

    private BrainInventoryHost(Player player, Locator locator) {
        super(Ae2ts.BRAIN_INTERFACE.get(), player, locator);
        implant = getItemStack();
        hidden = locator.hidden;
        settings = IConfigManager.builder(this::getItemStack)
                .registerSetting(Settings.SORT_BY, SortOrder.NAME)
                .registerSetting(Settings.VIEW_MODE, ViewItems.ALL)
                .registerSetting(Settings.SORT_DIRECTION, SortDir.ASCENDING).build();
        storage = new SupplierStorage(() -> {
            var node = getActionableNode();
            return node == null ? null : node.getGrid().getStorageService().getInventory();
        });
        matrix = player instanceof ServerPlayer server ? BrainInterfaceManager.craftingMatrix(server, implant)
                : new AppEngInternalInventory(9);
    }

    public boolean hidden() { return hidden; }

    void toggle(ServerPlayer player) {
        if (player != getPlayer() || !isValid()) return;
        CustomData.update(DataComponents.CUSTOM_DATA, implant, t -> t.putBoolean(HIDDEN, !hidden));
        saveSettings();
        if (player.isCreative() && !hidden) {
            // Creative tabs use the vanilla inventory menu on the server, never the compact AE menu.
            player.closeContainer();
            BrainInterfaceNetwork.sync(player, true);
        } else {
            BrainInterfaceNetwork.sync(player);
            open(player);
        }
    }

    void saveSettings() {
        if (getPlayer() instanceof ServerPlayer server) BrainInterfaceManager.saveInstalledStack(server, implant);
    }

    @Override public boolean isValid() {
        return !(getPlayer() instanceof ServerPlayer server)
                || server.isAlive() && !server.isSpectator() && BrainInterfaceManager.installedStack(server) == implant;
    }

    @Override public IGridNode getActionableNode() {
        if (hidden || !(getPlayer() instanceof ServerPlayer server)) return null;
        return BrainInterfaceManager.terminalNode(server, implant);
    }

    @Override public ILinkStatus getLinkStatus() {
        return getActionableNode() == null
                ? ILinkStatus.ofDisconnected(Component.translatable("message.ae2ts.brain_interface.unavailable"))
                : ILinkStatus.ofConnected();
    }

    @Override public MEStorage getInventory() { return storage; }
    @Override public IConfigManager getConfigManager() { return settings; }
    @Override public KeyTypeSelection getKeyTypeSelection() { return KeyTypeSelection.forStack(implant, type -> true); }

    @Override public InternalInventory getSubInventory(ResourceLocation id) {
        return CraftingTerminalPart.INV_CRAFTING.equals(id) ? matrix : null;
    }

    @Override public void returnToMainMenu(Player player, ISubMenu subMenu) {
        if (player == getPlayer() && isValid()) MenuOpener.returnTo(BrainInventoryMenu.TYPE.get(), player, getLocator());
    }

    @Override public ItemStack getMainMenuIcon() { return Ae2ts.BRAIN_INTERFACE.toStack(); }
}
