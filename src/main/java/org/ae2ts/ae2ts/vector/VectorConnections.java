package org.ae2ts.ae2ts.vector;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity;

public final class VectorConnections {
    public record Port(int number, Direction face, BlockPos target, Direction targetFace) {
        public boolean connected() { return target != null; }
    }
    private final TimeTechInterfaceBlockEntity host;
    private UUID identity = UUID.randomUUID();
    private final List<Port> ports = new ArrayList<>();
    private List<Port> view = List.of();
    private List<VectorLinkGeometry.Line> lines = List.of();
    private List<VectorFaceGeometry.Mark> faceMarks = List.of();
    private java.util.Map<Integer, BlockPos> renderTargets = java.util.Map.of();
    private net.minecraft.world.phys.AABB bounds;
    private int cursor;
    private int nextNumber = 1;
    private int outputCursor;
    private int validationCursor;
    private long lastValidationTick = Long.MIN_VALUE;
    private final org.ae2ts.ae2ts.meinterface.InterfaceTransferConfig.Clock inputClock=new org.ae2ts.ae2ts.meinterface.InterfaceTransferConfig.Clock();
    private final org.ae2ts.ae2ts.meinterface.InterfaceTransferConfig.Clock outputClock=new org.ae2ts.ae2ts.meinterface.InterfaceTransferConfig.Clock();
    private final java.util.Map<Integer, Long> scans = new java.util.HashMap<>();
    private final java.util.Map<Integer, Long> outputScans = new java.util.HashMap<>();
    private VectorResourceMode inputMode = VectorResourceMode.BOTH;
    private VectorResourceMode outputMode = VectorResourceMode.BOTH;
    private boolean inputEnabled = true;
    private boolean outputEnabled;
    private boolean display = true;
    private int accelerationTier;
    public record Settings(VectorResourceMode input, VectorResourceMode output, boolean inputEnabled, boolean outputEnabled, int tier) {}
    private final java.util.Map<Integer, Settings> settings = new java.util.HashMap<>();
    private final java.util.Map<Integer, Long> channelOrders = new java.util.HashMap<>();
    public long channelOrder(int number) { return channelOrders.getOrDefault(number, 0L); }
    private void channelChanged(int number) {
        if (host.getLevel() instanceof net.minecraft.server.level.ServerLevel level)
            channelOrders.put(number, VectorChannelOrder.next(level));
    }
    private Settings defaults;
    public Settings settings(Port port) {
        return settings(port.number());
    }
    public Settings settings(int number) {
        var own = settings.get(number);
        if (own != null) return own;
        accelerationTier = compatibleTier(accelerationTier);
        if (defaults == null || defaults.input() != inputMode || defaults.output() != outputMode
                || defaults.inputEnabled() != inputEnabled || defaults.outputEnabled() != outputEnabled || defaults.tier() != accelerationTier)
            defaults = new Settings(inputMode, outputMode, inputEnabled, outputEnabled, accelerationTier);
        return defaults;
    }
    public boolean cyclePortMode(int number, boolean output) {
        var port = get(number);
        if (port == null || !port.connected()) return false;
        var old = settings(port);
        var next = (output ? old.output() : old.input()).next();
        settings.put(number, output ? new Settings(old.input(), next, old.inputEnabled(), next != VectorResourceMode.REJECT, old.tier())
                : new Settings(next, old.output(), next != VectorResourceMode.REJECT, old.outputEnabled(), old.tier()));
        channelChanged(number);
        host.saveChanges(); host.markForClientUpdate();
        return true;
    }
    public boolean setPortAcceleration(int number, int tier) {
        var port = get(number);
        if (port == null || !port.connected() || !canAccelerate(tier)) return false;
        var old = settings(port);
        settings.put(number, new Settings(old.input(), old.output(), old.inputEnabled(), old.outputEnabled(), tier));
        host.saveChanges(); host.markForClientUpdate();
        return true;
    }
    public boolean togglePortAcceleration(int number,int tier) {
        var port=get(number);if(port==null||!port.connected()||!supportsAcceleration(tier))return false;
        var old=settings(port);
        boolean selected=old.outputEnabled()&&old.output().accepts(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)&&old.tier()==tier;
        if(!selected&&!canAccelerate(tier))return false;
        var mode=VectorResourceMode.output(old.outputEnabled()&&(old.output()==VectorResourceMode.ITEMS||old.output()==VectorResourceMode.BOTH),!selected);
        settings.put(number,new Settings(old.input(),mode,old.inputEnabled(),mode!=VectorResourceMode.REJECT,tier));
        host.saveChanges();host.markForClientUpdate();return true;
    }
    public boolean cyclePortItems(int number) {
        var port=get(number);if(port==null||!port.connected())return false;
        var old=settings(port);var mode=toggleItems(old.output(),old.outputEnabled());
        settings.put(number,new Settings(old.input(),mode,old.inputEnabled(),mode!=VectorResourceMode.REJECT,old.tier()));
        channelChanged(number);host.saveChanges();host.markForClientUpdate();return true;
    }
    private static VectorResourceMode toggleItems(VectorResourceMode mode,boolean enabled) {
        return VectorResourceMode.output(!(enabled&&(mode==VectorResourceMode.ITEMS||mode==VectorResourceMode.BOTH)),enabled&&(mode==VectorResourceMode.TIME||mode==VectorResourceMode.BOTH));
    }
    public void cycleOutputItems() {
        isolateMultipleConnections();outputMode=toggleItems(outputMode,outputEnabled);outputEnabled=outputMode!=VectorResourceMode.REJECT;
        boolean items=outputMode==VectorResourceMode.ITEMS||outputMode==VectorResourceMode.BOTH;
        if(!items||ports.stream().filter(Port::connected).count()<=1)for(var port:ports)if(port.connected()){
            var old=settings(port);var mode=VectorResourceMode.output(items,old.outputEnabled()&&(old.output()==VectorResourceMode.TIME||old.output()==VectorResourceMode.BOTH));
            settings.put(port.number(),new Settings(old.input(),mode,old.inputEnabled(),mode!=VectorResourceMode.REJECT,old.tier()));channelChanged(port.number());
        }
        host.saveChanges();host.markForClientUpdate();
    }
    public boolean transfersTime(BlockPos target, boolean output) {
        for (var port : ports) if (target.equals(port.target())) {
            var value = settings(port);
            if (output ? value.outputEnabled() && value.output().accepts(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)
                    : value.inputEnabled() && value.input().accepts(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)) return true;
        }
        return false;
    }
    public int accelerationTier(BlockPos target) {
        int highest = -1;
        for (var port : ports) if (target.equals(port.target())) {
            var value = settings(port);
            if (value.outputEnabled() && value.output().accepts(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)
                    && canAccelerate(value.tier())) highest = Math.max(highest, value.tier());
        }
        return highest;
    }
    public int accelerationTier() { return compatibleTier(accelerationTier); }
    public int accelerationMultiplier() { return 128 << accelerationTier(); }
    public long accelerationCost() { return org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.costMilliBuckets(accelerationTier()); } // mB per world tick
    public long configuredTime() {
        return host.timeLogic().configuredTime();
    }
    public boolean canAccelerate(int tier) {
        return supportsAcceleration(tier);
    }
    public int accelerationMask() { return host.timeLogic().units() <= 2048 ? 1 : host.timeLogic().units() <= 4096 ? 7 : 15; }
    public boolean supportsAcceleration(int tier) { return tier >= 0 && tier < 4 && (accelerationMask() & (1 << tier)) != 0; }
    private int compatibleTier(int tier) {
        return supportsAcceleration(tier) ? tier : Integer.numberOfTrailingZeros(accelerationMask());
    }
    public boolean setAccelerationTier(int tier) {
        if (!canAccelerate(tier)) return false;
        accelerationTier = tier;
        host.saveChanges(); host.markForClientUpdate();
        return true;
    }
    public VectorResourceMode inputMode() { return inputMode; }
    public VectorResourceMode outputMode() { return outputMode; }
    public boolean inputEnabled() { return inputEnabled; }
    public boolean outputEnabled() { return outputEnabled; }
    public boolean output() { return outputEnabled; }
    public void cycleMode(boolean output) {
        // Once there are multiple destinations, their modes belong to the individual rows.
        isolateMultipleConnections();
        if (output) {
            outputMode = outputMode.next(); outputEnabled = outputMode != VectorResourceMode.REJECT;
        } else {
            inputMode = inputMode.next(); inputEnabled = inputMode != VectorResourceMode.REJECT;
        }
        if ((output ? outputMode : inputMode) == VectorResourceMode.REJECT
                || ports.stream().filter(Port::connected).count() <= 1) {
            for (var port : ports) if (port.connected()) {
                var old = settings(port);
                settings.put(port.number(), output
                        ? new Settings(old.input(), outputMode, old.inputEnabled(), outputEnabled, old.tier())
                        : new Settings(inputMode, old.output(), inputEnabled, old.outputEnabled(), old.tier()));
                channelChanged(port.number());
            }
        }
        host.saveChanges(); host.markForClientUpdate();
    }

