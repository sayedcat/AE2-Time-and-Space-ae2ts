package org.ae2ts.ae2ts.block;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import org.ae2ts.ae2ts.provider.StructureProviders;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;

/** The full-block build and the rotating half-block meshes share one source design. */
@EventBusSubscriber(modid = Ae2ts.MOD_ID)
public final class UnificationStructure {
    public static final int MIN_Y = -10, MAX_Y = 51, RADIUS = 34, CENTER_Y = 20;
    public record Cell(BlockPos pos, Block block) {}
    public record Group(int index, List<Cell> cells) {}

    private record Blueprint(List<Cell> cells, List<Cell> frame, List<Group> rings, List<Group> animation) {}

    private static final class Data {
        static final Blueprint PLAN = load();
        static final Set<BlockPos> OFFSETS = PLAN.cells().stream()
                .map(Cell::pos).collect(java.util.stream.Collectors.toUnmodifiableSet());
        static final Map<Block, Integer> MATERIALS = count(PLAN.cells());
        static final List<Block> SOCKET_OPTIONS = List.of(Ae2ts.TIME_INPUT_PORT.get(), Ae2ts.TIME_OUTPUT_PORT.get(),
                ConjugatePatternProviderRegistration.BLOCK.get(), ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get(),
                Ae2ts.ME_INTERFACE_ASSEMBLY.get());
    }

    public static List<Cell> cells() { return Data.PLAN.cells(); }
    public static List<Cell> frame() { return Data.PLAN.frame(); }
    public static List<Group> rings() { return Data.PLAN.rings(); }
    public static List<Group> movingParts() { return Data.PLAN.animation(); }
    public static int controllerHeight() { return 1 - MIN_Y; }
    public static Map<Block, Integer> materials() { return Data.MATERIALS; }
    public static List<Block> socketOptions() { return Data.SOCKET_OPTIONS; }

    // Only the four horizontal neighbors of the controller are interchangeable.
    // Port facing and provider settings belong to the installed block.
    static boolean accepts(BlockPos origin, BlockPos pos, Block expected, Block actual) {
        return actual == expected || (pos.getY() == origin.getY() && pos.distManhattan(origin) == 1
                && expected == ConstraintCubeRegistration.TIME.get() && socketOptions().contains(actual));
    }

    private static Map<Block, Integer> count(List<Cell> cells) {
        var counts = new LinkedHashMap<Block, Integer>();
        for (var cell : cells) counts.merge(cell.block(), 1, Integer::sum);
        return Collections.unmodifiableMap(counts);
    }

    // Snap half-steps away from the centre on both sides so the two halves stay symmetric.
    private static int snap(int value) { return Integer.signum(value) * ((Math.abs(value) + 1) / 2); }

    private static BlockPos assemblyPosition(int group, BlockPos local) {
        int x = snap(local.getX()), y = snap(local.getY()), z = snap(local.getZ());
        // The largest ring lies flat to leave room to stand and wire the controller below.
        return switch (group) {
            case 1, 4 -> new BlockPos(x, CENTER_Y - z, y);
            case 2 -> new BlockPos(z, CENTER_Y + y, -x);
            case 3 -> new BlockPos(x, CENTER_Y + y, z);
            default -> throw new IllegalArgumentException("Unknown ring " + group);
        };
    }

    private static Blueprint load() {
        try (var stream = UnificationStructure.class.getResourceAsStream("/data/ae2ts/structure_design/spacetime_altar.json");
             var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            var root = JsonParser.parseReader(reader).getAsJsonObject();
            var palette = root.getAsJsonArray("palette");
            var blocks = new Block[palette.size()];
            var groups = new ArrayList<Group>();
            var rings = new ArrayList<Group>();
            var build = new ArrayList<Cell>();
            var occupied = new HashSet<BlockPos>();
            var controller = root.getAsJsonArray("controller");
            var origin = new BlockPos(controller.get(0).getAsInt(), controller.get(1).getAsInt(), controller.get(2).getAsInt());
            if (!origin.equals(new BlockPos(0, -CENTER_Y, 0))) throw new IllegalStateException("Invalid frame origin");
            for (var element : root.getAsJsonArray("groups")) {
                var group = element.getAsJsonObject();
                int index = group.get("index").getAsInt();
                boolean frame = index == 0;
                if (index != groups.size() || group.get("physical").getAsBoolean() != frame
                        || group.get("scale").getAsDouble() != (frame ? 1 : .5))
                    throw new IllegalStateException("Invalid orrery group " + index);
                var cells = new ArrayList<Cell>();
                var seen = new HashSet<BlockPos>();
                var samples = new LinkedHashMap<BlockPos, int[]>();
                for (var entry : group.getAsJsonArray("runs")) {
                    var run = entry.getAsJsonArray();
                    int x = run.get(0).getAsInt(), y = run.get(1).getAsInt(), z = run.get(2).getAsInt();
                    int length = run.get(3).getAsInt(), material = run.get(4).getAsInt();
                    if (blocks[material] == null) {
                        var id = ResourceLocation.parse(palette.get(material).getAsString());
                        blocks[material] = BuiltInRegistries.BLOCK.getOptional(id).orElseThrow(
                                () -> new IllegalStateException("Unknown orrery block " + id));
                    }
                    for (int i = 0; i < length; i++) {
                        var pos = new BlockPos(x + i, y, z);
                        if (frame) pos = pos.subtract(origin);
                        if (!seen.add(pos)) throw new IllegalStateException("Duplicate cell in group " + index);
                        cells.add(new Cell(pos, blocks[material]));
                        if (frame) continue;
                        // Group 4 contains both the rotating skin (radius < 9 half-blocks) and
                        // the little orbit (radius > 14). Keep the existing physical 3x3x3 core.
                        if (index == 4 && pos.distSqr(BlockPos.ZERO) < 12 * 12) continue;
                        samples.computeIfAbsent(assemblyPosition(index, pos), p -> new int[blocks.length])[material]++;
                    }
                }
                if (cells.size() != group.get("count").getAsInt()) throw new IllegalStateException("Incomplete group " + index);
                groups.add(new Group(index, List.copyOf(cells)));
                if (frame) {
                    occupied.addAll(seen);
                    build.addAll(cells);
                } else {
                    var ring = new ArrayList<Cell>(samples.size());
                    for (var sample : samples.entrySet()) {
                        var p = sample.getKey();
                        if (!occupied.add(p) || Math.abs(p.getX()) > RADIUS || Math.abs(p.getZ()) > RADIUS
                                || p.getY() < MIN_Y || p.getY() > MAX_Y)
                            throw new IllegalStateException("Invalid or overlapping ring " + index + " at " + p);
                        // Each world block is charged once. Use the most common material, then palette order.
                        int[] votes = sample.getValue();
                        int best = 0;
                        for (int i = 1; i < votes.length; i++) if (votes[i] > votes[best]) best = i;
                        ring.add(new Cell(p, blocks[best]));
                    }
                    if (ring.isEmpty()) throw new IllegalStateException("Missing ring " + index);
                    rings.add(new Group(index, List.copyOf(ring)));
                    build.addAll(ring);
                }
            }
            if (groups.size() != 5 || !groups.getFirst().cells().contains(
                    new Cell(BlockPos.ZERO, UnificationSquareControllerRegistration.BLOCK.get())))
                throw new IllegalStateException("Incomplete orrery assembly");
            return new Blueprint(List.copyOf(build), groups.getFirst().cells(), List.copyOf(rings),
                    List.copyOf(groups.subList(1, groups.size())));
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot read orrery assembly", ex);
        }
    }

