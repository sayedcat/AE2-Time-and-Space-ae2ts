package org.ae2ts.ae2ts.neural;

import appeng.api.implementations.blockentities.IChestOrDrive;
import appeng.api.networking.*;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.parts.AEBasePart;
import appeng.parts.storagebus.StorageBusPart;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.item.Items;
import org.ae2ts.ae2ts.terminal.TerminalStorageView;
import java.util.*;

/** Reads already-mounted inventories only. Never extracts, inserts, remounts or loads chunks. */
public final class StorageGraphScan {
    record Source(IGridNode node,MEStorage inventory,BlockEntity host,BlockEntity target,AEItemKey icon,String id,String location,int slot){}
    private final Map<Integer,Source> cells=new HashMap<>();
    Map<Integer,Source> cells(){return cells;}
    private final IGrid grid;
    private final List<Source> sources=new ArrayList<>();
    private final List<StorageGraph.Node> nodes=new ArrayList<>();
    private final List<StorageGraph.Link> links=new ArrayList<>();
    private final Map<AEKey,Integer> resources=new HashMap<>();
    private int cursor,currentStorage;
    private Iterator<it.unimi.dsi.fastutil.objects.Object2LongMap.Entry<AEKey>> contents;
    private Source current;
    private boolean truncated;
    public StorageGraphScan(IGrid grid){
        this.grid=grid;
        if(!(grid.getStorageService() instanceof TerminalStorageView table))return;
        var seen=Collections.newSetFromMap(new IdentityHashMap<MEStorage,Boolean>());
        for(var provider:table.ae2ts$storageProviders()){
            var node=provider.node();if(!node.isActive())continue;var owner=node.getOwner();
            BlockEntity host=owner instanceof BlockEntity be?be:owner instanceof AEBasePart part?part.getBlockEntity():null;
            if(!present(host))continue;
            String location=host.getLevel().dimension().location()+" ["+host.getBlockPos().getX()+", "+host.getBlockPos().getY()+", "+host.getBlockPos().getZ()+"]";
            if(owner instanceof IChestOrDrive drive){
                for(int slot=0;slot<drive.getCellCount();slot++){
                    var inventory=drive.getCellInventory(slot);var item=drive.getCellItem(slot);
                    if(inventory==null||item==null||!provider.inventories().contains(inventory)||!seen.add(inventory))continue;
                    add(new Source(node,inventory,host,host,AEItemKey.of(item),location+"/cell/"+slot,location+" #"+(slot+1),slot));
                }
            }else{
                BlockEntity target=host;
                if(owner instanceof StorageBusPart bus){
                    var pos=host.getBlockPos().relative(bus.getSide());if(!host.getLevel().hasChunkAt(pos))continue;
                    var adjacent=host.getLevel().getBlockEntity(pos);if(adjacent!=null)target=adjacent;
                }
                AEItemKey icon=target.getBlockState().getBlock().asItem()!=Items.AIR?AEItemKey.of(target.getBlockState().getBlock().asItem()):node.getVisualRepresentation();
                if(icon==null)icon=AEItemKey.of(Items.CHEST);
                int index=0;for(var inventory:provider.inventories())if(seen.add(inventory)){
                    String id=location+"/"+(owner instanceof AEBasePart part?part.getSide().getName():"block")+"/"+index++;
                    add(new Source(node,inventory,host,target,icon,id,location,-1));
                }
            }
        }
        sources.sort(Comparator.comparing(Source::id));
    }
    private void add(Source source){if(sources.size()<StorageGraph.MAX_NODES)sources.add(source);else truncated=true;}
    static boolean present(BlockEntity be){return be!=null&&!be.isRemoved()&&be.getLevel()!=null&&be.getLevel().hasChunkAt(be.getBlockPos())&&be.getLevel().getBlockEntity(be.getBlockPos())==be;}
    static Map<IGridNode,Set<MEStorage>> mounted(IGrid grid){
        var result=new IdentityHashMap<IGridNode,Set<MEStorage>>();
        if(grid.getStorageService() instanceof TerminalStorageView table)for(var p:table.ae2ts$storageProviders()){
            var inventories=Collections.newSetFromMap(new IdentityHashMap<MEStorage,Boolean>());inventories.addAll(p.inventories());result.put(p.node(),inventories);
        }return result;
    }
    private boolean valid(Source source,Map<IGridNode,Set<MEStorage>> mounted){
        if(!present(source.host)||!present(source.target)||!source.node.isActive()||source.node.getGrid()!=grid)return false;
        return mounted.getOrDefault(source.node,Set.of()).contains(source.inventory);
    }
    public boolean step(){
        long deadline=System.nanoTime()+2_000_000;int entries=512,reads=4;
        var mounted=mounted(grid);
        while(entries>0&&System.nanoTime()<deadline){
            if(contents==null){
                if(cursor>=sources.size())return true;
                if(reads--<=0)return false;
                current=sources.get(cursor++);if(!valid(current,mounted))continue;
                if(nodes.size()>=StorageGraph.MAX_NODES){truncated=true;return true;}
                currentStorage=nodes.size();nodes.add(new StorageGraph.Node(current.id,current.icon,current.icon.getDisplayName().getString(),current.location,true));
                if(current.slot>=0)cells.put(currentStorage,current);
                var available=new KeyCounter();
                try{current.inventory.getAvailableStacks(available);}catch(RuntimeException unsupported){truncated=true;}
                contents=available.iterator();
            }
            while(entries-->0&&contents.hasNext()&&System.nanoTime()<deadline){
                var entry=contents.next();if(entry.getLongValue()<=0)continue;
                Integer resource=resources.get(entry.getKey());
                if(resource==null){
                    if(nodes.size()>=StorageGraph.MAX_NODES){truncated=true;continue;}
                    resource=nodes.size();resources.put(entry.getKey(),resource);
                    nodes.add(new StorageGraph.Node("",entry.getKey(),entry.getKey().getDisplayName().getString(),"",false));
                }
                if(links.size()>=StorageGraph.MAX_LINKS){truncated=true;return true;}
                links.add(new StorageGraph.Link(currentStorage,resource,entry.getLongValue()));
            }
            if(!contents.hasNext())contents=null;
        }
        return cursor>=sources.size()&&contents==null;
    }
    public StorageGraph result(){
        // Do not publish stale inventories removed while a large scan was in progress.
        var mounted=mounted(grid);
        if(sources.stream().anyMatch(source->!valid(source,mounted)))return new StorageGraph(List.of(),List.of(),true,false);
        return new StorageGraph(nodes,links,true,truncated);
    }
}
