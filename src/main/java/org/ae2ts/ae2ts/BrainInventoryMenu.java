package org.ae2ts.ae2ts;

import appeng.menu.SlotSemantics;
import appeng.menu.implementations.MenuTypeBuilder;
import appeng.menu.me.items.CraftingTermMenu;
import appeng.menu.slot.CraftingMatrixSlot;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class BrainInventoryMenu extends CraftingTermMenu {
    private static final String ID = "brain_inventory";
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Ae2ts.MOD_ID);
    public static final java.util.function.Supplier<MenuType<BrainInventoryMenu>> TYPE = MENUS.register(ID,
            () -> MenuTypeBuilder.<BrainInventoryMenu, BrainInventoryHost>create(BrainInventoryMenu::new, BrainInventoryHost.class)
                    .withMenuTitle(host -> Component.translatable("container.inventory"))
                    .buildUnregistered(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, ID)));
    private static final String TOGGLE = "toggleBrainTerminal";
    private final BrainInventoryHost host;

    static void register(IEventBus bus) {
        MENUS.register(bus);
        BrainInventoryHost.register();
    }

    public BrainInventoryMenu(int id, Inventory inventory, BrainInventoryHost host) {
        super(TYPE.get(), id, inventory, host, true);
        this.host = host;
        // Delegate to the vanilla slots so equipment restrictions (including binding) stay in effect.
        for (int i = 0; i < 4; i++) addSlot(new Equipment(inventory, 5 + i, 8, 8 + 18 * i), SlotSemantics.STORAGE);
        addSlot(new Equipment(inventory, 45, 77, 62), SlotSemantics.STORAGE);
        registerClientAction(TOGGLE, this::toggle);
    }

    public boolean hidden() { return host.hidden(); }

    public void toggle() {
        if (!getCarried().isEmpty()) return;
        if (isClientSide()) sendClientAction(TOGGLE);
        else if (getPlayer() instanceof ServerPlayer player && player.containerMenu == this && stillValid(player))
            host.toggle(player);
    }

    @Override public boolean stillValid(Player player) {
        return player == getPlayer() && super.stillValid(player) && host.isValid();
    }

    @Override public void removed(Player player) {
        super.removed(player);
        host.saveSettings();
    }

    @Override public void clearToPlayerInventory() {
        super.clearToPlayerInventory();
        if (isServerSide()) slotsChanged(getPlayerInventory());
    }

    @Override protected boolean isValidQuickMoveDestination(Slot slot, ItemStack stack, boolean fromPlayer) {
        return !(slot instanceof Equipment) && super.isValidQuickMoveDestination(slot, stack, fromPlayer);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        var slot = getSlot(index);
        boolean equipment = slot instanceof Equipment;
        boolean local = hidden() || host.getActionableNode() == null;
        if (!equipment && !(local && (slot.container == player.getInventory() || slot instanceof CraftingMatrixSlot)))
            return super.quickMoveStack(player, index);
        if (isClientSide() || !slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var stack = slot.getItem().copy();
        if (equipment || slot instanceof CraftingMatrixSlot) {
            moveItemStackTo(stack, 0, 36, false);
        } else {
            for (Slot target : getSlots(SlotSemantics.STORAGE)) {
                if (target instanceof Equipment && target.getSlotIndex() != Inventory.SLOT_OFFHAND
                        && !target.hasItem() && target.mayPlace(stack)) {
                    stack = target.safeInsert(stack);
                    break;
                }
            }
            if (!stack.isEmpty()) moveItemStackTo(stack, index < 9 ? 9 : 0, index < 9 ? 36 : 9, false);
        }
        if (stack.getCount() < slot.getItem().getCount()) slot.setByPlayer(stack);
        return ItemStack.EMPTY;
    }

    private static final class Equipment extends Slot {
        private final Slot original;

        Equipment(Inventory inventory, int vanillaSlot, int x, int y) {
            super(inventory, inventory.player.inventoryMenu.getSlot(vanillaSlot).getSlotIndex(), x, y);
            original = inventory.player.inventoryMenu.getSlot(vanillaSlot);
        }

        @Override public boolean mayPlace(ItemStack stack) { return original.mayPlace(stack); }
        @Override public boolean mayPickup(Player player) { return original.mayPickup(player); }
        @Override public int getMaxStackSize() { return original.getMaxStackSize(); }
        @Override public int getMaxStackSize(ItemStack stack) { return original.getMaxStackSize(stack); }
        @Override public void setByPlayer(ItemStack stack, ItemStack previous) { original.setByPlayer(stack, previous); }
        @Override public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() { return original.getNoItemIcon(); }
    }
}
