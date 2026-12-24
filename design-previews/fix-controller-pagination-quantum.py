from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/controller/ControllerDevicesScreen.java');s=p.read_text(encoding='utf-8');s=s.replace('g.drawString(font,"‹ 上页       "+(menu.page+1)+" / "+menu.pages+"       下页 ›",12,267,0xff413f54,false);','g.drawString(font,"‹ 上页",16,267,0xff413f54,false);g.drawString(font,(menu.page+1)+" / "+menu.pages,imageWidth/2-20,267,0xff413f54,false);g.drawString(font,"下页 ›",imageWidth-66,267,0xff413f54,false);');s=s.replace('if(b==0&&y>=262&&y<282){menu.page(x<imageWidth/2?-1:1);return true;}','if(b==0&&y>=262&&y<282){if(x>=10&&x<86)menu.page(-1);else if(x>=imageWidth-86&&x<imageWidth-10)menu.page(1);else return super.mouseClicked(mx,my,b);return true;}');p.write_text(s,encoding='utf-8')
p=Path('src/main/java/org/ae2ts/ae2ts/controller/ControllerDevicesMenu.java');s=p.read_text();s=s.replace('for(var node:grid.getNodes()){','''var grouped=new java.util.IdentityHashMap<Object,appeng.api.networking.IGridNode>();
 var costs=new java.util.IdentityHashMap<Object,Double>();
 for(var candidate:grid.getNodes()){
  Object owner=candidate.getOwner();Object identity=owner;
  if(owner instanceof appeng.blockentity.qnb.QuantumBridgeBlockEntity quantum&&quantum.getCluster()!=null)identity=quantum.getCluster();
  var representative=candidate;
  if(identity instanceof appeng.me.cluster.implementations.QuantumCluster cluster&&cluster.getActionableNode()!=null)representative=cluster.getActionableNode();
  grouped.putIfAbsent(identity,representative);
  double cost=DeviceTickSamples.average(candidate,now);if(cost>=0)costs.merge(identity,cost,Double::sum);
 }
 for(var group:grouped.entrySet()){
  var node=group.getValue();''').replace('DeviceTickSamples.average(node,now),node.isActive()','costs.getOrDefault(group.getKey(),-1d),node.isActive()');p.write_text(s)
