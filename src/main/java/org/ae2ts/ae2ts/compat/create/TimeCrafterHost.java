package org.ae2ts.ae2ts.compat.create;

import appeng.api.networking.*;
import appeng.api.networking.security.IActionHost;
import appeng.api.stacks.AEItemKey;
import appeng.helpers.patternprovider.*;
import appeng.menu.*;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.EnumSet;

public interface TimeCrafterHost extends PatternProviderLogicHost, IInWorldGridNodeHost, IActionHost {
    TimeCrafterState ae2ts$timeCrafter();
    @Override default BlockEntity getBlockEntity(){return (BlockEntity)this;}
    @Override default PatternProviderLogic getLogic(){return ae2ts$timeCrafter().logic();}
    @Override default EnumSet<Direction> getTargets(){return EnumSet.noneOf(Direction.class);}
    @Override default void saveChanges(){getBlockEntity().setChanged();}
    @Override default IGridNode getGridNode(Direction side){return ae2ts$timeCrafter().node();}
    @Override default IGridNode getActionableNode(){return ae2ts$timeCrafter().node();}
    @Override default AEItemKey getTerminalIcon(){return AEItemKey.of(ae2ts$timeCrafter().providerItem());}
    @Override default ItemStack getMainMenuIcon(){return ae2ts$timeCrafter().providerItem().getDefaultInstance();}
    @Override default boolean isVisibleInTerminal(){return ae2ts$timeCrafter().installed()&&PatternProviderLogicHost.super.isVisibleInTerminal();}
    @Override default void openMenu(Player player,appeng.menu.locator.MenuHostLocator locator){
        MenuOpener.open(TimeCrafterRegistration.MENU.get(),player,MenuLocators.forBlockEntity(getBlockEntity()));
    }
    @Override default void returnToMainMenu(Player player,ISubMenu menu){openMenu(player,menu.getLocator());}
}
