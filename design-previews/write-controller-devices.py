from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/controller');p.mkdir(exist_ok=True)
(p/'DeviceTickSamples.java').write_text('''package org.ae2ts.ae2ts.controller;
import appeng.api.networking.IGridNode;
import java.util.*;
public final class DeviceTickSamples {
 private static final Map<IGridNode,long[]> SAMPLES=new WeakHashMap<>();
 private static final Map<appeng.api.networking.IGrid,Long> WATCH=new WeakHashMap<>();
 public static void watch(appeng.api.networking.IGrid grid,long tick){WATCH.put(grid,tick+40);}
 public static boolean enabled(IGridNode node){return node.getLevel()!=null&&WATCH.getOrDefault(node.getGrid(),Long.MIN_VALUE)>=node.getLevel().getGameTime();}
 public static void record(IGridNode node,long nanos){long tick=node.getLevel().getGameTime();var a=SAMPLES.computeIfAbsent(node,n->new long[42]);int i=Math.floorMod(tick,20);if(a[i]!=tick){a[i]=tick;a[20+i]=0;}a[20+i]+=Math.max(0,nanos);a[40]=Math.max(a[40],nanos);a[41]=1;}
 public static double average(IGridNode node,long tick){var a=SAMPLES.get(node);if(a==null)return -1;long sum=0;for(int i=0;i<20;i++)if(tick>=a[i]&&tick-a[i]<20)sum+=a[20+i];return sum/20d;}
 private DeviceTickSamples(){}
}
''')
p=Path('src/main/java/org/ae2ts/ae2ts/mixin/ControllerDeviceTickMixin.java');p.write_text('''package org.ae2ts.ae2ts.mixin;
@org.spongepowered.asm.mixin.Mixin(appeng.me.service.TickManagerService.class)
public abstract class ControllerDeviceTickMixin {
 @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method="unsafeTickingRequest")
 private appeng.api.networking.ticking.TickRateModulation sample(appeng.me.service.helpers.TickTracker tracker,int diff,com.llamalad7.mixinextras.injector.wrapoperation.Operation<appeng.api.networking.ticking.TickRateModulation> original){
  var node=tracker.getNode();if(!org.ae2ts.ae2ts.controller.DeviceTickSamples.enabled(node))return original.call(tracker,diff);
  long start=System.nanoTime();try{return original.call(tracker,diff);}finally{org.ae2ts.ae2ts.controller.DeviceTickSamples.record(node,System.nanoTime()-start);}
 }
}
''')
p=Path('src/main/resources/ae2ts.mixins.json');s=p.read_text().replace('"mixins": [','"mixins": [\n    "ControllerDeviceTickMixin",');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/controller/ControllerDevicesMenu.java');p.write_text('''package org.ae2ts.ae2ts.controller;
import java.util.*;
import appeng.menu.AEBaseMenu;
import appeng.menu.guisync.GuiSync;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.block.SpacetimeControllerEntity;
import org.ae2ts.ae2ts.terminal.*;
public final class ControllerDevicesMenu extends AEBaseMenu {
 private final SpacetimeControllerEntity host;private final Map<String,appeng.api.networking.IGridNode> visible=new HashMap<>();
 private static final com.google.gson.Gson JSON=new com.google.gson.Gson();private long refreshed=Long.MIN_VALUE;private long serial;
 @GuiSync(0) public String rows="[]";@GuiSync(1) public int page;@GuiSync(2) public int pages=1;
 public record Row(String token,String name,String icon,String dimension,int x,int y,int z,int side,double nanos,boolean active){}
 public java.util.List<Row> entries(){try{return List.of(JSON.fromJson(rows,Row[].class));}catch(RuntimeException e){return List.of();}}
 public ControllerDevicesMenu(int id,Inventory inventory,SpacetimeControllerEntity host){super(org.ae2ts.ae2ts.block.SpacetimeControllerRegistration.MENU.get(),id,inventory,host);this.host=host;registerClientAction("page",Integer.class,this::page);registerClientAction("locate",String.class,this::locate);}
 public void page(int direction){if(isClientSide()){sendClientAction("page",direction);return;}if(!authorized())return;page=Math.clamp(page+Integer.signum(direction),0,pages-1);refreshed=Long.MIN_VALUE;broadcastChanges();}
 private boolean authorized(){return getPlayer().containerMenu==this&&stillValid(getPlayer());}
 public void locate(String token){if(isClientSide()){sendClientAction("locate",token);return;}if(!authorized()||token==null||token.length()>32)return;var node=visible.get(token);if(node==null||host.getMainNode().getGrid()!=node.getGrid())return;var row=entries().stream().filter(r->r.token().equals(token)).findFirst().orElse(null);if(row==null)return;var target=new TerminalFlowLocation(net.minecraft.resources.ResourceLocation.parse(row.dimension()),new net.minecraft.core.BlockPos(row.x(),row.y(),row.z()),row.side()<0?null:net.minecraft.core.Direction.from3DDataValue(row.side()));var level=getPlayer().getServer().getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,target.dimension()));if(level==null||!target.matches(level,row.icon()))return;net.neoforged.neoforge.network.PacketDistributor.sendToPlayer((net.minecraft.server.level.ServerPlayer)getPlayer(),new TerminalFlowLocatorNetwork.Update(target.dimension(),target.pos(),row.side(),row.icon()));}
 @Override public void broadcastChanges(){if(isServerSide()&&stillValid(getPlayer())){long now=host.getLevel().getGameTime();if(refreshed==Long.MIN_VALUE||now-refreshed>=20){refreshed=now;update(now);}}super.broadcastChanges();}
 private void update(long now){visible.clear();var grid=host.getMainNode().getGrid();if(grid==null){rows="[]";pages=1;page=0;return;}DeviceTickSamples.watch(grid,now);var list=new ArrayList<Row>();var nodes=new HashMap<String,appeng.api.networking.IGridNode>();
 for(var node:grid.getNodes()){
  Object owner=node.getOwner();var part=owner instanceof appeng.parts.AEBasePart p?p:null;var be=owner instanceof net.minecraft.world.level.block.entity.BlockEntity b?b:part==null?null:part.getBlockEntity();if(be==null||be.isRemoved()||be.getLevel()==null||!be.getLevel().hasChunkAt(be.getBlockPos()))continue;
  var item=part==null?be.getBlockState().getBlock().asItem():part.getPartItem().asItem();if(item==net.minecraft.world.item.Items.AIR)continue;String token=Long.toString(++serial);var pos=be.getBlockPos();String icon=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();list.add(new Row(token,item.getDescriptionId(),icon,be.getLevel().dimension().location().toString(),pos.getX(),pos.getY(),pos.getZ(),part==null?-1:part.getSide().get3DDataValue(),DeviceTickSamples.average(node,now),node.isActive()));nodes.put(token,node);
 }
 list.sort(Comparator.comparing(Row::dimension).thenComparingInt(Row::x).thenComparingInt(Row::y).thenComparingInt(Row::z).thenComparingInt(Row::side));pages=Math.max(1,(list.size()+7)/8);page=Math.clamp(page,0,pages-1);var shown=list.subList(page*8,Math.min(list.size(),page*8+8));for(var r:shown)visible.put(r.token(),nodes.get(r.token()));rows=JSON.toJson(shown);}
 @Override public boolean stillValid(Player player){return super.stillValid(player)&&!host.isRemoved()&&player.level()==host.getLevel()&&host.getLevel().getBlockEntity(host.getBlockPos())==host&&player.distanceToSqr(host.getBlockPos().getCenter())<=64&&player.level().mayInteract(player,host.getBlockPos());}
 @Override public ItemStack quickMoveStack(Player player,int i){return ItemStack.EMPTY;}
}
''')
