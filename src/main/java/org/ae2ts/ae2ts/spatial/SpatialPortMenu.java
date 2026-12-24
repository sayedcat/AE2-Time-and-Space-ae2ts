package org.ae2ts.ae2ts.spatial;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.block.*;

public final class SpatialPortMenu extends AbstractContainerMenu {
    public static final int DISMANTLE_SHELL=0;
    public static final int BUILD_MODULES=1;
    public static final int TRANSFER_PATTERNS=2;
    private final AccessPortBlockEntity host;
    private final ContainerData data;
    public SpatialPortMenu(int id,Inventory inv,RegistryFriendlyByteBuf buf){this(id,inv,inv.player.level().getBlockEntity(buf.readBlockPos()) instanceof AccessPortBlockEntity be?be:null);}
    public SpatialPortMenu(int id,Inventory inv,AccessPortBlockEntity host){
        super(SpatialRegistration.PORT.get(),id);this.host=host;
        data=host==null||inv.player.level().isClientSide?new SimpleContainerData(12):new ContainerData(){
            @Override public int get(int index){var engine=host.spatial();var cap=engine.capacity();return switch(index){
                case 0->engine.formed()?2:engine.shell()?1:0;case 1->engine.online()?1:0;case 2->cap.patterns();case 3->cap.assemblers();
                case 4,5,6,7->(int)(cap.parallel()>>>((index-4)*16))&65535;
                case 8,9,10,11->(int)(engine.activeCrafts()>>>((index-8)*16))&65535;default->0;};}
            @Override public void set(int i,int v){}
            @Override public int getCount(){return 12;}
        };
        addDataSlots(data);
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inv,9+row*9+col,8+col*18,126+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inv,col,8+col*18,184));
    }
    public int stage(){return data.get(0);}
    public boolean online(){return data.get(1)!=0;}
    public int patterns(){return data.get(2);}
    public int assemblers(){return data.get(3);}
    private long number(int start){long value=0;for(int i=0;i<4;i++)value|=(long)(data.get(start+i)&65535)<<(16*i);return value;}
    public long parallel(){return number(4);}
    public long active(){return number(8);}
    @Override public boolean clickMenuButton(Player player,int id){
        if(player.containerMenu!=this||!stillValid(player)||!(player instanceof net.minecraft.server.level.ServerPlayer server))return false;
        return switch(id){case DISMANTLE_SHELL->SpatialShellDismantle.dismantle(server,host);
            case BUILD_MODULES->SpatialModuleBuilder.build(server,host);
            case TRANSFER_PATTERNS->SpatialPatternMigration.migrate(server,host).moved()>0;
            default->false;};
    }
    @Override public boolean stillValid(Player player){return host!=null&&host.isSpatialPort()&&!host.isRemoved()&&player.level().getBlockEntity(host.getBlockPos())==host&&player.distanceToSqr(host.getBlockPos().getCenter())<=64&&SpatialAccess.mayEdit(player,host.getBlockPos());}
    @Override public ItemStack quickMoveStack(Player player,int slot){return ItemStack.EMPTY;}
}
