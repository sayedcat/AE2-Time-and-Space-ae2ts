package org.ae2ts.ae2ts.block;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.item.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.Ae2ts;

public final class SchedulerCatalog {
 public record Cell(BlockPos pos,BlockState state){}
 public record Entry(String name,List<Cell> cells){
  public Entry {var unique=new LinkedHashMap<BlockPos,Cell>();for(var c:cells)unique.put(c.pos,c);cells=List.copyOf(unique.values());}
  public net.minecraft.world.phys.AABB bounds(){double x=Double.POSITIVE_INFINITY,y=x,z=x,X=Double.NEGATIVE_INFINITY,Y=X,Z=X;for(var c:cells){x=Math.min(x,c.pos.getX());y=Math.min(y,c.pos.getY());z=Math.min(z,c.pos.getZ());X=Math.max(X,c.pos.getX()+1);Y=Math.max(Y,c.pos.getY()+1);Z=Math.max(Z,c.pos.getZ()+1);}return new net.minecraft.world.phys.AABB(x,y,z,X,Y,Z);}
 }
 private static List<Entry> entries;
 private static Cell c(BlockPos p,Block b){return new Cell(p,b.defaultBlockState());}
 public static List<Entry> entries(){if(entries!=null)return entries;var e=new ArrayList<Entry>();
 var a=new ArrayList<Cell>();for(var c:RecursiveTimeEntropyBlueprint.cells())if(!c.offset().equals(new BlockPos(0,-15,0)))a.add(c(RecursiveTimeEntropyBlueprint.orient(c.offset(),Direction.NORTH),c.block()));a.add(c(BlockPos.ZERO,AccessPortRegistration.TIME_CUBE.block().get()));a.add(c(new BlockPos(0,0,-1),Blocks.AIR));e.add(new Entry("时间阵列",List.copyOf(a)));
 a=new ArrayList<>();for(var c:org.ae2ts.ae2ts.spatial.SpatialStructure.constructionCells())a.add(c(c.offset(),c.block()));a.add(c(BlockPos.ZERO,AccessPortRegistration.SPATIAL_GEOMETRY.block().get()));e.add(new Entry("空间阵列",List.copyOf(a)));
 a=new ArrayList<>();for(var c:PhotoelectricStructure.cells())a.add(c(c.at(BlockPos.ZERO,Direction.NORTH),c.block()));for(var p:PhotoelectricStructure.aperture(BlockPos.ZERO,Direction.NORTH))a.add(c(p,Blocks.AIR));e.add(new Entry("光电照射结构",List.copyOf(a)));
 a=new ArrayList<>();for(var c:org.ae2ts.ae2ts.parity.ParityHelixStructure.cells())a.add(c(c.offset(),c.block()));e.add(new Entry("宇称左螺旋",List.copyOf(a)));
 a=new ArrayList<>();for(var c:org.ae2ts.ae2ts.ishtar.IshtarGateStructure.cells())a.add(c(c.at(BlockPos.ZERO,Direction.NORTH),c.block()));e.add(new Entry("银匙之门",List.copyOf(a)));
 a=new ArrayList<>();for(var c:org.ae2ts.ae2ts.hollow.HollowStructure.cells())a.add(c(c.at(BlockPos.ZERO,Direction.NORTH),c.block()));e.add(new Entry("几何解构立方",List.copyOf(a)));
 a=new ArrayList<>();for(var c:org.ae2ts.ae2ts.factory.FactoryStructure.cells())a.add(c(c.at(BlockPos.ZERO,Direction.NORTH),c.block()));e.add(new Entry("超时空工厂",List.copyOf(a)));
 a=new ArrayList<>();for(var c:org.ae2ts.ae2ts.cosmiceye.CosmicEyeStructure.cells())a.add(new Cell(new BlockPos(c.x(),c.y(),c.depth()),c.state()));e.add(new Entry("寰眼",List.copyOf(a)));
 a=new ArrayList<>();for(var c:UnificationStructure.cells())a.add(c(c.pos().offset(0,-10,0),c.block()));e.add(new Entry("归一方阵",List.copyOf(a)));
 a=new ArrayList<>();for(var p:org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalStructure.OFFSETS)a.add(new Cell(p,org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalStructure.expected(p)));e.add(new Entry("坍缩传送结构",List.copyOf(a)));
 a=new ArrayList<>();try(var in=SchedulerCatalog.class.getResourceAsStream("/data/ae2ts/structures_design/lithography_machine.json")){var j=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(java.util.Objects.requireNonNull(in),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();for(var raw:j.getAsJsonArray("cells")){var o=raw.getAsJsonObject();var b=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(o.get("Name").getAsString()));var s=b.defaultBlockState();if(o.has("Properties"))for(var prop:o.getAsJsonObject("Properties").entrySet())s=property(s,prop.getKey(),prop.getValue().getAsString());a.add(new Cell(new BlockPos(o.get("x").getAsInt(),o.get("y").getAsInt(),o.get("z").getAsInt()),s));}}catch(java.io.IOException ex){throw new IllegalStateException(ex);}e.add(new Entry("光刻机",List.copyOf(a)));
 return entries=List.copyOf(e);}
 private static <T extends Comparable<T>> BlockState property(BlockState s,String key,String value){var p=(net.minecraft.world.level.block.state.properties.Property<T>)s.getBlock().getStateDefinition().getProperty(key);return p==null?s:p.getValue(value).map(v->s.setValue(p,v)).orElse(s);}
 public static BlockPos orient(BlockPos p,Direction f){return switch(f){case NORTH->p;case SOUTH->new BlockPos(-p.getX(),p.getY(),-p.getZ());case EAST->new BlockPos(-p.getZ(),p.getY(),p.getX());case WEST->new BlockPos(p.getZ(),p.getY(),-p.getX());case UP->new BlockPos(p.getX(),-p.getZ(),p.getY());case DOWN->new BlockPos(p.getX(),p.getZ(),-p.getY());};}
 public static BlockState orient(BlockState s,Direction f){for(var p:s.getProperties())if(p instanceof net.minecraft.world.level.block.state.properties.DirectionProperty d){var v=s.getValue(d);var q=orient(new BlockPos(v.getStepX(),v.getStepY(),v.getStepZ()),f);var next=Direction.getNearest(q.getX(),q.getY(),q.getZ());if(d.getPossibleValues().contains(next))s=s.setValue(d,next);}for(var prop:s.getProperties())if(prop instanceof net.minecraft.world.level.block.state.properties.EnumProperty<?> raw&&raw.getValueClass()==Direction.Axis.class){var axis=(net.minecraft.world.level.block.state.properties.EnumProperty<Direction.Axis>)raw;var v=s.getValue(axis);var q=orient(v==Direction.Axis.X?new BlockPos(1,0,0):v==Direction.Axis.Y?new BlockPos(0,1,0):new BlockPos(0,0,1),f);s=s.setValue(axis,Direction.getNearest(q.getX(),q.getY(),q.getZ()).getAxis());}return s;}
 public static boolean build(ServerPlayer p,int id,Direction facing,BlockPos origin){if(id<0||id>=entries().size()||p.distanceToSqr(origin.getCenter())>144)return false;var l=p.serverLevel();var missing=new LinkedHashMap<BlockPos,BlockState>();var needs=new LinkedHashMap<Item,Integer>();
 for(var c:entries().get(id).cells){var pos=origin.offset(orient(c.pos,facing));if(l.isOutsideBuildHeight(pos)||!l.getWorldBorder().isWithinBounds(pos)||!l.hasChunkAt(pos)||!SpatialAccess.mayEdit(p,pos))return false;var target=orient(c.state,facing);var actual=l.getBlockState(pos);if(actual.equals(target))continue;if(!actual.isAir()){BuildObstructionNetwork.blocked(p,pos,target.getBlock());return false;}if(!target.isAir()){missing.put(pos,target);needs.merge(target.getBlock().asItem(),1,Integer::sum);}}
 try(var m=SchedulerMaterials.reserve(p,needs,false)){if(m==null)return false;for(var cell:entries().get(id).cells){var pos=origin.offset(orient(cell.pos,facing));var actual=l.getBlockState(pos);var target=orient(cell.state,facing);if(!actual.equals(target)&&!actual.isAir())return false;}int placed=0;for(var c:missing.entrySet()){if(!l.getBlockState(c.getKey()).isAir()||!SpatialAccess.mayEdit(p,c.getKey()))break;var snapshot=net.neoforged.neoforge.common.util.BlockSnapshot.create(l.dimension(),l,c.getKey());if(net.neoforged.neoforge.event.EventHooks.onBlockPlace(p,snapshot,Direction.UP))break;if(!l.setBlock(c.getKey(),c.getValue(),3)||!l.getBlockState(c.getKey()).equals(c.getValue()))break;m.placed(c.getValue().getBlock().asItem());placed++;}p.displayClientMessage(Component.literal("搭建 "+placed+" / "+missing.size()),true);return placed==missing.size();}}
 private SchedulerCatalog(){}
}




