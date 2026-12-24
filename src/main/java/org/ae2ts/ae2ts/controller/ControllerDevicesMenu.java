package org.ae2ts.ae2ts.controller;
import java.util.*;
import appeng.menu.AEBaseMenu;
import appeng.menu.guisync.GuiSync;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.block.SpacetimeControllerEntity;
import org.ae2ts.ae2ts.terminal.*;
public final class ControllerDevicesMenu extends AEBaseMenu {
 private final SpacetimeControllerEntity host;private final Map<String,appeng.api.networking.IGridNode> visible=new HashMap<>();
 private final Set<String> expanded=new HashSet<>();private final Set<String> allowedGroups=new HashSet<>();
 private static final com.google.gson.Gson JSON=new com.google.gson.Gson();private long refreshed=Long.MIN_VALUE;private long serial;
 @GuiSync(3) public int sampleSeconds;@GuiSync(4) public boolean sampled;
 @GuiSync(0) public String rows="[]";@GuiSync(1) public int page;@GuiSync(2) public int pages=1;
 public record Row(String token,String name,String icon,String dimension,int x,int y,int z,int side,double nanos,boolean active,boolean header,boolean child,boolean open,int count,String group){}
 public java.util.List<Row> entries(){try{return List.of(JSON.fromJson(rows,Row[].class));}catch(RuntimeException e){return List.of();}}
 public ControllerDevicesMenu(int id,Inventory inventory,SpacetimeControllerEntity host){super(org.ae2ts.ae2ts.block.SpacetimeControllerRegistration.MENU.get(),id,inventory,host);this.host=host;registerClientAction("toggle",String.class,this::toggle);registerClientAction("sample",this::sample);registerClientAction("page",Integer.class,this::page);registerClientAction("locate",String.class,this::locate);}
 public void toggle(String key){if(isClientSide()){sendClientAction("toggle",key);return;}if(!authorized()||key==null||key.length()>256||!allowedGroups.contains(key))return;if(!expanded.remove(key))expanded.add(key);refreshed=Long.MIN_VALUE;broadcastChanges();}
 public void sample(){if(isClientSide()){sendClientAction("sample");return;}if(!authorized())return;var grid=host.getMainNode().getGrid();if(grid!=null)DeviceTickSamples.start(grid,host.getLevel().getGameTime());refreshed=Long.MIN_VALUE;broadcastChanges();}
 public void page(int direction){if(isClientSide()){sendClientAction("page",direction);return;}if(!authorized())return;page=Math.clamp(page+Integer.signum(direction),0,pages-1);refreshed=Long.MIN_VALUE;broadcastChanges();}
 private boolean authorized(){return getPlayer().containerMenu==this&&stillValid(getPlayer());}
 public void locate(String token){if(isClientSide()){sendClientAction("locate",token);return;}if(!authorized()||token==null||token.length()>32)return;var node=visible.get(token);if(node==null||host.getMainNode().getGrid()!=node.getGrid())return;var row=entries().stream().filter(r->r.token().equals(token)).findFirst().orElse(null);if(row==null)return;var target=new TerminalFlowLocation(net.minecraft.resources.ResourceLocation.parse(row.dimension()),new net.minecraft.core.BlockPos(row.x(),row.y(),row.z()),row.side()<0?null:net.minecraft.core.Direction.from3DDataValue(row.side()));var level=getPlayer().getServer().getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,target.dimension()));if(level==null||!target.matches(level,row.icon()))return;net.neoforged.neoforge.network.PacketDistributor.sendToPlayer((net.minecraft.server.level.ServerPlayer)getPlayer(),new TerminalFlowLocatorNetwork.Update(target.dimension(),target.pos(),row.side(),row.icon()));}
 @Override public void broadcastChanges(){if(isServerSide()&&stillValid(getPlayer())){long now=host.getLevel().getGameTime();if(refreshed==Long.MIN_VALUE||now-refreshed>=20){refreshed=now;update(now);}}super.broadcastChanges();}
 private void update(long now){visible.clear();var grid=host.getMainNode().getGrid();if(grid==null){rows="[]";pages=1;page=0;return;}DeviceTickSamples.watch(grid,now);sampleSeconds=DeviceTickSamples.remaining(grid,now);sampled=DeviceTickSamples.sampled(grid);var list=new ArrayList<Row>();var nodes=new HashMap<String,appeng.api.networking.IGridNode>();
 var grouped=new java.util.IdentityHashMap<Object,appeng.api.networking.IGridNode>();
 var costs=new java.util.IdentityHashMap<Object,Double>();
 var identities=DeviceStructureGroups.identities(grid.getNodes());
 for(var candidate:grid.getNodes()){
  Object owner=candidate.getOwner();Object identity=identities.get(candidate);
  if(owner instanceof appeng.blockentity.qnb.QuantumBridgeBlockEntity quantum&&quantum.getCluster()!=null)identity=quantum.getCluster();
  var representative=DeviceStructureGroups.representative(identity,candidate);
  if(identity instanceof appeng.me.cluster.implementations.QuantumCluster cluster&&cluster.getActionableNode()!=null)representative=cluster.getActionableNode();
  grouped.putIfAbsent(identity,representative);
  double cost=DeviceTickSamples.average(candidate,now);if(cost>=0)costs.merge(identity,cost,Double::sum);
 }
 for(var group:grouped.entrySet()){
  var node=group.getValue();
  Object owner=group.getKey() instanceof net.minecraft.world.level.block.entity.BlockEntity?group.getKey():node.getOwner();var part=owner instanceof appeng.parts.AEBasePart p?p:null;var be=owner instanceof net.minecraft.world.level.block.entity.BlockEntity b?b:part==null?null:part.getBlockEntity();if(be==null||be.isRemoved()||be.getLevel()==null||!be.getLevel().hasChunkAt(be.getBlockPos()))continue;
  var item=part==null?be.getBlockState().getBlock().asItem():part.getPartItem().asItem();if(item==net.minecraft.world.item.Items.AIR)continue;String token=Long.toString(++serial);var pos=be.getBlockPos();String icon=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();list.add(new Row(token,item.getDescriptionId(),icon,be.getLevel().dimension().location().toString(),pos.getX(),pos.getY(),pos.getZ(),part==null||part.getSide()==null?-1:part.getSide().get3DDataValue(),costs.getOrDefault(group.getKey(),-1d),node.isActive(),false,false,false,1,part instanceof appeng.parts.networking.CablePart?"ae2ts:all_cables":item.getDescriptionId()));nodes.put(token,node);
 }
 list.sort(Comparator.comparing(Row::dimension).thenComparingInt(Row::x).thenComparingInt(Row::y).thenComparingInt(Row::z).thenComparingInt(Row::side));var categories=new LinkedHashMap<String,List<Row>>();for(var row:list)categories.computeIfAbsent(row.group(),k->new ArrayList<>()).add(row);
 allowedGroups.clear();allowedGroups.addAll(categories.keySet());expanded.retainAll(allowedGroups);var flat=new ArrayList<Row>();
 for(var category:categories.entrySet()){
  String key=category.getKey();var members=category.getValue();var first=members.getFirst();if(members.size()==1){flat.add(first);continue;}double total=-1;for(var member:members)if(member.nanos()>=0)total=Math.max(0,total)+member.nanos();
  flat.add(new Row("",key.equals("ae2ts:all_cables")?"AE线缆":first.name(),first.icon(),"",0,0,0,-1,total,members.stream().anyMatch(Row::active),true,false,expanded.contains(key),members.size(),key));
  if(expanded.contains(key))for(var member:members)flat.add(new Row(member.token(),member.name(),member.icon(),member.dimension(),member.x(),member.y(),member.z(),member.side(),member.nanos(),member.active(),false,true,false,1,key));
 }
 pages=Math.max(1,(flat.size()+7)/8);page=Math.clamp(page,0,pages-1);var shown=flat.subList(page*8,Math.min(flat.size(),page*8+8));for(var r:shown)if(!r.header())visible.put(r.token(),nodes.get(r.token()));rows=JSON.toJson(shown);}
 @Override public boolean stillValid(Player player){return super.stillValid(player)&&!host.isRemoved()&&player.level()==host.getLevel()&&host.getLevel().getBlockEntity(host.getBlockPos())==host&&player.distanceToSqr(host.getBlockPos().getCenter())<=64&&player.level().mayInteract(player,host.getBlockPos());}
 @Override public ItemStack quickMoveStack(Player player,int i){return ItemStack.EMPTY;}
}