    private void isolateMultipleConnections() {
        int connected = 0;
        for (var port : ports) if (port.connected() && ++connected >= 2) {
            for (var linked : ports) if (linked.connected() && !settings.containsKey(linked.number()))
                settings.put(linked.number(), settings(linked));
            return;
        }
    }

    public VectorConnections(TimeTechInterfaceBlockEntity host) { this.host = host; }
    public UUID identity() { return identity; }
    public List<Port> ports() { return view; }
    public List<VectorLinkGeometry.Line> lines() { return lines; }
    public boolean display() { return display; }
    public void setDisplay(boolean display) {
        if (this.display == display) return;
        this.display = display;
        host.saveChanges();
        host.markForClientUpdate();
    }
    public List<VectorFaceGeometry.Mark> faceMarks() { return faceMarks; }
    public Port get(int number) { return ports.stream().filter(p -> p.number() == number).findFirst().orElse(null); }
    public int reserve(Direction face) {
        int number = nextNumber++;
        ports.add(new Port(number, face, null, Direction.UP));
        changed();
        return number;
    }
    public boolean connect(int number, BlockPos target, Direction face) {
        if (org.ae2ts.ae2ts.meinterface.TimeTechInterfacePart.blocksVector(host.getLevel(), target, face)) return false;
        var port = get(number);
        if (port == null || port.connected() || target.equals(host.getBlockPos())
                || ports.stream().anyMatch(p -> target.equals(p.target()) && face == p.targetFace())) return false;
        ports.set(ports.indexOf(port), new Port(number, port.face(), target.immutable(), face));
        channelChanged(number);
        isolateMultipleConnections();
        changed();
        return true;
    }
    /** Leave numbering stable so another link or a pending tool selection cannot change identity. */
    public boolean disconnect(int number) {
        var port = get(number);
        if (port == null || !port.connected()) return false;
        ports.set(ports.indexOf(port), new Port(number, port.face(), null, Direction.UP));
        scans.remove(number); outputScans.remove(number);
        settings.remove(number);
        changed();
        return true;
    }
    public boolean cancelPending(int number) {
        var port = get(number);
        if (port == null || port.connected()) return false;
        ports.remove(port); scans.remove(number); outputScans.remove(number);
        settings.remove(number);
        cursor = 0; outputCursor = 0;
        changed();
        return true;
    }
    private void changed() {
        rebuild();
        org.ae2ts.ae2ts.vector.work.WorkTimeCollection.refresh(host);
        host.saveChanges();
        host.markForClientUpdate();
    }
    private void rebuild() {
        view = List.copyOf(ports);
        lines = ports.stream().filter(Port::connected).map(p -> VectorLinkGeometry.create(host.getBlockPos(), p)).toList();
        faceMarks = VectorFaceGeometry.create(host.getBlockPos(),ports);
        var targets = new java.util.HashMap<Integer, BlockPos>();
        for (var port : ports) if (port.connected()) targets.put(port.number(), port.target());
        renderTargets = targets;
        bounds = new net.minecraft.world.phys.AABB(host.getBlockPos());
        for (var port : ports) if (port.connected()) bounds = bounds.minmax(new net.minecraft.world.phys.AABB(port.target()));
        bounds = bounds.inflate(.3);
    }
    public net.minecraft.world.phys.AABB bounds() {
        return bounds == null ? new net.minecraft.world.phys.AABB(host.getBlockPos()) : bounds;
    }
    /** An unloaded target is unknown, not a removed block. Never load chunks to validate links. */
    public boolean hasVisibleTarget(int number) {
        var target = renderTargets.get(number);
        var level = host.getLevel();
        return target != null && level != null && level.hasChunkAt(target)
                && !level.getBlockState(target).isAir();
    }

