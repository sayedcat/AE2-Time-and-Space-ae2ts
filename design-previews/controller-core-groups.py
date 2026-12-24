from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/controller/DeviceStructureGroups.java');s=p.read_text();i=s.index(' public static Map');s=s[:i]+''' private static Object method(Object target,String name){if(target==null)return null;for(Class<?> c=target.getClass();c!=null;c=c.getSuperclass())try{var m=c.getDeclaredMethod(name);if(m.trySetAccessible())return m.invoke(target);}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}return null;}
 public static Object core(Object owner){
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
'''+s[i:];s=s.replace('var result=new IdentityHashMap<IGridNode,Object>();','var all=new ArrayList<IGridNode>();source.forEach(all::add);var ports=new ArrayList<org.ae2ts.ae2ts.block.AccessPortBlockEntity>();for(var n:all)if(n.getOwner() instanceof org.ae2ts.ae2ts.block.AccessPortBlockEntity port&&port.isSpatialPort()&&port.spatial().formed())ports.add(port);\n  var result=new IdentityHashMap<IGridNode,Object>();');s=s.replace('for(var n:source){Object owner=n.getOwner(),id=owner;','for(var n:all){Object owner=n.getOwner(),id=owner;');s=s.replace('   result.put(n,id);','''   Object resolved=core(owner);if(resolved!=owner)id=resolved;
   if(owner instanceof BlockEntity b)for(var port:ports)if(b.getLevel()==port.getLevel()&&org.ae2ts.ae2ts.spatial.SpatialStructure.relevant(b.getBlockPos().subtract(port.getBlockPos()))){id=port;break;}
   result.put(n,id);''');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/controller/ControllerDevicesMenu.java');s=p.read_text().replace('var representative=candidate;','var representative=DeviceStructureGroups.representative(identity,candidate);');p.write_text(s)
