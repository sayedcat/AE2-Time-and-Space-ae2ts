package org.ae2ts.ae2ts.logic;

import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantics;
import appeng.menu.guisync.GuiSync;
import appeng.menu.slot.FakeSlot;
import appeng.util.inv.AppEngInternalInventory;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.block.SpatialAccess;
import org.ae2ts.ae2ts.block.SpacetimeLogicGateRegistration;
import org.ae2ts.ae2ts.request.NetworkRequestRule;

public final class SpacetimeLogicGateMenu extends AEBaseMenu {
    public static final appeng.menu.SlotSemantic CONDITION = SlotSemantics.register("AE2TS_LOGIC_CONDITION", false);
    public static final appeng.menu.SlotSemantic CRAFT = SlotSemantics.register("AE2TS_LOGIC_CRAFT", false);
    private final SpacetimeLogicGateBlockEntity host;
    @GuiSync(0) public String ruleData = "";
    @GuiSync(1) public boolean online;

    public SpacetimeLogicGateMenu(int id, Inventory inv, SpacetimeLogicGateBlockEntity host) {
        super(SpacetimeLogicGateRegistration.MENU.get(), id, inv, host); this.host = host;
        var markers = isClientSide() ? new AppEngInternalInventory(null, SpacetimeLogicGateBlockEntity.MARKERS, 1) : host.markers;
        for (int i = 0; i < SpacetimeLogicGateBlockEntity.MARKERS; i++)
            addSlot(new FakeSlot(markers, i) {
                @Override public void set(ItemStack stack) { if (isClientSide() || editable()) super.set(stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1)); }
                @Override public void increase(ItemStack stack) { set(stack); }
                @Override public void decrease(ItemStack stack) { set(ItemStack.EMPTY); }
            }, i % 2 == 0 ? CONDITION : CRAFT);
        createPlayerInventorySlots(inv);
        registerClientAction("logicConfigure", String.class, this::configure);
        registerClientAction("logicToggle", Integer.class, this::toggle);
    }
    private boolean editable() { return getPlayer().containerMenu == this && stillValid(getPlayer()); }
    public void configure(String value) {
        if (value == null || value.length() > 64) return;
        if (isClientSide()) { sendClientAction("logicConfigure", value); return; }
        if (!editable()) return;
        try {
            var parts = value.split(":", -1); if (parts.length != 3) return;
            host.configure(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Long.parseLong(parts[2])); broadcastChanges();
        } catch (NumberFormatException ignored) {}
    }
    public void toggle(int index) {
        if (index < 0 || index >= SpacetimeLogicGateBlockEntity.MARKERS) return;
        if (isClientSide()) { sendClientAction("logicToggle", index); return; }
        if (editable()) { host.toggle(index); broadcastChanges(); }
    }
    private String field(int index, int column, String fallback) {
        var rows = ruleData.split(";", -1); if (index < 0 || index >= rows.length) return fallback;
        var parts = rows[index].split(":", -1); return column < parts.length && !parts[column].isEmpty() ? parts[column] : fallback;
    }
    public NetworkRequestRule rule(int index) { return NetworkRequestRule.at(Integer.parseInt(field(index, 0, "2"))); }
    public String target(int index) { return field(index, 1, "0"); }
    public boolean enabled(int index) { return field(index, 2, "1").equals("1"); }
    public String status(int row) { return field(row * 2 + 1, 3, "empty"); }
    @Override public void broadcastChanges() {
        if (isServerSide() && stillValid(getPlayer())) {
            var data = new StringBuilder();
            for (int i = 0; i < SpacetimeLogicGateBlockEntity.MARKERS; i++)
                data.append(host.rule(i / 2).ordinal()).append(':').append(host.amount(i)).append(':')
                        .append(host.enabled(i) ? 1 : 0).append(':').append(host.status(i / 2)).append(';');
            ruleData = data.toString(); online = host.node.isActive();
        }
        super.broadcastChanges();
    }
    @Override public boolean stillValid(Player player) {
        return super.stillValid(player) && !host.isRemoved() && player.level() == host.getLevel()
                && player.level().getBlockEntity(host.getBlockPos()) == host
                && player.distanceToSqr(host.getBlockPos().getCenter()) <= 64 && SpatialAccess.mayEdit(player, host.getBlockPos());
    }
    @Override public void clicked(int slot, int button, ClickType type, Player player) {
        if (isClientSide() || editable()) super.clicked(slot, button, type, player);
    }
    @Override public ItemStack quickMoveStack(Player player, int slot) {
        if (slot >= SpacetimeLogicGateBlockEntity.MARKERS && slot < slots.size() && editable())
            for (int i = 0; i < SpacetimeLogicGateBlockEntity.MARKERS; i++) if (!slots.get(i).hasItem()) { slots.get(i).set(slots.get(slot).getItem()); break; }
        return ItemStack.EMPTY;
    }
}
