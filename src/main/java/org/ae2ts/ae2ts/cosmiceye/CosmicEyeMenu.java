package org.ae2ts.ae2ts.cosmiceye;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.block.SpatialAccess;

public final class CosmicEyeMenu extends AbstractContainerMenu {
    private final CosmicEyeBlockEntity host;
    private final ContainerData data;
    public CosmicEyeMenu(int id,Inventory inv,RegistryFriendlyByteBuf buf){this(id,inv,inv.player.level().getBlockEntity(buf.readBlockPos()) instanceof CosmicEyeBlockEntity be?be:null);}
    public CosmicEyeMenu(int id,Inventory inv,CosmicEyeBlockEntity host){
        super(CosmicEyeSystems.MENU.get(),id);this.host=host;
        data=host==null||inv.player.level().isClientSide?new SimpleContainerData(3):new ContainerData(){
            public int get(int i){return switch(i){case 0->host.formed()?1:0;case 1->host.mainNode().isActive()?1:0;default->host.daytime()?1:0;};}
            public void set(int i,int value){}public int getCount(){return 3;}
        };addDataSlots(data);
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inv,9+row*9+col,8+col*18,132+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inv,col,8+col*18,190));
    }
    public int value(int i){return data.get(i);}
    @Override public boolean clickMenuButton(Player player,int id){
        if(id!=0||!(player instanceof net.minecraft.server.level.ServerPlayer server)||!stillValid(player))return false;
        boolean result=CosmicEyeOperations.dismantle(server,host);broadcastChanges();return result;
    }
    @Override public boolean stillValid(Player player){return host!=null&&!host.isRemoved()&&player.level().getBlockEntity(host.getBlockPos())==host&&player.distanceToSqr(host.getBlockPos().getCenter())<=64&&SpatialAccess.mayEdit(player,host.getBlockPos());}
    @Override public ItemStack quickMoveStack(Player player,int slot){return ItemStack.EMPTY;}
}
