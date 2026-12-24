package org.ae2ts.ae2ts.compat.faa;

import appeng.menu.SlotSemantics;
import appeng.menu.guisync.GuiSync;
import appeng.menu.implementations.PatternProviderMenu;
import appeng.menu.slot.AppEngSlot;
import it.unimi.dsi.fastutil.shorts.ShortSet;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

public final class TimeForgePatternMenu extends PatternProviderMenu {
    private final TimeForgeHost host;
    @GuiSync(200) public int page;
    @GuiSync(201) public String status="";
    @GuiSync(202) public String returnStatus="";
    public TimeForgePatternMenu(MenuType<? extends TimeForgePatternMenu> type,int id,Inventory inventory,TimeForgeHost host){
        super(type,id,inventory,host);this.host=host;
        registerClientAction("ae2tsPage",Integer.class,this::selectPage);
        registerClientAction("ae2tsReturnNetwork",this::returnToNetwork);updatePage();
    }
    public int pages(){return host.ae2ts$timeForge().capacity()/36;}
    public void returnToNetwork(){
        if(isClientSide())sendClientAction("ae2tsReturnNetwork");
        else if(stillValid(getPlayer())){returnStatus=TimeForgeAccess.returnToNetwork(host);broadcastChanges();}
    }
    public void selectPage(Integer next){if(next<0||next>=pages())return;if(isClientSide())sendClientAction("ae2tsPage",next);else{page=next;updatePage();broadcastChanges();}}
    public void updatePage(){var patterns=getSlots(SlotSemantics.ENCODED_PATTERN);for(int i=0;i<patterns.size();i++)((AppEngSlot)patterns.get(i)).setActive(i/36==page);}
    @Override public boolean stillValid(Player player){return host.ae2ts$timeForge().installed()&&!host.getBlockEntity().isRemoved()
            &&player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(host.getBlockEntity().getBlockPos()))<=64&&super.stillValid(player);}
    @Override public void broadcastChanges(){if(isServerSide())status=host.ae2ts$timeForge().status;super.broadcastChanges();}
    @Override public void onServerDataSync(ShortSet fields){super.onServerDataSync(fields);updatePage();}
    @Override public void clicked(int slot,int button,ClickType type,Player player){if(slot>=0&&slot<slots.size()&&!slots.get(slot).isActive())return;super.clicked(slot,button,type,player);}
    @Override public ItemStack quickMoveStack(Player player,int slot){if(slot<0||slot>=slots.size()||!slots.get(slot).isActive())return ItemStack.EMPTY;return super.quickMoveStack(player,slot);}
    @Override protected boolean isValidQuickMoveDestination(Slot slot,ItemStack stack,boolean fromPlayer){return slot.isActive()&&super.isValidQuickMoveDestination(slot,stack,fromPlayer);}
    @Override public boolean canDragTo(Slot slot){return slot.isActive()&&super.canDragTo(slot);}
    @Override public boolean canTakeItemForPickAll(ItemStack stack,Slot slot){return slot.isActive()&&super.canTakeItemForPickAll(stack,slot);}
    @Override public void doAction(net.minecraft.server.level.ServerPlayer p,appeng.helpers.InventoryAction action,int slot,long id){
        if(slot<0||slot>=slots.size()||!slots.get(slot).isActive())return;super.doAction(p,action,slot,id);
    }
}
