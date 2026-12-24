package org.ae2ts.ae2ts.spatial;

import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGrid;
import appeng.helpers.patternprovider.PatternContainer;
import java.util.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;

public final class SpatialMigrationSources {
 public record Source(InternalInventory inventory){}
 public static List<Source> collect(IGrid grid){
  var out=new ArrayList<Source>();var seen=Collections.newSetFromMap(new IdentityHashMap<Object,Boolean>());
  for(var node:grid.getNodes())if(node.isActive())visit(node.getOwner(),grid,seen,out);
  return out;
 }
 private static void visit(Object host,IGrid grid,Set<Object> seen,List<Source> out){
  if(host==null||!seen.add(host)||host instanceof SpatialModuleBlockEntity)return;
  String name=host.getClass().getName();
  if(host instanceof appeng.blockentity.crafting.PatternProviderBlockEntity p&&p.getLogic().isBusy())return;
  if(name.startsWith("com.lumina.ae2_gvt.")&&Boolean.TRUE.equals(call(host,"isBusy")))return;
  if(host instanceof PatternContainer c){
   if(c.getGrid()==grid&&c.isVisibleInTerminal())out.add(new Source(c.getTerminalPatternInventory()));
  }else if(name.equals("com.moakiee.ae2lt.blockentity.MatrixPortBlockEntity")){
   if(call(host,"getGrid")==grid&&call(host,"getTerminalPatternInventory") instanceof InternalInventory inv)out.add(new Source(inv));
  }
  if(name.equals("cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingSystemBlockEntity")){
   Object cluster=call(host,"getCluster");Object buses=cluster==null?null:call(cluster,"getPatternBuses");
   if(buses instanceof Iterable<?> list)for(var bus:list)visit(bus,grid,seen,out);
  }
 }
 private static Object call(Object host,String method){try{return MachineReflection.call(host,method);}catch(IllegalStateException unsupported){return null;}}
 private SpatialMigrationSources(){}
}
