package org.ae2ts.ae2ts.provider;

import appeng.api.stacks.AEItemKey;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.menu.ISubMenu;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuHostLocator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import java.util.ArrayList;
import java.util.List;

public final class ConjugatePatternProviderBlockEntity extends PatternProviderBlockEntity {
    public static final int PATTERN_CAPACITY = 36;
    private final List<ItemStack> overflowPatterns = new ArrayList<>();
    public ConjugatePatternProviderBlockEntity(BlockPos pos, BlockState state) {
        super(ConjugatePatternProviderRegistration.ENTITY.get(), pos, state);
    }

    @Override protected PatternProviderLogic createLogic() {
        return ConjugatePatternProviderLogic.create(getMainNode(), this, PATTERN_CAPACITY);
    }

    @Override public void loadTag(CompoundTag data, HolderLookup.Provider registries) {
        super.loadTag(data, registries);
        overflowPatterns.clear();
        for (var entry : data.getList("Ae2tsOverflowPatterns", Tag.TAG_COMPOUND)) {
            var stack = ItemStack.parseOptional(registries, (CompoundTag) entry);
            if (!stack.isEmpty()) overflowPatterns.add(stack);
        }
        // Preserve occupied slots from the short-lived 44-slot version when reducing capacity.
        for (var entry : data.getList(PatternProviderLogic.NBT_MEMORY_CARD_PATTERNS, Tag.TAG_COMPOUND)) {
            var item = (CompoundTag) entry;
            if (item.getInt("Slot") < PATTERN_CAPACITY) continue;
            var stack = ItemStack.parseOptional(registries, item);
            if (!stack.isEmpty()) overflowPatterns.add(stack);
        }
    }

    @Override public void saveAdditional(CompoundTag data, HolderLookup.Provider registries) {
        super.saveAdditional(data, registries);
        var overflow = new ListTag();
        for (var stack : overflowPatterns) overflow.add(stack.save(registries));
        if (!overflow.isEmpty()) data.put("Ae2tsOverflowPatterns", overflow);
    }

    @Override public void onReady() {
        super.onReady();
        if (getLevel() != null && !getLevel().isClientSide && !overflowPatterns.isEmpty()) {
            appeng.util.Platform.spawnDrops(getLevel(), getBlockPos(), List.copyOf(overflowPatterns));
            overflowPatterns.clear();
            saveChanges();
        }
    }

    @Override public void addAdditionalDrops(Level level, BlockPos pos, List<ItemStack> drops) {
        super.addAdditionalDrops(level, pos, drops);
        for (var stack : overflowPatterns) drops.add(stack.copy());
    }

    @Override public void clearContent() {
        super.clearContent();
        overflowPatterns.clear();
    }

    @Override protected Item getItemFromBlockEntity() {
        return ConjugatePatternProviderRegistration.ITEM.get();
    }

    @Override public AEItemKey getTerminalIcon() {
        return AEItemKey.of(ConjugatePatternProviderRegistration.ITEM.get());
    }

    @Override public ItemStack getMainMenuIcon() {
        return ConjugatePatternProviderRegistration.ITEM.toStack();
    }

    @Override public void openMenu(Player player, MenuHostLocator locator) {
        MenuOpener.open(ConjugatePatternProviderRegistration.MENU.get(), player, locator);
    }

    @Override public boolean isVisibleInTerminal(){return getConfigManager().getSetting(appeng.api.config.Settings.PATTERN_ACCESS_TERMINAL)==appeng.api.config.YesNo.YES;}

    @Override public void returnToMainMenu(Player player, ISubMenu subMenu) {
        MenuOpener.returnTo(ConjugatePatternProviderRegistration.MENU.get(), player, subMenu.getLocator());
    }
}
