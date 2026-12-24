package org.ae2ts.ae2ts.provider;

import appeng.menu.SlotSemantics;
import appeng.menu.guisync.GuiSync;
import appeng.menu.implementations.PatternProviderMenu;
import appeng.menu.slot.AppEngSlot;
import appeng.helpers.InventoryAction;
import it.unimi.dsi.fastutil.shorts.ShortSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ExtendedConjugatePatternProviderMenu extends ConjugatePatternProviderMenu {
    public static final int SLOTS_PER_PAGE = 36;
    public static final int PAGE_COUNT = ExtendedConjugatePatternProviderBlockEntity.PATTERN_CAPACITY / SLOTS_PER_PAGE;
    private static final String SELECT_PAGE = "ae2tsSelectPatternPage";

    @GuiSync(200)
    public int currentPage;

    public ExtendedConjugatePatternProviderMenu(MenuType<? extends ExtendedConjugatePatternProviderMenu> type,
            int id, Inventory inventory, ExtendedConjugatePatternProviderBlockEntity host) {
        super(type, id, inventory, host);
        registerClientAction(SELECT_PAGE, Integer.class, this::selectPage);
        updatePageSlots();
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public void selectPage(Integer page) {
        if (page == null || page < 0 || page >= PAGE_COUNT) return;
        if (isClientSide()) {
            sendClientAction(SELECT_PAGE, page);
        } else {
            currentPage = page;
            updatePageSlots();
            broadcastChanges();
        }
    }

    public void updatePageSlots() {
        var patterns = getSlots(SlotSemantics.ENCODED_PATTERN);
        for (int i = 0; i < patterns.size(); i++) {
            var slot = (AppEngSlot) patterns.get(i);
            boolean shown = i / SLOTS_PER_PAGE == currentPage;
            slot.setActive(shown);
        }
    }

    @Override public void onServerDataSync(ShortSet updatedFields) {
        super.onServerDataSync(updatedFields);
        updatePageSlots();
    }

    @Override public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < slots.size() && !slots.get(slotId).isActive()) return;
        super.clicked(slotId, button, clickType, player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !slots.get(index).isActive()) return ItemStack.EMPTY;
        return super.quickMoveStack(player, index);
    }

    @Override protected boolean isValidQuickMoveDestination(Slot slot, ItemStack stack, boolean fromPlayerSide) {
        return slot.isActive() && super.isValidQuickMoveDestination(slot, stack, fromPlayerSide);
    }

    @Override public boolean canDragTo(Slot slot) {
        return slot.isActive() && super.canDragTo(slot);
    }

    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.isActive() && super.canTakeItemForPickAll(stack, slot);
    }

    @Override public void doAction(ServerPlayer player, InventoryAction action, int slot, long id) {
        if (slot < 0 || slot >= slots.size() || !slots.get(slot).isActive()) return;
        super.doAction(player, action, slot, id);
    }
}
