package org.ae2ts.ae2ts.compat.faa;

import appeng.api.networking.*;
import appeng.api.networking.security.IActionHost;
import appeng.api.stacks.AEItemKey;
import appeng.helpers.patternprovider.*;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.EnumSet;

public interface TimeForgeHost extends PatternProviderLogicHost, IInWorldGridNodeHost, IActionHost {
    TimeForgeState ae2ts$timeForge();
    @Override default BlockEntity getBlockEntity(){return (BlockEntity)this;}
    @Override default PatternProviderLogic getLogic(){return ae2ts$timeForge().logic();}
    @Override default EnumSet<Direction> getTargets(){return EnumSet.noneOf(Direction.class);}
    @Override default void saveChanges(){getBlockEntity().setChanged();}
    @Override default IGridNode getGridNode(Direction side){return ae2ts$timeForge().node();}
    @Override default IGridNode getActionableNode(){return ae2ts$timeForge().node();}
    @Override default AEItemKey getTerminalIcon(){return AEItemKey.of(ae2ts$timeForge().providerItem());}
    @Override default ItemStack getMainMenuIcon(){return getBlockEntity().getBlockState().getBlock().asItem().getDefaultInstance();}
    @Override default boolean isVisibleInTerminal(){return ae2ts$timeForge().installed()&&PatternProviderLogicHost.super.isVisibleInTerminal();}
    @Override default void openMenu(Player player,appeng.menu.locator.MenuHostLocator locator){
        if(ae2ts$timeForge().installed())appeng.menu.MenuOpener.open(TimeForgeRegistration.MENU.get(),player,appeng.menu.locator.MenuLocators.forBlockEntity(getBlockEntity()));
    }
    @Override default void returnToMainMenu(Player player,appeng.menu.ISubMenu menu){openMenu(player,menu.getLocator());}
}