    private void removeMissingTargets() {
        var level = host.getLevel();
        if (level == null || level.isClientSide() || ports.isEmpty()
                || lastValidationTick == level.getGameTime()) return;
        lastValidationTick = level.getGameTime();
        boolean removed = false;
        // Validation also runs offline and with both transfer modes rejected.
        for (int i = 0, count = Math.min(8, ports.size()); i < count; i++) {
            if (validationCursor >= ports.size()) validationCursor = 0;
            int index = validationCursor++;
            var port = ports.get(index);
            if (!port.connected() || !level.hasChunkAt(port.target())
                    || !level.getBlockState(port.target()).isAir()) continue;
            ports.set(index, new Port(port.number(), port.face(), null, Direction.UP));
            scans.remove(port.number()); outputScans.remove(port.number()); settings.remove(port.number());
            removed = true;
        }
        if (removed) changed();
    }
    public void tick() {
        removeMissingTargets();
        if (ports.isEmpty() || host.getLevel() == null || host.getLevel().isClientSide()) return;
        long now=host.getLevel().getGameTime();
        int inputs=inputClock.due(now,org.ae2ts.ae2ts.meinterface.InterfaceTransferConfig.interval(host,false));
        int outputs=outputClock.due(now,org.ae2ts.ae2ts.meinterface.InterfaceTransferConfig.interval(host,true));
        for (int i = 0; i < inputs; i++) {
            host.keyTransfers().beginInputRound(host, now);
            transfer(false, Math.min(8, ports.size()));
        }
        for(int i=0;i<outputs;i++)transfer(true,ports.size());
    }
    private void transfer(boolean output, int count) {
        var cursors = output ? outputScans : scans;
        for (int i = 0; i < count; i++) {
            int index = output ? outputCursor : cursor;
            if (index >= ports.size()) index = 0;
            var port = ports.get(index++);
            if (output) outputCursor = index; else cursor = index;
            if (port.connected()) {
                if (org.ae2ts.ae2ts.meinterface.TimeTechInterfacePart.blocksVector(host.getLevel(), port.target(), port.targetFace())) continue;
                var value = settings(port);
                if (output ? !value.outputEnabled() : !value.inputEnabled()) continue;
                long scan = cursors.getOrDefault(port.number(), 0L);
                cursors.put(port.number(), scan + 1);
                var mode = output ? value.output() : value.input();
                if (!host.getMainNode().isActive()) {
                    if (mode == VectorResourceMode.TIME || mode == VectorResourceMode.REJECT) continue;
                    mode = VectorResourceMode.ITEMS;
                }
                if (output) VectorTransfer.push(host, port, scan, mode);
                else VectorTransfer.pull(host, port, scan, mode);
            }
        }
    }
    public void save(CompoundTag root) {
        var data = new CompoundTag();
        data.putUUID("Identity", identity);
        data.putInt("NextNumber", nextNumber);
        data.putInt("InputMode", inputMode.ordinal());
        data.putInt("OutputMode", outputMode.ordinal());
        data.putInt("AccelerationTier", accelerationTier);
        data.putBoolean("Output", outputEnabled);
        data.putBoolean("InputEnabled", inputEnabled);
        data.putBoolean("OutputEnabled", outputEnabled);
        data.putBoolean("Display", display);
        var list = new ListTag();
        for (var port : ports) {
            var tag = new CompoundTag();
            tag.putInt("Number", port.number());
            tag.putLong("ChannelOrder", channelOrder(port.number()));
            tag.putByte("Face", (byte) port.face().ordinal());
            var value = settings.get(port.number());
            if (value != null) {
                var own = new CompoundTag();
                own.putInt("Input", value.input().ordinal()); own.putInt("Output", value.output().ordinal());
                own.putBoolean("InputEnabled", value.inputEnabled()); own.putBoolean("OutputEnabled", value.outputEnabled());
                own.putInt("Tier", value.tier()); tag.put("Settings", own);
            }
            if (port.connected()) {
                tag.putLong("Target", port.target().asLong());
                tag.putByte("TargetFace", (byte) port.targetFace().ordinal());
            }
            list.add(tag);
        }
        data.put("Ports", list);
        root.put("Ae2tsVector", data);
    }
    public void load(CompoundTag root) {
        var data = root.getCompound("Ae2tsVector");
        accelerationTier = compatibleTier(data.getInt("AccelerationTier"));
        inputMode = data.contains("InputMode") ? VectorResourceMode.fromId(data.getInt("InputMode")) : VectorResourceMode.BOTH;
        outputMode = data.contains("OutputMode") ? VectorResourceMode.fromId(data.getInt("OutputMode")) : VectorResourceMode.BOTH;
        outputEnabled = data.contains("OutputEnabled") ? data.getBoolean("OutputEnabled") : data.getBoolean("Output");
        inputEnabled = data.contains("InputEnabled") ? data.getBoolean("InputEnabled") : !outputEnabled;
        inputEnabled &= inputMode != VectorResourceMode.REJECT;
        outputEnabled &= outputMode != VectorResourceMode.REJECT;
        display = !data.contains("Display") || data.getBoolean("Display");
        if (data.hasUUID("Identity")) identity = data.getUUID("Identity");
        ports.clear(); settings.clear(); channelOrders.clear(); cursor = 0; outputCursor = 0; scans.clear(); outputScans.clear(); inputClock.reset(); outputClock.reset();
        validationCursor = 0; lastValidationTick = Long.MIN_VALUE;
        nextNumber = 1;
        for (var value : data.getList("Ports", Tag.TAG_COMPOUND)) {
            var tag = (CompoundTag) value;
            var savedTarget = tag.contains("Target", Tag.TAG_LONG) ? BlockPos.of(tag.getLong("Target")) : null;
            var sourceFace = Direction.from3DDataValue(tag.getByte("Face"));
            var targetFace = savedTarget == null ? Direction.UP : Direction.from3DDataValue(tag.getByte("TargetFace"));
            var target = host.getBlockPos().equals(savedTarget)
                    || ports.stream().anyMatch(p -> savedTarget != null && savedTarget.equals(p.target()) && targetFace == p.targetFace()) ? null : savedTarget;
            int number = tag.contains("Number") ? tag.getInt("Number") : nextNumber;
            if (number < 1 || get(number) != null) continue;
            long channelOrder = Math.max(0, tag.getLong("ChannelOrder"));
            channelOrders.put(number, channelOrder);
            if (host.getLevel() instanceof net.minecraft.server.level.ServerLevel level) VectorChannelOrder.observe(level, channelOrder);
            nextNumber = Math.max(nextNumber, number + 1);
            if (target != null && tag.contains("Settings", Tag.TAG_COMPOUND)) {
                var own = tag.getCompound("Settings");
                var in = VectorResourceMode.fromId(own.getInt("Input")); var out = VectorResourceMode.fromId(own.getInt("Output"));
                settings.put(number, new Settings(in, out, in != VectorResourceMode.REJECT && own.getBoolean("InputEnabled"),
                        out != VectorResourceMode.REJECT && own.getBoolean("OutputEnabled"), compatibleTier(own.getInt("Tier"))));
            }
            ports.add(new Port(number, sourceFace, target,
                    target == null ? Direction.UP : targetFace));
        }
        nextNumber = Math.max(nextNumber, data.getInt("NextNumber"));
        isolateMultipleConnections();
        rebuild();
        org.ae2ts.ae2ts.vector.work.WorkTimeCollection.refresh(host);
    }
    public void write(RegistryFriendlyByteBuf data) {
        data.writeBoolean(display);
        data.writeEnum(inputMode); data.writeEnum(outputMode); data.writeBoolean(inputEnabled); data.writeBoolean(outputEnabled);
        data.writeVarInt(accelerationTier);
        data.writeVarInt(ports.size());
        for (var port : ports) {
            data.writeVarInt(port.number());
            data.writeEnum(port.face()); data.writeBoolean(port.connected());
            if (port.connected()) { data.writeBlockPos(port.target()); data.writeEnum(port.targetFace()); }
            var own = settings.get(port.number()); data.writeBoolean(own != null);
            if (own != null) {
                data.writeEnum(own.input()); data.writeEnum(own.output()); data.writeBoolean(own.inputEnabled());
                data.writeBoolean(own.outputEnabled()); data.writeVarInt(own.tier());
            }
        }
    }
    public void read(RegistryFriendlyByteBuf data) {
        display = data.readBoolean();
        inputMode = data.readEnum(VectorResourceMode.class); outputMode = data.readEnum(VectorResourceMode.class);
        inputEnabled = data.readBoolean(); outputEnabled = data.readBoolean();
        accelerationTier = compatibleTier(data.readVarInt());
        inputEnabled &= inputMode != VectorResourceMode.REJECT;
        outputEnabled &= outputMode != VectorResourceMode.REJECT;
        int count = data.readVarInt();
        if (count < 0 || count > data.readableBytes() / 2) throw new IllegalArgumentException("Invalid vector port count");
        ports.clear(); settings.clear();
        for (int i = 0; i < count; i++) {
            int number = data.readVarInt();
            var face = data.readEnum(Direction.class);
            boolean linked = data.readBoolean();
            ports.add(new Port(number, face, linked ? data.readBlockPos() : null,
                    linked ? data.readEnum(Direction.class) : Direction.UP));
            if (data.readBoolean()) {
                var in = data.readEnum(VectorResourceMode.class); var out = data.readEnum(VectorResourceMode.class);
                boolean input = data.readBoolean(), output = data.readBoolean(); int tier = compatibleTier(data.readVarInt());
                settings.put(number,new Settings(in,out,input && in != VectorResourceMode.REJECT,output && out != VectorResourceMode.REJECT,tier));
            }
        }
        isolateMultipleConnections();
        rebuild();
    }
}
