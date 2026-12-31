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
 e.add(new Entry("激光加工工厂 · 长9",LaserProcessingCenterStructure.cells()));
 for(int length=LaserProcessingCenterStructure.MIN_LENGTH;length<LaserProcessingCenterStructure.MAX_LENGTH;length++)e.add(new Entry("激光加工工厂 · 长"+length,LaserProcessingCenterStructure.cells(length)));
 e.add(new Entry("波函数发生中心",org.ae2ts.ae2ts.lens.WaveCenterStructure.cells(Direction.NORTH)));
 return entries=List.copyOf(e);}
 private static <T extends Comparable<T>> BlockState property(BlockState s,String key,String value){var p=(net.minecraft.world.level.block.state.properties.Property<T>)s.getBlock().getStateDefinition().getProperty(key);return p==null?s:p.getValue(value).map(v->s.setValue(p,v)).orElse(s);}
 public static BlockPos orient(BlockPos p,Direction f){return switch(f){case NORTH->p;case SOUTH->new BlockPos(-p.getX(),p.getY(),-p.getZ());case EAST->new BlockPos(-p.getZ(),p.getY(),p.getX());case WEST->new BlockPos(p.getZ(),p.getY(),-p.getX());case UP->new BlockPos(p.getX(),-p.getZ(),p.getY());case DOWN->new BlockPos(p.getX(),p.getZ(),-p.getY());};}
 public static BlockState orient(BlockState s,Direction f){for(var p:s.getProperties())if(p instanceof net.minecraft.world.level.block.state.properties.DirectionProperty d){var v=s.getValue(d);var q=orient(new BlockPos(v.getStepX(),v.getStepY(),v.getStepZ()),f);var next=Direction.getNearest(q.getX(),q.getY(),q.getZ());if(d.getPossibleValues().contains(next))s=s.setValue(d,next);}for(var prop:s.getProperties())if(prop instanceof net.minecraft.world.level.block.state.properties.EnumProperty<?> raw&&raw.getValueClass()==Direction.Axis.class){var axis=(net.minecraft.world.level.block.state.properties.EnumProperty<Direction.Axis>)raw;var v=s.getValue(axis);var q=orient(v==Direction.Axis.X?new BlockPos(1,0,0):v==Direction.Axis.Y?new BlockPos(0,1,0):new BlockPos(0,0,1),f);s=s.setValue(axis,Direction.getNearest(q.getX(),q.getY(),q.getZ()).getAxis());}return s;}
 // IDs are saved on the scheduler item. Keep the catalog order stable.
 static final int BOND_BREAKER=8;
 private static final int CLOCK=0, SPATIAL=1, PHOTO=2, HELIX=3, GATE=4, CUBE=5, FACTORY=6,
         EYE=7, KNOT=9, LITHOGRAPHY=10, LASER=11, WAVE=18;

 // The original 9-block factory precedes the later 3..8 variants in saved items.
 public static boolean laser(int id) { return id >= LASER && id < WAVE; }
 public static int laserId(int length) {
    if (length < LaserProcessingCenterStructure.MIN_LENGTH || length > LaserProcessingCenterStructure.MAX_LENGTH)
        throw new IllegalArgumentException("Invalid laser length " + length);
    return length == LaserProcessingCenterStructure.MAX_LENGTH ? LASER
            : LASER + 1 + length - LaserProcessingCenterStructure.MIN_LENGTH;
 }
 public static int laserLength(int id) {
    if (!laser(id)) throw new IllegalArgumentException("Not a laser factory");
    return (int) entries().get(id).bounds().getXsize();
 }

 public enum Orientation { FIXED, UPRIGHT_EYE, HUB, HORIZONTAL, SIX_WAY, BELT }
 public static Orientation orientation(int id) {
    if (laser(id)) return Orientation.BELT;
    return switch (id) {
        case SPATIAL, KNOT, BOND_BREAKER -> Orientation.FIXED;
        case EYE -> Orientation.UPRIGHT_EYE;
        case HELIX -> Orientation.HUB;
        case CLOCK, LITHOGRAPHY -> Orientation.SIX_WAY;
        default -> Orientation.HORIZONTAL;
    };
 }

 public static boolean hasFacing(int id) {
    return switch (orientation(id)) {
        case FIXED, UPRIGHT_EYE -> false;
        default -> true;
    };
 }

 // NORTH is the identity transform. Old tools can still supply any of the six directions.
 public static Direction placementFacing(int id, Direction requested) {
    return hasFacing(id) ? requested : Direction.NORTH;
 }

 // Laser blueprints run along local +X. The direction shown to players is the belt travel direction.
 public static Direction indicatedDirection(int id, Direction facing) {
    return switch (orientation(id)) {
        case BELT -> facing.getClockWise();
        case UPRIGHT_EYE -> Direction.UP;
        default -> placementFacing(id, facing);
    };
 }
 public static Direction fromIndicatedDirection(int id, Direction direction) {
    return laser(id) ? direction.getCounterClockWise() : placementFacing(id, direction);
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
    if (id == LITHOGRAPHY && state.is(org.ae2ts.ae2ts.Ae2ts.SHIMMERING_BLOCK.get())) {
        var input = org.ae2ts.ae2ts.lithography.LithographyStructure.inputOffset();
        return new Target(clicked.subtract(orientCell(id, input, selection)), selection);
    }
    if (laser(id) && selection.getAxis().isHorizontal() && state.getBlock() instanceof PhotosensitivePortBlock) {
        var outward = state.getValue(PhotosensitivePortBlock.FACING);
        var flow = indicatedDirection(id, selection);
        if (outward.getAxis() == flow.getAxis()) {
            int x = outward == flow ? laserLength(id) - 1 : 0;
            return new Target(clicked.subtract(orientCell(id, new BlockPos(x,1,1), selection)), selection);
        }
    }
    var controller = switch (id) {
        case CLOCK -> AccessPortRegistration.TIME_CUBE.block().get();
        case SPATIAL -> AccessPortRegistration.SPATIAL_GEOMETRY.block().get();
        case PHOTO -> org.ae2ts.ae2ts.Ae2ts.PHOTOELECTRIC_IRRADIATION_CONTROLLER.get();
        case HELIX -> ParityLeftHelixHubRegistration.BLOCK.get();
        case GATE -> SilverKeyholeRegistration.BLOCK.get();
        case CUBE -> GeometricDeconstructionCubeRegistration.BLOCK.get();
        case FACTORY -> SpacetimeFactoryNucleusRegistration.BLOCK.get();
        case EYE -> CosmicEyeRegistration.BLOCK.get();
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
    return switch (orientation(id)) {
        case SIX_WAY, UPRIGHT_EYE -> true;
        case FIXED -> id != BOND_BREAKER || facing.getAxis().isHorizontal();
        default -> facing.getAxis().isHorizontal();
    };
 }

 public static BlockPos orientCell(int id, BlockPos north, Direction facing) {
    // The helix can turn its hub only. Fixed structures are always checked in world coordinates.
    if (!hasFacing(id) || id == HELIX || facing == Direction.NORTH) return north;
    if (id == CLOCK && facing.getAxis().isVertical()) {
        return RecursiveTimeEntropyBlueprint.orient(
                RecursiveTimeEntropyBlueprint.local(north, Direction.NORTH), facing);
    }
    return orient(north, facing);
 }

 public static BlockState orientState(int id, BlockState state, Direction facing) {
    if (!hasFacing(id) || facing == Direction.NORTH) return state;
    if (id == HELIX && !state.is(ParityLeftHelixHubRegistration.BLOCK.get())) return state;
    return orient(state, facing);
 }

 private static List<Cell> buildCells(int id, net.minecraft.server.level.ServerLevel level, BlockPos origin, Direction facing) {
    // Resolve occupied provider sockets only after checking the volume is loaded.
    if (id == CUBE) return HollowStructure.buildCells(HollowBlueprint.open(), level, origin, facing)
            .stream().map(cell -> c(cell.at(BlockPos.ZERO, Direction.NORTH), cell.block())).toList();
    if (id == FACTORY) return FactoryStructure.buildCells(level, origin, facing)
            .stream().map(cell -> c(cell.at(BlockPos.ZERO, Direction.NORTH), cell.block())).toList();
    return entries().get(id).cells;
 }

 private static boolean matches(int id, BlockPos origin, BlockPos pos, BlockState actual, BlockState target) {
    if (id == BOND_BREAKER)
        return UnificationStructure.accepts(origin, pos, target.getBlock(), actual.getBlock());
    // A preplaced spatial port's front is cosmetic. Preserve its block entity and state.
    if (id == SPATIAL && target.is(AccessPortRegistration.SPATIAL_GEOMETRY.block().get()))
        return actual.is(target.getBlock());
    if (laser(id) && actual.getBlock() instanceof PhotosensitivePortBlock && target.is(actual.getBlock()))
        return actual.getValue(PhotosensitivePortBlock.FACING) == target.getValue(PhotosensitivePortBlock.FACING);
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
    if (!supports(id, preview.target().facing())) return false;
    if(p.distanceToSqr(preview.marker().getCenter())>144){
        p.displayClientMessage(Component.literal("起始格距离过远，请靠近后再搭建"),true);
        return false;
    }
    String problem = preview.problem(p.level());
    if (problem != null) return reject(p, problem);
    var target=preview.target();
    return place(p,id,target.facing(),target.origin());
 }

 private static boolean reject(ServerPlayer p, String reason) {
    p.displayClientMessage(Component.literal(reason).withStyle(net.minecraft.ChatFormatting.RED), true);
    return false;
 }

 private static boolean place(ServerPlayer p,int id,Direction facing,BlockPos origin){
    facing = placementFacing(id, facing);
    var level = p.serverLevel();
    BuildObstructionNetwork.clear(p);
    final String unloaded = "请加载完整搭建范围，检查世界边界与高度";
    if (id == EYE) {
        if (!org.ae2ts.ae2ts.cosmiceye.CosmicEyeStructure.loaded(level, origin)) return reject(p, unloaded);
        var core = level.getBlockState(origin);
        if (core.is(CosmicEyeRegistration.BLOCK.get()) && core.getValue(CosmicEyeBlock.FACING) != Direction.UP)
            return reject(p, "寰眼核心必须朝上，请俯视放置核心");
    }
    if (id == SPATIAL && !org.ae2ts.ae2ts.spatial.SpatialStructure.loaded(level, origin)) return reject(p, unloaded);
    if (id == CUBE) {
        var plan = HollowBlueprint.open();
        if (!plan.loaded(level, origin, facing)) return reject(p, unloaded);
        var obstacle = plan.obstruction(level, origin, facing);
        if (obstacle != null) {
            BuildObstructionNetwork.blocked(p, obstacle, Blocks.AIR);
            return reject(p, "此处需要留空  " + obstacle.toShortString());
        }
    }
    if (id == FACTORY && !FactoryStructure.loaded(level, origin, facing)) return reject(p, unloaded);
    if (id == HELIX && !org.ae2ts.ae2ts.parity.ParityHelixStructure.loaded(level, origin)) return reject(p, unloaded);
    if (id == GATE && !IshtarGateStructure.loaded(level, origin, facing)) return reject(p, unloaded);
    var cells = buildCells(id, level, origin, facing);
    var missing = new ArrayList<Cell>();
    var existing = new ArrayList<Cell>();
    var states = new IdentityHashMap<BlockState, BlockState>();
    var needs = new LinkedHashMap<Item,Integer>();
    for (var cell : cells) {
        var pos = origin.offset(orientCell(id, cell.pos, facing));
        if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos))
            return reject(p, "超出建筑高度或世界边界  " + pos.toShortString());
        if (!level.hasChunkAt(pos)) return reject(p, "区块未加载  " + pos.toShortString());
        if (!SpatialAccess.mayEdit(p, pos)) return reject(p, "没有搭建权限  " + pos.toShortString());
        var target = states.get(cell.state);
        if (target == null) {
            target = orientState(id, cell.state, facing);
            states.put(cell.state, target);
        }
        var actual = level.getBlockState(pos);
        if (matches(id, origin, pos, actual, target) || actual.isAir() && target.isAir()) {
            existing.add(new Cell(pos, target));
            continue;
        }
        if (!actual.isAir()) {
            BuildObstructionNetwork.blocked(p, pos, target.getBlock());
            var reason = target.isAir() ? Component.literal("此处需要留空") : actual.is(target.getBlock())
                    ? Component.literal("方块朝向或模式不符") : Component.literal("此处需要").append(target.getBlock().getName());
            p.displayClientMessage(reason.append("  " + pos.toShortString()).withStyle(net.minecraft.ChatFormatting.RED), true);
            return false;
        }
        missing.add(new Cell(pos, target));
        needs.merge(target.getBlock().asItem(), 1, Integer::sum);
    }
    boolean partial = id == EYE && level.getBlockState(origin).is(CosmicEyeRegistration.BLOCK.get());
    try (var materials = SchedulerMaterials.reserve(p, needs, partial)) {
        if (materials == null) return false;
        // Reservations may run ME callbacks. Recheck the prepared positions without rotating the blueprint twice.
        for (var cell : existing) {
            if (!level.hasChunkAt(cell.pos)) return reject(p, unloaded);
            var actual = level.getBlockState(cell.pos);
            if (!matches(id, origin, cell.pos, actual, cell.state) && !(actual.isAir() && cell.state.isAir()))
                return reject(p, "搭建期间方块已改变  " + cell.pos.toShortString());
        }
        for (var cell : missing)
            if (!level.hasChunkAt(cell.pos) || !level.getBlockState(cell.pos).isAir())
                return reject(p, "搭建位置已改变或卸载  " + cell.pos.toShortString());
        int placed = 0;
        for (var cell : missing) {
            var pos = cell.pos;
            var item = cell.state.getBlock().asItem();
            if (partial && materials.available(item) == 0) continue;
            if (!level.hasChunkAt(pos) || !level.getBlockState(pos).isAir() || !SpatialAccess.mayEdit(p, pos))
                return reject(p, "搭建中止，位置或权限已改变  " + pos.toShortString());
            var snapshot = net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(), level, pos);
            if (net.neoforged.neoforge.event.EventHooks.onBlockPlace(p, snapshot, Direction.UP))
                return reject(p, "放置被拦截  " + pos.toShortString());
            if (!level.hasChunkAt(pos) || !level.getBlockState(pos).isAir() || !level.setBlock(pos, cell.state, 3)
                    || !level.getBlockState(pos).equals(cell.state))
                return reject(p, "无法放置  " + pos.toShortString());
            if (id == BOND_BREAKER && pos.equals(origin) && level.getBlockEntity(pos) instanceof UnificationControllerEntity controller)
                controller.node().setOwningPlayer(p);
            materials.placed(item);
            placed++;
        }
        if (id == BOND_BREAKER && !(level.getBlockEntity(origin) instanceof UnificationControllerEntity controller && controller.refreshFormed()))
            return reject(p, "化学键撕裂者未成型，请检查结构");
        String result = missing.isEmpty() ? "无需补建" : "已放置 " + placed + " 个方块";
        if (placed < missing.size()) result += "，还缺 " + (missing.size() - placed) + " 个";
        p.displayClientMessage(Component.literal(entries().get(id).name() + "  ·  " + result), true);
        return placed == missing.size() || partial && placed > 0;
    }
 }
 private SchedulerCatalog(){}
}

