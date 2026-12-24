package org.ae2ts.ae2ts.terminal;

import java.util.*;
import appeng.api.implementations.blockentities.IChestOrDrive;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.parts.AEBasePart;
import appeng.parts.storagebus.StorageBusPart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;

/** Menu-only, bounded inventory reads. Never extract, insert, remount, or load a chunk. */
public final class TerminalAssociatedStorage {
 public record Row(String token,String name,String icon,String disk,int slot,String amount,String location,boolean locatable){}
 private record Hop(IGrid parent,IGridNode node,StorageBusPart bus,MEStorage mounted,IGrid child){}
 private record Candidate(IGridNode node,MEStorage storage,BlockEntity host,BlockEntity target,TerminalFlowLocation address,String icon,String disk,int slot,List<Hop> path){}
 private record Result(Candidate candidate,long amount,Row row){}
 private boolean scanning;private IGrid grid;private AEKey key;private List<Candidate> pending=List.of();private int cursor;
 private final Map<Candidate,String> tokens=new HashMap<>();
 private final List<Result> working=new ArrayList<>();private List<Result> results=List.of();private long generation,next;
 public void clear(){grid=null;key=null;pending=List.of();cursor=0;working.clear();results=List.of();next=0;scanning=false;tokens.clear();}
 public boolean update(SpacetimeInventoryTerminalPart terminal){
  var current=terminal.getMainNode().getGrid();var selected=TerminalFlowDisplay.markerKey(terminal.marker().getStackInSlot(0));
  if(!terminal.getMainNode().isActive()||current==null||selected==null){boolean changed=!results.isEmpty();clear();return changed;}
  if(current!=grid||!selected.equals(key)){clear();grid=current;key=selected;}
  long now=terminal.getLevel().getGameTime();
  if(!scanning&&now>=next){scanning=true;pending=candidates(grid,key);cursor=0;working.clear();next=now+20;}
  if(!scanning)return false;
  int end=Math.min(pending.size(),cursor+16);
  for(;cursor<end;cursor++){
   var candidate=pending.get(cursor);if(!valid(candidate,grid)||!mounted(candidate,candidate.node().getGrid())||!visible(candidate,key))continue;long amount=amount(candidate.storage(),key);if(amount<=0)continue;
   String token=tokens.computeIfAbsent(candidate,k->Long.toString(++generation));
   var a=candidate.address();String location=a.dimension()+" ["+a.pos().getX()+", "+a.pos().getY()+", "+a.pos().getZ()+"]"+(a.side()==null?"":" / "+a.side().getName());
   var row=new Row(token,candidate.target().getBlockState().getBlock().getDescriptionId(),candidate.icon(),candidate.disk(),candidate.slot(),Long.toString(amount),location,a.matches(terminal.getLevel(),candidate.icon()));
   working.add(new Result(candidate,amount,row));
  }
  if(cursor>=pending.size()){scanning=false;
   var nextResults=new ArrayList<>(working);nextResults.sort(Comparator.comparing((Result r)->r.row().location()).thenComparingInt(r->r.row().slot()));
   boolean changed=!results.equals(nextResults);results=List.copyOf(nextResults);
   tokens.keySet().retainAll(nextResults.stream().map(Result::candidate).toList());
   // An empty candidate list still refreshes at most once per second.
   pending=List.of();cursor=0;working.clear();return changed;
  }
  return false;
 }
 public List<Row> rows(){return results.stream().map(Result::row).toList();}
 public TerminalFlowLocation locate(SpacetimeInventoryTerminalPart terminal,String token){
  if(!terminal.getMainNode().isActive()||terminal.getMainNode().getGrid()!=grid||!Objects.equals(key,TerminalFlowDisplay.markerKey(terminal.marker().getStackInSlot(0))))return null;
  for(var r:results)if(r.row().token().equals(token)&&valid(r.candidate(),grid)&&visible(r.candidate(),key)&&mounted(r.candidate(),r.candidate().node().getGrid())&&amount(r.candidate().storage(),key)>0&&r.candidate().address().matches(terminal.getLevel(),r.row().icon()))return r.candidate().address();
  return null;
 }
 private static long amount(MEStorage storage,AEKey key){var contents=new KeyCounter();storage.getAvailableStacks(contents);return Math.max(0,contents.get(key));}
 private static boolean valid(Candidate c,IGrid grid){
  for(var hop:c.path()){
   if(hop.parent()!=grid||hop.node().getGrid()!=grid||!hop.node().isActive()||!isMounted(grid,hop.node(),hop.mounted())||child(hop.bus())!=hop.child())return false;
   grid=hop.child();
  }
  var l=c.host().getLevel();if(l==null||!l.hasChunkAt(c.host().getBlockPos())||l.getBlockEntity(c.host().getBlockPos())!=c.host()||c.node().getGrid()!=grid||!c.node().isActive())return false;
  var targetLevel=c.target().getLevel();return targetLevel!=null&&targetLevel.hasChunkAt(c.target().getBlockPos())&&targetLevel.getBlockEntity(c.target().getBlockPos())==c.target();
 }
 private static boolean mounted(Candidate c,IGrid grid){
  return isMounted(grid,c.node(),c.storage());
 }
 private static boolean isMounted(IGrid grid,IGridNode node,MEStorage storage){
  if(!(grid.getStorageService() instanceof TerminalStorageView view))return false;
  for(var p:view.ae2ts$storageProviders())if(p.node()==node)return p.inventories().stream().anyMatch(s->s==storage);return false;
 }
 private static boolean visible(Candidate c,AEKey key){for(var hop:c.path())if(amount(hop.mounted(),key)<=0)return false;return true;}
 private static IGrid child(StorageBusPart bus){
  var host=bus.getBlockEntity();var level=host.getLevel();
  if(level==null||!level.hasChunkAt(host.getBlockPos())||level.getBlockEntity(host.getBlockPos())!=host||bus.getHost().getPart(bus.getSide())!=bus)return null;
  var pos=host.getBlockPos().relative(bus.getSide());if(!level.hasChunkAt(pos))return null;
  var nodeHost=appeng.api.networking.GridHelper.getNodeHost(level,pos);var node=nodeHost==null?null:nodeHost.getGridNode(bus.getSide().getOpposite());
  var child=node==null||!node.isActive()?null:node.getGrid();
  return child!=null&&child.getStorageService().getInventory()==bus.getInternalHandler()?child:null;
 }
 private static List<Candidate> candidates(IGrid grid,AEKey key){
  var result=new ArrayList<Candidate>();var visited=Collections.newSetFromMap(new IdentityHashMap<MEStorage,Boolean>());
  collect(grid,key,List.of(),Collections.newSetFromMap(new IdentityHashMap<IGrid,Boolean>()),visited,result,new int[1]);return result;
 }
 private static void collect(IGrid grid,AEKey key,List<Hop> path,Set<IGrid> grids,Set<MEStorage> visited,List<Candidate> result,int[] hops){
  if(path.size()>8||grids.size()>=32||!grids.add(grid)||!(grid.getStorageService() instanceof TerminalStorageView view))return;
  for(var provider:view.ae2ts$storageProviders()){
   var node=provider.node();if(!node.isActive())continue;var owner=node.getOwner();
   BlockEntity host=owner instanceof BlockEntity b?b:owner instanceof AEBasePart part?part.getBlockEntity():null;
   if(host==null||host.getLevel()==null||!host.getLevel().hasChunkAt(host.getBlockPos())||host.getLevel().getBlockEntity(host.getBlockPos())!=host)continue;
   if(owner instanceof IChestOrDrive drive){
    for(int slot=0;slot<drive.getCellCount();slot++){
     var storage=drive.getCellInventory(slot);if(storage==null||provider.inventories().stream().noneMatch(s->s==storage)||!visited.add(storage))continue;
     var cell=drive.getCellItem(slot);result.add(candidate(node,storage,host,host,cell==null?"":BuiltInRegistries.ITEM.getKey(cell).toString(),slot,null,path));
    }
   }else if(owner instanceof StorageBusPart bus){
    var pos=host.getBlockPos().relative(bus.getSide());var l=host.getLevel();if(!l.hasChunkAt(pos))continue;var target=l.getBlockEntity(pos);if(target==null)continue;
    // Follow only the real adjacent interface network and its mounted, filtered bus inventory.
    if(bus.getInternalHandler() instanceof appeng.me.storage.NetworkStorage){
     var child=child(bus);if(child!=null&&child!=grid&&hops[0]++<64){
      var bridge=provider.inventories().stream().filter(s->amount(s,key)>0).findFirst().orElse(null);
      if(bridge!=null){var next=new ArrayList<>(path);next.add(new Hop(grid,node,bus,bridge,child));collect(child,key,List.copyOf(next),grids,visited,result,hops);}
     }continue;
    }
    for(var storage:provider.inventories())if(visited.add(storage))result.add(candidate(node,storage,host,target,"",-1,null,path));
   }else{
    for(var storage:provider.inventories())if(visited.add(storage))result.add(candidate(node,storage,host,host,"",-1,owner instanceof AEBasePart part?part.getSide():null,path));
   }
  }
 }
 private static Candidate candidate(IGridNode n,MEStorage storage,BlockEntity host,BlockEntity target,String disk,int slot,net.minecraft.core.Direction side,List<Hop> path){
  var item=side==null?target.getBlockState().getBlock().asItem():((AEBasePart)n.getOwner()).getPartItem().asItem();
  var address=new TerminalFlowLocation(target.getLevel().dimension().location(),target.getBlockPos(),side);
  return new Candidate(n,storage,host,target,address,item==Items.AIR?"":BuiltInRegistries.ITEM.getKey(item).toString(),disk,slot,path);
 }
}
