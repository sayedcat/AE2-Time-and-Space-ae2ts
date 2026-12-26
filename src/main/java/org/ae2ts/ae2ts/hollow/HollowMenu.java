package org.ae2ts.ae2ts.hollow;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.block.SpatialAccess;

public final class HollowMenu extends AbstractContainerMenu {
    public static final int DISMANTLE=0;
    private final HollowBlockEntity host;
    private final ContainerData data;
    public HollowMenu(int id,Inventory inv,RegistryFriendlyByteBuf buf){this(id,inv,inv.player.level().getBlockEntity(buf.readBlockPos()) instanceof HollowBlockEntity be?be:null);}
    public HollowMenu(int id,Inventory inv,HollowBlockEntity host){
        super(HollowRegistration.MENU.get(),id);this.host=host;
        data=host==null||inv.player.level().isClientSide?new SimpleContainerData(6):new ContainerData(){
            @Override public int get(int i){return switch(i){case 0->host.formed()?1:0;case 1,2->{var p=host.provider(i==1?-1:1);yield p!=null&&p.getMainNode().isActive()?1:0;}case 3->host.hasContents()?1:0;case 4->host.ticksLeft();default->0;};}
            @Override public void set(int i,int v){}@Override public int getCount(){return 6;}
        };addDataSlots(data);
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inv,9+row*9+col,8+col*18,126+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inv,col,8+col*18,184));
    }
    public boolean legacy(){return host!=null&&host.legacy();}
    public int value(int i){return data.get(i);}
    @Override public boolean clickMenuButton(Player player,int id){
        if(!(player instanceof net.minecraft.server.level.ServerPlayer server)||!stillValid(player))return false;
        boolean changed=id==DISMANTLE&&HollowDismantler.dismantle(server,host);
        if(changed)broadcastChanges();
        return changed;
    }
    @Override public boolean stillValid(Player player){return host!=null&&!host.isRemoved()&&player.level().getBlockEntity(host.getBlockPos())==host&&player.distanceToSqr(host.getBlockPos().getCenter())<=64&&SpatialAccess.mayEdit(player,host.getBlockPos());}
    @Override public ItemStack quickMoveStack(Player player,int slot){return ItemStack.EMPTY;}
}
