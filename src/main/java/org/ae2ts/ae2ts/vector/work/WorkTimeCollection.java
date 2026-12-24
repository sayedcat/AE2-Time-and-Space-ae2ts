package org.ae2ts.ae2ts.vector.work;

import java.math.BigInteger;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceHost;
import org.ae2ts.ae2ts.substance.TimeKey;

@net.neoforged.fml.common.EventBusSubscriber(modid="ae2ts")
public final class WorkTimeCollection {
    private static final Map<ServerLevel, State> LEVELS = new WeakHashMap<>();
    private static final BigInteger RATE = BigInteger.valueOf(500);
    private record Collector(BlockPos pos, UUID identity) {}
    private static final class Target {
        final Set<Collector> collectors = new HashSet<>();
        long remainderCursor;
    }
    private static final class State {
        final Map<BlockPos, Target> targets = new HashMap<>();
        final Map<Collector, Set<BlockPos>> sources = new HashMap<>();
        final Map<Collector, java.lang.ref.WeakReference<TimeTechInterfaceHost>> owners = new HashMap<>();
    }
    private WorkTimeCollection() {}
    private static boolean present(ServerLevel level, TimeTechInterfaceHost host) {
        var entity = host.getBlockEntity();
        if (level.getBlockEntity(entity.getBlockPos()) != entity) return false;
        return !(host instanceof org.ae2ts.ae2ts.meinterface.TimeTechInterfacePart part)
                || entity instanceof appeng.api.parts.IPartHost cable && cable.getPart(part.getSide()) == part;
    }
    public static void refresh(TimeTechInterfaceHost host) {
        if (!(host.getBlockEntity().getLevel() instanceof ServerLevel level)) return;
        if (host.getBlockEntity().isRemoved() || !level.hasChunkAt(host.getBlockEntity().getBlockPos()) || !present(level, host)) return;
        var state = LEVELS.computeIfAbsent(level, k -> new State());
        var key = new Collector(host.getBlockEntity().getBlockPos(), host.timeIdentity());
        var targets = host.timeTargets();
        var old = state.sources.getOrDefault(key,Set.of());
        for (var pos : old) if (!targets.contains(pos)) {
            var target=state.targets.get(pos);
            if (target!=null && target.collectors.remove(key) && target.collectors.isEmpty())state.targets.remove(pos);
        }
        state.sources.put(key, targets);
        state.owners.put(key,new java.lang.ref.WeakReference<>(host));
        for (var pos : targets) state.targets.computeIfAbsent(pos, k -> new Target()).collectors.add(key);
    }
    public static void remove(TimeTechInterfaceHost host) {
        if (host.getBlockEntity().getLevel() instanceof ServerLevel level) {
            var state = LEVELS.get(level);
            var key=new Collector(host.getBlockEntity().getBlockPos(), host.timeIdentity());
            if (state != null && state.owners.containsKey(key) && state.owners.get(key).get()==host) remove(state,key);
        }
    }
    private static void remove(State state, Collector key) {
        var old = state.sources.remove(key);
        state.owners.remove(key);
        if (old == null) return;
        for (var pos : old) {
            var target = state.targets.get(pos);
            if (target != null && target.collectors.remove(key) && target.collectors.isEmpty()) state.targets.remove(pos);
        }
    }
    public static boolean watched(BlockEntity machine) {
        if (!(machine.getLevel() instanceof ServerLevel level)) return false;
        var state = LEVELS.get(level);
        return state != null && state.targets.containsKey(machine.getBlockPos());
    }
    /** Live subscriptions only: shared across faces, interfaces and networks, without loading chunks. */
    public static List<TimeTechInterfaceHost> participants(BlockEntity machine, boolean output) {
        if (!(machine.getLevel() instanceof ServerLevel level)) return List.of();
        return participants(level,machine.getBlockPos(),output);
    }
    public static List<TimeTechInterfaceHost> participants(ServerLevel level,BlockPos pos,boolean output) {
        var state = LEVELS.get(level);
        var target = state == null ? null : state.targets.get(pos);
        if (target == null) return List.of();
        var active = new ArrayList<TimeTechInterfaceHost>();
        for (var key : target.collectors) {
            if (!level.hasChunkAt(key.pos())) continue;
            var owner = state.owners.get(key);
            var host = owner == null ? null : owner.get();
            if (host == null || host.getBlockEntity().isRemoved() || !present(level, host)
                    || !key.identity().equals(host.timeIdentity()) || !host.timeLogic().online()) continue;
            if (host.transfersTime(pos, output)) active.add(host);
        }
        active.sort(Comparator.comparingLong(h -> h.getBlockEntity().getBlockPos().asLong()));
        return active;
    }
    @net.neoforged.bus.api.SubscribeEvent
    public static void motherGrowth(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event){
        if(event.getLevel() instanceof ServerLevel level){
            var state=LEVELS.get(level);if(state==null)return;
            for(var pos:List.copyOf(state.targets.keySet()))MotherRockAcceleration.tick(level,pos);
        }
    }
    public static boolean conflict(BlockEntity machine) {
        return !participants(machine, false).isEmpty() && !participants(machine, true).isEmpty();
    }
    /** Called only for actual work advancement, on the level's server thread. No offline catch-up. */
    public static void progressed(BlockEntity machine, long baseTicks) {
        if (baseTicks <= 0 || machine.isRemoved() || !(machine.getLevel() instanceof ServerLevel level)) return;
        collect(machine, BigInteger.valueOf(baseTicks).multiply(RATE));
    }
    /** Exact sub-tick adapters report mB, so speed upgrades cannot round every step up. */
    public static void progressedMilliBuckets(BlockEntity machine, long amount) {
        if (amount > 0) collect(machine, BigInteger.valueOf(amount));
    }
    private static void collect(BlockEntity machine, BigInteger amount) {
        if (MolecularAssemblyPolicy.excluded(machine)) return;
        if (machine.isRemoved() || !(machine.getLevel() instanceof ServerLevel level)) return;
        WorkTimeAcceleration.progressed(machine, 1);
        if (WorkTimeAcceleration.accelerating(machine)) return;
        var state = LEVELS.get(level);
        if (state == null) return;
        var target = state.targets.get(machine.getBlockPos());
        if (target == null) return;
        if (!participants(machine, true).isEmpty()) return;
        var active = participants(machine, false);
        if (active.isEmpty()) return;
        // participants already returns stable source-position order.
        var parts = amount.divideAndRemainder(BigInteger.valueOf(active.size()));
        int extras = parts[1].intValueExact();
        int first = (int)Math.floorMod(target.remainderCursor, active.size());
        target.remainderCursor = (first + extras) % active.size();
        for (int i = 0; i < active.size(); i++) {
            var share = parts[0].add(BigInteger.valueOf(Math.floorMod(i-first,active.size()) < extras ? 1 : 0));
            // Buffer capacity is real and bounded. An unaccepted share is never given to another collector.
            long offered = share.min(BigInteger.valueOf(Integer.MAX_VALUE)).longValueExact();
            active.get(i).getReturnInventory().receive(TimeKey.INSTANCE, offered, n -> n);
        }
    }
}
