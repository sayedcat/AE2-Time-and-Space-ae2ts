package org.ae2ts.ae2ts.block;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.item.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.factory.FactoryStructure;
import org.ae2ts.ae2ts.hollow.HollowBlueprint;
import org.ae2ts.ae2ts.hollow.HollowStructure;
import org.ae2ts.ae2ts.ishtar.IshtarGateStructure;

public final class SchedulerCatalog {
 public record Cell(BlockPos pos,BlockState state){}
 public static final class Entry {
  private final String name;
  private final List<Cell> cells;
  private final net.minecraft.world.phys.AABB bounds;
  public String name(){return name;}
  public List<Cell> cells(){return cells;}
  public net.minecraft.world.phys.AABB bounds(){return bounds;}
  public Entry(String name,List<Cell> source){
    this.name=name;
    cells=uniqueCells(source);
    if(cells.isEmpty())throw new IllegalArgumentException("Empty scheduler blueprint");
    int x=Integer.MAX_VALUE,y=x,z=x,X=Integer.MIN_VALUE,Y=X,Z=X;
    for(var cell:cells){
        var p=cell.pos();
        x=Math.min(x,p.getX());y=Math.min(y,p.getY());z=Math.min(z,p.getZ());
        X=Math.max(X,p.getX());Y=Math.max(Y,p.getY());Z=Math.max(Z,p.getZ());
    }
    bounds=new net.minecraft.world.phys.AABB(x,y,z,X+1,Y+1,Z+1);
  }
  private static List<Cell> uniqueCells(List<Cell> cells){
    var unique=new LinkedHashMap<BlockPos,Cell>();
    for(var cell:cells)unique.put(cell.pos,cell);
    return List.copyOf(unique.values());
  }
 }
 private static volatile List<Entry> entries;
 private static Cell c(BlockPos p,Block b){return new Cell(p,b.defaultBlockState());}
 public static List<Entry> entries(){if(entries!=null)return entries;var e=new ArrayList<Entry>();
 var a=new ArrayList<Cell>();for(var c:RecursiveTimeEntropyBlueprint.cells())if(!c.offset().equals(RecursiveTimeEntropyBlueprint.REAR))a.add(c(RecursiveTimeEntropyBlueprint.orient(c.offset(),Direction.NORTH),c.block()));a.add(c(BlockPos.ZERO,AccessPortRegistration.TIME_CUBE.block().get()));a.add(c(new BlockPos(0,0,-1),Blocks.AIR));e.add(new Entry("时间阵列",List.copyOf(a)));
 a=new ArrayList<>();for(var c:org.ae2ts.ae2ts.spatial.SpatialStructure.constructionCells())a.add(c(c.offset(),c.block()));a.add(c(BlockPos.ZERO,AccessPortRegistration.SPATIAL_GEOMETRY.block().get()));e.add(new Entry("空间阵列",List.copyOf(a)));
 a=new ArrayList<>();for(var c:PhotoelectricStructure.cells())a.add(c(c.at(BlockPos.ZERO,Direction.NORTH),c.block()));for(var p:PhotoelectricStructure.aperture(BlockPos.ZERO,Direction.NORTH))a.add(c(p,Blocks.AIR));e.add(new Entry("光电照射结构",List.copyOf(a)));
 a=new ArrayList<>();for(var c:org.ae2ts.ae2ts.parity.ParityHelixStructure.cells())a.add(c(c.offset(),c.block()));
 a.add(c(BlockPos.ZERO,ParityLeftHelixHubRegistration.BLOCK.get()));
 for(var point:BlockPos.betweenClosed(-1,-1,-1,1,1,1))if(!point.equals(BlockPos.ZERO))a.add(c(point.immutable(),Blocks.AIR));
 e.add(new Entry("宇称左螺旋",List.copyOf(a)));
 a=new ArrayList<>();for(var c:IshtarGateStructure.cells())a.add(c(c.at(BlockPos.ZERO,Direction.NORTH),c.block()));
 for(var point:IshtarGateStructure.aperture(BlockPos.ZERO,Direction.NORTH))a.add(c(point,Blocks.AIR));
 e.add(new Entry("银匙之门",List.copyOf(a)));
 a=new ArrayList<>();for(var c:HollowStructure.cells())a.add(c(c.at(BlockPos.ZERO,Direction.NORTH),c.block()));e.add(new Entry("几何解构立方",List.copyOf(a)));
 a=new ArrayList<>();for(var c:FactoryStructure.cells())a.add(c(c.at(BlockPos.ZERO,Direction.NORTH),c.block()));e.add(new Entry("超时空工厂",List.copyOf(a)));
 a=new ArrayList<>();for(var c:org.ae2ts.ae2ts.cosmiceye.CosmicEyeStructure.cells())a.add(new Cell(new BlockPos(c.x(),c.y(),c.depth()),c.state()));e.add(new Entry("寰眼",List.copyOf(a)));
 a=new ArrayList<>();for(var c:UnificationStructure.cells())a.add(c(c.pos(),c.block()));e.add(new Entry("化学键撕裂者",a));
 a=new ArrayList<>();for(var p:org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalStructure.OFFSETS)a.add(new Cell(p,org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalStructure.expected(p)));e.add(new Entry("坍缩传送结构",List.copyOf(a)));
 a=new ArrayList<>();try(var in=SchedulerCatalog.class.getResourceAsStream("/data/ae2ts/structures_design/lithography_machine.json")){var j=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(java.util.Objects.requireNonNull(in),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();for(var raw:j.getAsJsonArray("cells")){var o=raw.getAsJsonObject();var b=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(o.get("Name").getAsString()));var s=b.defaultBlockState();if(o.has("Properties"))for(var prop:o.getAsJsonObject("Properties").entrySet())s=property(s,prop.getKey(),prop.getValue().getAsString());a.add(new Cell(new BlockPos(o.get("x").getAsInt(),o.get("y").getAsInt(),o.get("z").getAsInt()),s));}}catch(java.io.IOException ex){throw new IllegalStateException(ex);}e.add(new Entry("光刻机",List.copyOf(a)));
 a=new ArrayList<>(LaserProcessingCenterStructure.cells());e.add(new Entry("激光加工中心 · 长9",List.copyOf(a)));
 for(int length=LaserProcessingCenterStructure.MIN_LENGTH;length<LaserProcessingCenterStructure.MAX_LENGTH;length++)e.add(new Entry("激光加工中心 · 长"+length,LaserProcessingCenterStructure.cells(length)));
 e.add(new Entry("波函数发生中心",org.ae2ts.ae2ts.lens.WaveCenterStructure.cells(Direction.NORTH)));
 return entries=List.copyOf(e);}
 private static <T extends Comparable<T>> BlockState property(BlockState s,String key,String value){var p=(net.minecraft.world.level.block.state.properties.Property<T>)s.getBlock().getStateDefinition().getProperty(key);return p==null?s:p.getValue(value).map(v->s.setValue(p,v)).orElse(s);}
 public static BlockPos orient(BlockPos p,Direction f){return switch(f){case NORTH->p;case SOUTH->new BlockPos(-p.getX(),p.getY(),-p.getZ());case EAST->new BlockPos(-p.getZ(),p.getY(),p.getX());case WEST->new BlockPos(p.getZ(),p.getY(),-p.getX());case UP->new BlockPos(p.getX(),-p.getZ(),p.getY());case DOWN->new BlockPos(p.getX(),p.getZ(),-p.getY());};}
 public static BlockState orient(BlockState s,Direction f){for(var p:s.getProperties())if(p instanceof net.minecraft.world.level.block.state.properties.DirectionProperty d){var v=s.getValue(d);var q=orient(new BlockPos(v.getStepX(),v.getStepY(),v.getStepZ()),f);var next=Direction.getNearest(q.getX(),q.getY(),q.getZ());if(d.getPossibleValues().contains(next))s=s.setValue(d,next);}for(var prop:s.getProperties())if(prop instanceof net.minecraft.world.level.block.state.properties.EnumProperty<?> raw&&raw.getValueClass()==Direction.Axis.class){var axis=(net.minecraft.world.level.block.state.properties.EnumProperty<Direction.Axis>)raw;var v=s.getValue(axis);var q=orient(v==Direction.Axis.X?new BlockPos(1,0,0):v==Direction.Axis.Y?new BlockPos(0,1,0):new BlockPos(0,0,1),f);s=s.setValue(axis,Direction.getNearest(q.getX(),q.getY(),q.getZ()).getAxis());}return s;}
 // IDs are saved on the scheduler item. Keep the catalog order stable.
 static final int BOND_BREAKER=8;
 private static final int CLOCK=0, SPATIAL=1, PHOTO=2, HELIX=3, GATE=4, CUBE=5, FACTORY=6, KNOT=9, WAVE=18;