    public static boolean matches(Level level, BlockPos origin) {
        if (level.isOutsideBuildHeight(origin.getY() + MIN_Y) || level.isOutsideBuildHeight(origin.getY() + MAX_Y)) return false;
        var pos = new BlockPos.MutableBlockPos();
        for (var cell : cells()) {
            pos.setWithOffset(origin, cell.pos());
            if (!level.hasChunkAt(pos) || !accepts(origin, pos, cell.block(), level.getBlockState(pos).getBlock())) return false;
        }
        return true;
    }

    public record Progress(int matched, boolean loaded) {}
    public static Progress progress(Level level, BlockPos origin) {
        int matched = 0;
        boolean loaded = true;
        var pos = new BlockPos.MutableBlockPos();
        for (var cell : cells()) {
            pos.setWithOffset(origin, cell.pos());
            if (level.isOutsideBuildHeight(pos)) continue;
            if (!level.hasChunkAt(pos)) loaded = false;
            else if (accepts(origin, pos, cell.block(), level.getBlockState(pos).getBlock())) matched++;
        }
        return new Progress(matched, loaded);
    }

    public static UnificationControllerEntity owner(PatternProviderBlockEntity provider) {
        var level = provider.getLevel();
        if (level == null || level.isClientSide || provider.isRemoved()
                || !StructureProviders.isProvider(provider.getBlockState())) return null;
        for (var dir : Direction.Plane.HORIZONTAL) {
            if (StructureProviders.loadedEntity(level, provider.getBlockPos().relative(dir)) instanceof UnificationControllerEntity be
                    && be.socket(dir.getOpposite()) == provider && be.formed()) return be;
        }
        return null;
    }

    // Invalidate on frame edits before the next offer or payment, including edits far from the controller.
    private static final Map<Level,Set<UnificationControllerEntity>> ACTIVE = new WeakHashMap<>();
    static void track(UnificationControllerEntity be) {
        ACTIVE.computeIfAbsent(be.getLevel(), l -> Collections.newSetFromMap(new WeakHashMap<>())).add(be);
    }
    static void forget(UnificationControllerEntity be) {
        var set = ACTIVE.get(be.getLevel());
        if (set != null) set.remove(be);
    }
    public static void changed(Level level, BlockPos pos) {
        if (level.isClientSide) return;
        var set = ACTIVE.get(level);
        if (set == null) return;
        for (var be : set) {
            var origin = be.getBlockPos();
            int y = pos.getY() - origin.getY();
            if (y >= MIN_Y && y <= MAX_Y && Math.abs(pos.getX()-origin.getX()) <= RADIUS
                    && Math.abs(pos.getZ()-origin.getZ()) <= RADIUS
                    && Data.OFFSETS.contains(pos.subtract(origin))) be.invalidateFrame();
        }
    }
    @SubscribeEvent public static void loaded(ChunkEvent.Load event) { invalidate(event); }
    @SubscribeEvent public static void unloaded(ChunkEvent.Unload event) { invalidate(event); }
    private static void invalidate(ChunkEvent event) {
        if (!(event.getLevel() instanceof Level level) || level.isClientSide) return;
        var set = ACTIVE.get(level);
        if (set == null) return;
        var chunk = event.getChunk().getPos();
        for (var be : set) {
            var p = be.getBlockPos();
            if (chunk.x >= (p.getX()-RADIUS >> 4) && chunk.x <= (p.getX()+RADIUS >> 4)
                    && chunk.z >= (p.getZ()-RADIUS >> 4) && chunk.z <= (p.getZ()+RADIUS >> 4))
                be.invalidateFrame();
        }
    }

    private UnificationStructure() {}
}
