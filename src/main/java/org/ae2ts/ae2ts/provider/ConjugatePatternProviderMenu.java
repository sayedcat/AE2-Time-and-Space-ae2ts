package org.ae2ts.ae2ts.provider;

import java.util.List;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.PatternProviderMenu;
import appeng.menu.slot.FakeSlot;
import appeng.menu.guisync.GuiSync;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

public class ConjugatePatternProviderMenu extends PatternProviderMenu {
    public static final SlotSemantic MACHINE_MARKER = SlotSemantics.register("ae2ts_MACHINE_MARKER", false);
    public static final String TOGGLE_MODE = "ae2tsToggleProviderMode";

    @GuiSync(201)
    public boolean networkBridge;
    @GuiSync(202)
    public boolean structureInlet;

    private boolean refreshStructureInlet(){
        if(isServerSide())structureInlet=((ConjugatePatternProviderLogic)logic).refreshFactoryMode();
        return structureInlet;
    }
    public boolean isStructureInlet(){return structureInlet;}

    public ConjugatePatternProviderMenu(MenuType<? extends ConjugatePatternProviderMenu> type, int id,
            Inventory inventory, PatternProviderLogicHost host) {
        super(type, id, inventory, host);
        networkBridge = ((ConjugatePatternProviderLogic) logic).isNetworkBridge();
        refreshStructureInlet();
        registerClientAction(TOGGLE_MODE, this::toggleProviderMode);
        var marker = new FakeSlot(((ConjugatePatternProviderLogic) logic).getMachineMarker(), 0) {
            @Override public void set(ItemStack stack) { if(isClientSide()||!refreshStructureInlet())super.set(stack.copyWithCount(stack.isEmpty() ? 0 : 1)); }
            @Override public boolean canSetFilterTo(ItemStack stack){return (isClientSide()||!refreshStructureInlet())&&super.canSetFilterTo(stack);}
            @Override public List<Component> getCustomTooltip(ItemStack carried) {
                return List.of();
            }
        };
        addSlot(marker, MACHINE_MARKER);
        updateStructureSlot();
    }

    public boolean isNetworkBridge() { return networkBridge; }

    public void toggleProviderMode() {
        if(refreshStructureInlet())return;
        if (isClientSide()) {
            sendClientAction(TOGGLE_MODE);
        } else {
            var provider = (ConjugatePatternProviderLogic) logic;
            provider.setNetworkBridge(!provider.isNetworkBridge());
            broadcastChanges();
        }
    }

    @Override public void broadcastChanges() {
        if (isServerSide()) {networkBridge = ((ConjugatePatternProviderLogic) logic).isNetworkBridge();refreshStructureInlet();updateStructureSlot();}
        super.broadcastChanges();
    }
    private void updateStructureSlot(){
        for(var slot:getSlots(MACHINE_MARKER))((appeng.menu.slot.AppEngSlot)slot).setActive(!structureInlet);
    }
    @Override public void onServerDataSync(it.unimi.dsi.fastutil.shorts.ShortSet fields){
        super.onServerDataSync(fields);updateStructureSlot();
    }
}
