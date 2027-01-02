package org.ae2ts.ae2ts.neural;

import appeng.menu.AEBaseMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.ae2ts.ae2ts.block.SpatialAccess;
import org.ae2ts.ae2ts.neural.SympatheticNetwork.Outcome;
import org.ae2ts.ae2ts.neural.SympatheticNetwork.Progress;
import java.util.List;
import java.util.Map;

public final class SympatheticMenu extends AEBaseMenu {
    private final SympatheticBlockEntity host;
    private StorageGraphScan scan;
    private appeng.api.networking.IGrid scannedGrid;
    private long nextRefresh=Long.MIN_VALUE,lastStep=Long.MIN_VALUE;
    private int revision;
    private Map<Integer, StorageGraphScan.Source> cells = Map.of();
    private CellConsolidation job;
    private Progress progress;
    private StorageGraph progressGraph;
    private StorageGraph graph=StorageGraph.EMPTY;
    public StorageGraph graph(){return graph;}
    public SympatheticMenu(int id,Inventory inventory,SympatheticBlockEntity host){
        super(SympatheticRegistration.MENU.get(),id,inventory,host);
        this.host=host;
        registerClientAction("shapeSmall", Integer.class, version -> start(version, true));
        registerClientAction("shapeLarge", Integer.class, version -> start(version, false));
    }
    public Progress progress(){return progress;}
    StorageGraph progressGraph(){return progressGraph;}
    public void shape(boolean smallFirst) {
        if (!graph.online() || graph.truncated() || graph.links().isEmpty()) return;
        if (isClientSide()) {
            if (progress != null && progress.outcome() == Outcome.RUNNING) return;
            receive(new Progress(containerId, incoming, Outcome.RUNNING, 0, List.of()));
            sendClientAction(smallFirst ? "shapeSmall" : "shapeLarge", incoming);
        } else start(revision, smallFirst);
    }
    private void start(Integer version, boolean smallFirst) {
        if (!isServerSide() || getPlayer().containerMenu != this || !stillValid(getPlayer()) || job != null) return;
        if (version == null || version != revision || !host.online() || host.node.getGrid() != scannedGrid
                || !graph.online() || graph.truncated() || graph.links().isEmpty()) {
            send(new Progress(containerId, revision, Outcome.STALE, 0, List.of()));
            return;
        }
        scan = null;
        job = new CellConsolidation(graph, cells, smallFirst);
    }
    private void send(Progress message) {
        progress = message;
        if (getPlayer() instanceof ServerPlayer player) PacketDistributor.sendToPlayer(player, message);
    }
    void receive(Progress message) {
        if (!isClientSide() || message.menu() != containerId || message.revision() != incoming) return;
        progressGraph = graph;
        progress = message;
    }
    @Override public boolean stillValid(Player player){
        return super.stillValid(player)&&!host.isRemoved()&&player.level()==host.getLevel()
                &&player.level().getBlockEntity(host.getBlockPos())==host&&player.distanceToSqr(host.getBlockPos().getCenter())<=64
                &&SpatialAccess.mayEdit(player,host.getBlockPos());
    }
    @Override public void broadcastChanges(){
        if(isServerSide()&&getPlayer().containerMenu==this&&stillValid(getPlayer())){
            long now=host.getLevel().getGameTime();var grid=host.online()?host.node.getGrid():null;
            if(grid!=scannedGrid){
                if (job != null) {
                    var last = job.report(containerId, revision, true);
                    send(new Progress(containerId, revision, Outcome.STALE, last.transfers(), List.of()));
                }
                job=null;cells=Map.of();scan=null;scannedGrid=grid;nextRefresh=Long.MIN_VALUE;publish(StorageGraph.EMPTY);
            }
            if(grid!=null&&now!=lastStep){
                lastStep=now;
                if (job != null) {
                    boolean done = job.step(grid, getActionSource());
                    if (done || now % 5 == 0) send(job.report(containerId, revision, done));
                    if (done) {
                        job = null;
                        nextRefresh = Long.MIN_VALUE;
                    }
                } else {
                    if(scan==null&&(nextRefresh==Long.MIN_VALUE||now>=nextRefresh)){scan=new StorageGraphScan(grid);nextRefresh=now+40;}
                    if(scan!=null&&scan.step()){
                        var result=scan.result();
                        cells=result.online()&&!result.truncated()?scan.cells():Map.of();
                        publish(result);
                        scan=null;
                    }
                }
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
    @Override public void removed(Player player){job=null;cells=Map.of();scan=null;super.removed(player);}
}
