package org.ae2ts.ae2ts.io;

import appeng.api.config.*;
import appeng.api.inventories.ISegmentedInventory;
import appeng.api.util.IConfigManager;
import appeng.menu.SlotSemantics;
import appeng.menu.guisync.GuiSync;
import appeng.menu.implementations.UpgradeableMenu;
import appeng.menu.slot.OutputSlot;
import appeng.menu.slot.RestrictedInputSlot;
import net.minecraft.world.entity.player.Inventory;

public final class SpacetimeIOPortMenu extends UpgradeableMenu<SpacetimeIOPortBlockEntity> {
    @GuiSync(2) public FullnessMode fullMode=FullnessMode.EMPTY;
    @GuiSync(3) public OperationMode operationMode=OperationMode.EMPTY;
    @GuiSync(100) public boolean blacklist=true;
    @GuiSync(101) public long transferRate=1_000_000;
    public SpacetimeIOPortMenu(int id,Inventory player,SpacetimeIOPortBlockEntity host){
        super(SpacetimeIOPortRegistration.MENU.get(),id,player,host);
        registerClientAction("ioBlacklist",Boolean.class,this::setBlacklist);
    }
    public void setBlacklist(boolean value){
        if(isClientSide()){sendClientAction("ioBlacklist",value);return;}
        if(getPlayer().containerMenu!=this||!stillValid(getPlayer()))return;
        getHost().setBlacklist(value);broadcastChanges();
    }
    @Override public void broadcastChanges(){
        if(isServerSide()){blacklist=getHost().blacklist();transferRate=getHost().transferRate();}
        super.broadcastChanges();
    }
    @Override protected void setupConfig(){
        var cells=getHost().getSubInventory(ISegmentedInventory.CELLS);
        for(int i=0;i<6;i++)addSlot(new RestrictedInputSlot(RestrictedInputSlot.PlacableItemType.STORAGE_CELLS,cells,i),SlotSemantics.MACHINE_INPUT);
        for(int i=0;i<6;i++)addSlot(new OutputSlot(cells,6+i,RestrictedInputSlot.PlacableItemType.STORAGE_CELLS.icon),SlotSemantics.MACHINE_OUTPUT);
        for(int i=0;i<SpacetimeIOPortBlockEntity.FILTER_SLOTS;i++)addSlot(new appeng.menu.slot.FakeSlot(getHost().filters(),i){
            @Override public void set(net.minecraft.world.item.ItemStack stack){
                if(isClientSide()||getPlayer().containerMenu==SpacetimeIOPortMenu.this&&stillValid(getPlayer()))super.set(stack.isEmpty()?stack:stack.copyWithCount(1));
            }
            @Override public void increase(net.minecraft.world.item.ItemStack stack){set(stack);}
            @Override public void decrease(net.minecraft.world.item.ItemStack stack){set(net.minecraft.world.item.ItemStack.EMPTY);}
        },SlotSemantics.CONFIG);
    }
    @Override protected void loadSettingsFromHost(IConfigManager manager){
        fullMode=manager.getSetting(Settings.FULLNESS_MODE);operationMode=manager.getSetting(Settings.OPERATION_MODE);
        setRedStoneMode(manager.getSetting(Settings.REDSTONE_CONTROLLED));
    }
}
