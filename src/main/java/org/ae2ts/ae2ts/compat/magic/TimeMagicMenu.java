package org.ae2ts.ae2ts.compat.magic;

import appeng.menu.SlotSemantics;
import appeng.menu.guisync.GuiSync;
import appeng.menu.implementations.PatternProviderMenu;
import appeng.menu.slot.AppEngSlot;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import it.unimi.dsi.fastutil.shorts.ShortSet;

public final class TimeMagicMenu extends PatternProviderMenu {
    private final TimeMagicHost host;
    @GuiSync(200) public int page;
    @GuiSync(201) public String status="";
    public TimeMagicMenu(MenuType<? extends TimeMagicMenu> type,int id,Inventory inventory,TimeMagicHost host){
        super(type,id,inventory,host);this.host=host;
        registerClientAction("ae2tsPage",Integer.class,this::selectPage);updatePage();
    }
    @Override public boolean stillValid(Player player){return host.ae2ts$timeMagic().installed()&&!host.getBlockEntity().isRemoved()&&player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(host.getBlockEntity().getBlockPos()))<=64&&isValidMenu()&&host.getBlockEntity().getLevel()==player.level()&&player.level().getBlockEntity(host.getBlockEntity().getBlockPos())==host.getBlockEntity();}
    public int pages(){return host.ae2ts$timeMagic().capacity()/36;}
    public void selectPage(Integer next){if(next<0||next>=pages())return;if(isClientSide())sendClientAction("ae2tsPage",next);else{page=next;updatePage();broadcastChanges();}}
    public void updatePage(){var slots=getSlots(SlotSemantics.ENCODED_PATTERN);for(int i=0;i<slots.size();i++)((AppEngSlot)slots.get(i)).setActive(i/36==page);}
    @Override public void broadcastChanges(){if(isServerSide())status=host.ae2ts$timeMagic().status;super.broadcastChanges();}
    @Override public void onServerDataSync(ShortSet fields){super.onServerDataSync(fields);updatePage();}
    @Override public void clicked(int slot,int button,ClickType type,Player player){if(slot>=0&&slot<slots.size()&&!slots.get(slot).isActive())return;super.clicked(slot,button,type,player);}
    @Override public ItemStack quickMoveStack(Player player,int index){if(index<0||index>=slots.size()||!slots.get(index).isActive())return ItemStack.EMPTY;return super.quickMoveStack(player,index);}
    @Override protected boolean isValidQuickMoveDestination(Slot slot,ItemStack stack,boolean fromPlayer){return slot.isActive()&&super.isValidQuickMoveDestination(slot,stack,fromPlayer);}
    @Override public boolean canDragTo(Slot slot){return slot.isActive()&&super.canDragTo(slot);}
    @Override public boolean canTakeItemForPickAll(ItemStack stack,Slot slot){return slot.isActive()&&super.canTakeItemForPickAll(stack,slot);}
    @Override public void doAction(net.minecraft.server.level.ServerPlayer player,appeng.helpers.InventoryAction action,int slot,long id){
        if(slot<0||slot>=slots.size()||!slots.get(slot).isActive())return;
        super.doAction(player,action,slot,id);
    }
}
