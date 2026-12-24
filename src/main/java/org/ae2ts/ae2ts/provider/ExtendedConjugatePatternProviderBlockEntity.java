package org.ae2ts.ae2ts.provider;

import appeng.api.stacks.AEItemKey;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.menu.ISubMenu;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuHostLocator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public final class ExtendedConjugatePatternProviderBlockEntity extends PatternProviderBlockEntity {
    public static final int PATTERN_CAPACITY = 72;

    public ExtendedConjugatePatternProviderBlockEntity(BlockPos pos, BlockState state) {
        super(ConjugatePatternProviderRegistration.EXTENDED_ENTITY.get(), pos, state);
    }

    @Override protected PatternProviderLogic createLogic() {
        return ConjugatePatternProviderLogic.create(getMainNode(), this, PATTERN_CAPACITY);
    }

    @Override protected Item getItemFromBlockEntity() {
        return ConjugatePatternProviderRegistration.EXTENDED_ITEM.get();
    }

    @Override public AEItemKey getTerminalIcon() {
        return AEItemKey.of(ConjugatePatternProviderRegistration.EXTENDED_ITEM.get());
    }

    @Override public ItemStack getMainMenuIcon() {
        return ConjugatePatternProviderRegistration.EXTENDED_ITEM.toStack();
    }

    @Override public void openMenu(Player player, MenuHostLocator locator) {
        MenuOpener.open(ConjugatePatternProviderRegistration.EXTENDED_MENU.get(), player, locator);
    }

    @Override public boolean isVisibleInTerminal(){return getConfigManager().getSetting(appeng.api.config.Settings.PATTERN_ACCESS_TERMINAL)==appeng.api.config.YesNo.YES;}

    @Override public void returnToMainMenu(Player player, ISubMenu subMenu) {
        MenuOpener.returnTo(ConjugatePatternProviderRegistration.EXTENDED_MENU.get(), player, subMenu.getLocator());
    }
}
