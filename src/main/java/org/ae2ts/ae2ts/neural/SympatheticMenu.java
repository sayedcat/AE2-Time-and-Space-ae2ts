package org.ae2ts.ae2ts.neural;

import appeng.menu.AEBaseMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.block.SpatialAccess;

public final class SympatheticMenu extends AEBaseMenu {
    private final SympatheticBlockEntity host;
    private StorageGraphScan scan;
    private appeng.api.networking.IGrid scannedGrid;
    private long nextRefresh=Long.MIN_VALUE,lastStep=Long.MIN_VALUE;
    private int revision;
    private StorageGraph graph=StorageGraph.EMPTY;
    public StorageGraph graph(){return graph;}
    public SympatheticMenu(int id,Inventory inventory,SympatheticBlockEntity host){super(SympatheticRegistration.MENU.get(),id,inventory,host);this.host=host;}
    @Override public boolean stillValid(Player player){
        return super.stillValid(player)&&!host.isRemoved()&&player.level()==host.getLevel()
                &&player.level().getBlockEntity(host.getBlockPos())==host&&player.distanceToSqr(host.getBlockPos().getCenter())<=64
                &&SpatialAccess.mayEdit(player,host.getBlockPos());
    }
    @Override public void broadcastChanges(){
        if(isServerSide()&&getPlayer().containerMenu==this&&stillValid(getPlayer())){
            long now=host.getLevel().getGameTime();var grid=host.online()?host.node.getGrid():null;
            if(grid!=scannedGrid){scan=null;scannedGrid=grid;nextRefresh=Long.MIN_VALUE;publish(StorageGraph.EMPTY);}
            if(grid!=null&&now!=lastStep){
                lastStep=now;
                if(scan==null&&(nextRefresh==Long.MIN_VALUE||now>=nextRefresh)){scan=new StorageGraphScan(grid);nextRefresh=now+40;}
                if(scan!=null&&scan.step()){publish(scan.result());scan=null;}
            }
        }super.broadcastChanges();
    }
    private void publish(StorageGraph next){
        if(graph.equals(next)&&revision>0)return;graph=next;
        if(getPlayer() instanceof ServerPlayer player)SympatheticNetwork.send(player,containerId,++revision,next);
    }
    private int incoming=-1,totalNodes,totalLinks;
    private final java.util.List<StorageGraph.Node> stagedNodes=new java.util.ArrayList<>();
    private final java.util.List<StorageGraph.Link> stagedLinks=new java.util.ArrayList<>();
    public void receive(SympatheticNetwork.Update update){
        if(!isClientSide()||update.menu()!=containerId)return;
        if(update.nodeStart()==0&&update.linkStart()==0&&update.revision()>incoming){
            incoming=update.revision();totalNodes=update.totalNodes();totalLinks=update.totalLinks();stagedNodes.clear();stagedLinks.clear();
        }
        if(update.revision()!=incoming||update.totalNodes()!=totalNodes||update.totalLinks()!=totalLinks
                ||update.nodeStart()!=stagedNodes.size()||update.linkStart()!=stagedLinks.size())return;
        stagedNodes.addAll(update.nodes());stagedLinks.addAll(update.links());
        if(stagedNodes.size()>totalNodes||stagedLinks.size()>totalLinks){stagedNodes.clear();stagedLinks.clear();return;}
        if(stagedNodes.size()==totalNodes&&stagedLinks.size()==totalLinks){
            graph=new StorageGraph(stagedNodes,stagedLinks,update.online(),update.truncated());
        }
    }
    @Override public ItemStack quickMoveStack(Player player,int index){return ItemStack.EMPTY;}
    @Override public void removed(Player player){scan=null;super.removed(player);}
}
