from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/controller/DeviceTickSamples.java');s=p.read_text();s=s.replace(' public static void watch(',''' private static final class Session {long start,end;final Map<IGridNode,Long> totals=new WeakHashMap<>();}
 private static final Map<appeng.api.networking.IGrid,Session> MANUAL=new WeakHashMap<>();
 public static void start(appeng.api.networking.IGrid grid,long tick){var session=MANUAL.get(grid);if(session!=null&&tick<session.end)return;session=new Session();session.start=tick;session.end=tick+600;MANUAL.put(grid,session);}
 public static int remaining(appeng.api.networking.IGrid grid,long tick){var s=MANUAL.get(grid);return s==null?0:(int)Math.max(0,(s.end-tick+19)/20);}
 public static void watch(''');s=s.replace('return node.getLevel()!=null&&WATCH.getOrDefault(node.getGrid(),Long.MIN_VALUE)>=node.getLevel().getGameTime();','return node.getLevel()!=null&&(WATCH.getOrDefault(node.getGrid(),Long.MIN_VALUE)>=node.getLevel().getGameTime()||remaining(node.getGrid(),node.getLevel().getGameTime())>0);');s=s.replace('long tick=node.getLevel().getGameTime();var a=','long tick=node.getLevel().getGameTime();var session=MANUAL.get(node.getGrid());if(session!=null&&tick<session.end)session.totals.merge(node,Math.max(0,nanos),Long::sum);var a=');s=s.replace('var a=SAMPLES.get(node);if(a==null)return -1;','var session=MANUAL.get(node.getGrid());if(session!=null){var total=session.totals.get(node);return total==null?-1:total/(double)Math.max(1,Math.min(tick,session.end)-session.start);}var a=SAMPLES.get(node);if(a==null)return -1;');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/controller/DeviceStructureGroups.java');p.write_text('''package org.ae2ts.ae2ts.controller;
import java.util.*;
import appeng.api.networking.IGridNode;
import net.minecraft.world.level.block.entity.BlockEntity;
public final class DeviceStructureGroups {
 private static Object call(Object target,String method){try{var m=target.getClass().getMethod(method);return m.getParameterCount()==0?m.invoke(target):null;}catch(ReflectiveOperationException|RuntimeException|LinkageError e){return null;}}
 public static Map<IGridNode,Object> identities(Iterable<IGridNode> source){
  var result=new IdentityHashMap<IGridNode,Object>();var controllers=new HashMap<net.minecraft.core.GlobalPos,IGridNode>();
  for(var n:source){Object owner=n.getOwner(),id=owner;
   if(owner instanceof appeng.blockentity.networking.ControllerBlockEntity b){controllers.put(net.minecraft.core.GlobalPos.of(b.getLevel().dimension(),b.getBlockPos()),n);}
   else if(owner instanceof appeng.me.cluster.IAEMultiBlock<?> multi&&multi.getCluster()!=null)id=multi.getCluster();
   else if(owner instanceof BlockEntity){
    for(String name:List.of("getController","getMaster","getMainBlockEntity","getCluster","getMultiblock")){
     Object candidate=call(owner,name);if(candidate!=null&&candidate!=owner&&(candidate instanceof BlockEntity||candidate instanceof appeng.me.cluster.IAECluster)){id=candidate;break;}
    }
   }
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
''')
p=Path('src/main/java/org/ae2ts/ae2ts/controller/ControllerDevicesMenu.java');s=p.read_text();s=s.replace('@GuiSync(0) public String rows','@GuiSync(3) public int sampleSeconds;\n @GuiSync(0) public String rows');s=s.replace('registerClientAction("page",','registerClientAction("sample",this::sample);registerClientAction("page",');i=s.index(' public void page(');s=s[:i]+''' public void sample(){if(isClientSide()){sendClientAction("sample");return;}if(!authorized())return;var grid=host.getMainNode().getGrid();if(grid!=null)DeviceTickSamples.start(grid,host.getLevel().getGameTime());refreshed=Long.MIN_VALUE;broadcastChanges();}
'''+s[i:];s=s.replace('DeviceTickSamples.watch(grid,now);','DeviceTickSamples.watch(grid,now);sampleSeconds=DeviceTickSamples.remaining(grid,now);');s=s.replace(' for(var candidate:grid.getNodes()){',' var identities=DeviceStructureGroups.identities(grid.getNodes());\n for(var candidate:grid.getNodes()){');s=s.replace('Object owner=candidate.getOwner();Object identity=owner;','Object owner=candidate.getOwner();Object identity=identities.get(candidate);');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/controller/ControllerDevicesScreen.java');s=p.read_text(encoding='utf-8');s=s.replace('g.drawString(font,"超时空控制器 · 网络设备",12,12,0xff413f54,false);','g.drawString(font,"超时空控制器 · 网络设备",12,12,0xff413f54,false);g.fill(imageWidth-120,8,imageWidth-10,28,0xffadb0c4);g.drawString(font,menu.sampleSeconds>0?"采样中 "+menu.sampleSeconds+"s":"手动采样 30s",imageWidth-114,14,0xff413f54,false);');s=s.replace('double x=mx-leftPos,y=my-topPos;','double x=mx-leftPos,y=my-topPos;if(b==0&&x>=imageWidth-120&&x<imageWidth-10&&y>=8&&y<28){menu.sample();return true;}');s=s.replace('近20刻 AE调度耗时 / 50ms刻预算；不含独立世界tick','AE调度耗时 / 50ms刻预算；手动采样保留30s均值');p.write_text(s,encoding='utf-8')
