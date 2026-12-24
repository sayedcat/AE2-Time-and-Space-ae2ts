package org.ae2ts.ae2ts.controller;
import java.util.*;
import appeng.api.networking.IGridNode;
import net.minecraft.world.level.block.entity.BlockEntity;
public final class DeviceStructureGroups {
 private static Object call(Object target,String method){try{var m=target.getClass().getMethod(method);return m.getParameterCount()==0?m.invoke(target):null;}catch(ReflectiveOperationException|RuntimeException|LinkageError e){return null;}}
 private static Object method(Object target,String name){if(target==null)return null;for(Class<?> c=target.getClass();c!=null;c=c.getSuperclass())try{var m=c.getDeclaredMethod(name);if(m.trySetAccessible())return m.invoke(target);}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}return null;}
 public static Object core(Object owner){
  if(owner instanceof appeng.me.cluster.IAECluster)for(String name:List.of("getController","getCore")){Object c=method(owner,name);if(c instanceof BlockEntity)return c;}
  Object cluster=method(owner,"eap$getSuperMatrixCluster");
  if(cluster!=null){Object core=method(cluster,"getCore");if(core instanceof BlockEntity)return core;}
  if(owner instanceof appeng.me.cluster.IAEMultiBlock<?> multi&&multi.getCluster()!=null)cluster=multi.getCluster();
  else if(cluster==null)cluster=method(owner,"getCluster");
  if(cluster!=null)for(String name:List.of("getController","getCore")){Object core=method(cluster,name);if(core instanceof BlockEntity)return core;}
  for(String name:List.of("getController","getMaster","getMainBlockEntity")){Object core=method(owner,name);if(core instanceof BlockEntity)return core;}
  return owner;
 }
 public static IGridNode representative(Object identity,IGridNode fallback){
  Object owner=core(identity);if(owner instanceof BlockEntity b&&b instanceof appeng.api.networking.IInWorldGridNodeHost host){for(var d:net.minecraft.core.Direction.values()){var n=host.getGridNode(d);if(n!=null&&n.getGrid()==fallback.getGrid())return n;}}
  if(owner instanceof appeng.api.networking.security.IActionHost host&&host.getActionableNode()!=null&&host.getActionableNode().getGrid()==fallback.getGrid())return host.getActionableNode();
  return fallback;
 }
 public static Map<IGridNode,Object> identities(Iterable<IGridNode> source){
  var all=new ArrayList<IGridNode>();source.forEach(all::add);var ports=new ArrayList<org.ae2ts.ae2ts.block.AccessPortBlockEntity>();for(var n:all)if(n.getOwner() instanceof org.ae2ts.ae2ts.block.AccessPortBlockEntity port&&port.isSpatialPort()&&port.spatial().formed())ports.add(port);
  var result=new IdentityHashMap<IGridNode,Object>();var controllers=new HashMap<net.minecraft.core.GlobalPos,IGridNode>();
  for(var n:all){Object owner=n.getOwner(),id=owner;
   if(owner instanceof appeng.blockentity.networking.ControllerBlockEntity b){controllers.put(net.minecraft.core.GlobalPos.of(b.getLevel().dimension(),b.getBlockPos()),n);}
   else if(owner instanceof appeng.me.cluster.IAEMultiBlock<?> multi&&multi.getCluster()!=null)id=multi.getCluster();
   else if(owner instanceof BlockEntity){
    for(String name:List.of("getController","getMaster","getMainBlockEntity","getCluster","getMultiblock")){
     Object candidate=call(owner,name);if(candidate!=null&&candidate!=owner&&(candidate instanceof BlockEntity||candidate instanceof appeng.me.cluster.IAECluster)){id=candidate;break;}
    }
   }
   Object resolved=core(owner);if(resolved!=owner)id=resolved;else {Object clusterCore=core(id);if(clusterCore!=id)id=clusterCore;}
   if(owner instanceof BlockEntity b)for(var port:ports)if(b.getLevel()==port.getLevel()&&org.ae2ts.ae2ts.spatial.SpatialStructure.relevant(b.getBlockPos().subtract(port.getBlockPos()))){id=port;break;}
   result.put(n,id);
  }
  var visited=new HashSet<net.minecraft.core.GlobalPos>();
  for(var entry:controllers.entrySet())if(visited.add(entry.getKey())){
   Object group=entry.getValue();var queue=new ArrayDeque<net.minecraft.core.GlobalPos>();queue.add(entry.getKey());
   while(!queue.isEmpty()){var pos=queue.remove();result.put(controllers.get(pos),group);for(var d:net.minecraft.core.Direction.values()){var next=net.minecraft.core.GlobalPos.of(pos.dimension(),pos.pos().relative(d));if(controllers.containsKey(next)&&visited.add(next))queue.add(next);}}
  }
  return result;
 }
 private DeviceStructureGroups(){}
}