 public static boolean hasFacing(int id) {
    return id != SPATIAL;
 }

 // NORTH is the identity transform. Old tools can still supply any of the six directions.
 static Direction placementFacing(int id, Direction requested) {
    return hasFacing(id) ? requested : Direction.NORTH;
 }

 public record Target(BlockPos origin, Direction facing) {}

 // A supporting block beside the hub would occupy the helix or gate's required air.
 // Preview, the interaction event and the item fallback must agree about the same anchor.
 public static Target target(int id, Direction selection, net.minecraft.world.level.Level level,
                             BlockPos clicked, Direction face) {
    var direct=controllerTarget(id,selection,level,clicked);
    if(direct!=null)return direct;
    return new Target(level.getBlockState(clicked).canBeReplaced()?clicked:clicked.relative(face),placementFacing(id,selection));
 }

 public static Target controllerTarget(int id,Direction selection,net.minecraft.world.level.Level level,BlockPos clicked){
    if(clicked==null||!level.hasChunkAt(clicked))return null;
    var state=level.getBlockState(clicked);
    var controller = switch (id) {
        case CLOCK -> AccessPortRegistration.TIME_CUBE.block().get();
        case SPATIAL -> AccessPortRegistration.SPATIAL_GEOMETRY.block().get();
        case PHOTO -> org.ae2ts.ae2ts.Ae2ts.PHOTOELECTRIC_IRRADIATION_CONTROLLER.get();
        case HELIX -> ParityLeftHelixHubRegistration.BLOCK.get();
        case GATE -> SilverKeyholeRegistration.BLOCK.get();
        case CUBE -> GeometricDeconstructionCubeRegistration.BLOCK.get();
        case FACTORY -> SpacetimeFactoryNucleusRegistration.BLOCK.get();
        case BOND_BREAKER -> UnificationSquareControllerRegistration.BLOCK.get();
        case KNOT -> LuxCrystalBlockRegistration.BLOCK.get();
        case WAVE -> org.ae2ts.ae2ts.Ae2ts.ME_STANDARD_WAVE_FUNCTION_GENERATOR.get();
        default -> null;
    };
    if (controller != null && state.is(controller)) {
        if (state.hasProperty(AccessPortBlock.FACING)) selection = state.getValue(AccessPortBlock.FACING);
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) selection = state.getValue(HorizontalDirectionalBlock.FACING);
        return new Target(clicked, placementFacing(id,selection));
    }
    return null;
 }

 public static boolean supports(int id, Direction facing) {
    return switch(id) {
        case PHOTO, HELIX, GATE, CUBE, FACTORY, BOND_BREAKER, WAVE -> facing.getAxis().isHorizontal();
        default -> true;
    };
 }

 public static BlockPos orientCell(int id, BlockPos north, Direction facing) {
    // These layouts are detected in world coordinates. Only the helix and knot rotate their hub.
    if (id == SPATIAL || id == HELIX || id == KNOT) return north;
    if (id == CLOCK && facing.getAxis().isVertical()) {
        return RecursiveTimeEntropyBlueprint.orient(
                RecursiveTimeEntropyBlueprint.local(north, Direction.NORTH), facing);
    }
    return orient(north, facing);
 }

 private static List<Cell> buildCells(int id, net.minecraft.server.level.ServerLevel level, BlockPos origin, Direction facing) {
    // Resolve occupied provider sockets only after checking the volume is loaded.
    if (id == CUBE) return HollowStructure.buildCells(HollowBlueprint.open(), level, origin, facing)
            .stream().map(cell -> c(cell.at(BlockPos.ZERO, Direction.NORTH), cell.block())).toList();
    if (id == FACTORY) return FactoryStructure.buildCells(level, origin, facing)
            .stream().map(cell -> c(cell.at(BlockPos.ZERO, Direction.NORTH), cell.block())).toList();
    return entries().get(id).cells;
 }

 private static boolean matches(int id, BlockState actual, BlockState target) {
    // A preplaced spatial port's front is cosmetic. Preserve its block entity and state.
    if (id == SPATIAL && target.is(AccessPortRegistration.SPATIAL_GEOMETRY.block().get()))
        return actual.is(target.getBlock());
    // The provider's shell and push direction belong to the installed machine.
    return actual.equals(target) || (id == CUBE || id == FACTORY) && actual.is(target.getBlock())
            && org.ae2ts.ae2ts.provider.StructureProviders.isProvider(actual);
 }

 public static boolean build(ServerPlayer p, int id, Direction facing, BlockPos origin) {
    if (id < 0 || id >= entries().size() || !supports(id, facing) || p.distanceToSqr(origin.getCenter()) > 144) return false;
    return place(p,id,facing,origin);
 }

 // Only the near corner needs to be within reach, even for a large blueprint.
 static boolean buildSelection(ServerPlayer p,int id,SchedulerPlacement.Preview preview){
    if(p.distanceToSqr(preview.marker().getCenter())>144){
        p.displayClientMessage(Component.literal("起始格距离过远，请靠近后再搭建"),true);
        return false;
    }
    var box=preview.box();
    if(box.minY<p.level().getMinBuildHeight()||box.maxY>p.level().getMaxBuildHeight()){
        p.displayClientMessage(Component.literal("范围超出世界高度，请调整高度"),true);
        return false;
    }
    var target=preview.target();
    return place(p,id,target.facing(),target.origin());
 }

 private static boolean place(ServerPlayer p,int id,Direction facing,BlockPos origin){
    facing = placementFacing(id, facing);
    var level = p.serverLevel();
    BuildObstructionNetwork.clear(p);
    if (id == CUBE) {
        var plan = HollowBlueprint.open();
        if (!plan.loaded(level, origin, facing)) return false;
        var obstacle = plan.obstruction(level, origin, facing);
        if (obstacle != null) {
            BuildObstructionNetwork.blocked(p, obstacle, Blocks.AIR);
            return false;
        }
    }
    if (id == FACTORY && !FactoryStructure.loaded(level, origin, facing)) return false;
    if (id == HELIX && !org.ae2ts.ae2ts.parity.ParityHelixStructure.loaded(level, origin)) return false;
    if (id == GATE && !IshtarGateStructure.loaded(level, origin, facing)) return false;
    var cells = buildCells(id, level, origin, facing);
    var missing = new LinkedHashMap<BlockPos,BlockState>();
    var needs = new LinkedHashMap<Item,Integer>();
    for (var cell : cells) {
        var pos = origin.offset(orientCell(id, cell.pos, facing));
        if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                || !level.hasChunkAt(pos) || !SpatialAccess.mayEdit(p, pos)) return false;
        var target = orient(cell.state, facing);
        var actual = level.getBlockState(pos);
        if (matches(id, actual, target)) continue;
        if (!actual.isAir()) {
            BuildObstructionNetwork.blocked(p, pos, target.getBlock());
            return false;
        }
        if (!target.isAir()) {
            missing.put(pos, target);
            needs.merge(target.getBlock().asItem(), 1, Integer::sum);
        }
    }
    try (var materials = SchedulerMaterials.reserve(p, needs, false)) {
        if (materials == null) return false;
        for (var cell : cells) {
            var pos = origin.offset(orientCell(id, cell.pos, facing));
            var actual = level.getBlockState(pos);
            if (missing.containsKey(pos) ? !actual.isAir() : !matches(id, actual, orient(cell.state, facing))) return false;
        }
        int placed = 0;
        for (var cell : missing.entrySet()) {
            var pos = cell.getKey();
            if (!level.getBlockState(pos).isAir() || !SpatialAccess.mayEdit(p, pos)) break;
            var snapshot = net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(), level, pos);
            if (net.neoforged.neoforge.event.EventHooks.onBlockPlace(p, snapshot, Direction.UP)) break;
            if (!level.setBlock(pos, cell.getValue(), 3) || !level.getBlockState(pos).equals(cell.getValue())) break;
            materials.placed(cell.getValue().getBlock().asItem());
            placed++;
        }
        p.displayClientMessage(Component.literal("搭建 "+placed+" / "+missing.size()), true);
        if (id == BOND_BREAKER)
            return level.getBlockEntity(origin) instanceof UnificationControllerEntity controller && controller.refreshFormed();
        return placed == missing.size();
    }
 }
 private SchedulerCatalog(){}
}

