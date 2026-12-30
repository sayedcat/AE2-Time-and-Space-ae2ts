package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.stacks.AEKey;
import appeng.menu.me.crafting.CraftingPlanSummary;
import appeng.menu.me.crafting.CraftingPlanSummaryEntry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

public final class ExactPlanSummary extends CraftingPlanSummary {
    public static final long MARKER = -1;
    public static final int MAX_ROWS = 65536;
    public static final int MAX_PACKET_BYTES = 900_000;
    private final ExactCount exactBytes;
    private final String expression;
    private boolean timePlanning;
    private AEKey target;
    private PlanCycleGraph cycles=PlanCycleGraph.EMPTY;
    public PlanCycleGraph cycles(){return cycles;}
    public ExactPlanSummary withCycles(PlanCycleGraph graph){cycles=java.util.Objects.requireNonNull(graph);return this;}
    public AEKey target(){return target;}
    public ExactPlanSummary withTarget(AEKey key){target=key;return this;}
    private boolean instantCompletion;
    public boolean instantCompletion(){return instantCompletion;}
    public ExactPlanSummary asInstantCompletion(){instantCompletion=true;return this;}
    public boolean timePlanning(){return timePlanning;}
    public ExactPlanSummary asTimePlan(){timePlanning=true;return this;}
    public ExactPlanSummary(ExactCount bytes, String expression, boolean simulation, List<CraftingPlanSummaryEntry> rows) {
        super(0, simulation, List.copyOf(rows));
        if (rows.size() > MAX_ROWS || expression.length() > OrderAmount.MAX_INPUT_LENGTH || bytes.signum() < 0)
            throw new IllegalArgumentException("Exact confirmation exceeds display limits");
        this.exactBytes = bytes; this.expression = expression;
    }
    public ExactCount exactBytes() { return exactBytes; }
    public String expression() { return expression; }
    @Override public long getUsedBytes() { return exactBytes.asLong().orElseThrow(() -> new ArithmeticException("Exact CPU capacity required")); }

    public static final class Entry extends CraftingPlanSummaryEntry {
        public final ExactCount missing, stored, crafting;
        public final boolean infiniteCompletion;
        public boolean memoryCrafting;
        public Entry(AEKey key, ExactCount missing, ExactCount stored, ExactCount crafting) {
            this(key,missing,stored,crafting,false);
        }
        public Entry(AEKey key,ExactCount missing,ExactCount stored,ExactCount crafting,boolean infiniteCompletion) {
            super(key, 0, 0, 0);
            this.infiniteCompletion = infiniteCompletion;
            this.missing = missing; this.stored = stored; this.crafting = crafting;
        }
        @Override public long getMissingAmount() { return missing.asLong().orElseThrow(); }
        @Override public long getStoredAmount() { return stored.asLong().orElseThrow(); }
        @Override public long getCraftAmount() { return crafting.asLong().orElseThrow(); }
        @Override public int compareTo(CraftingPlanSummaryEntry other) {
            if (!(other instanceof Entry row)) return super.compareTo(other);
            int result = row.missing.compareTo(missing);
            if (result == 0) result = row.crafting.compareTo(crafting);
            if (result == 0) result = row.stored.compareTo(stored);
            return result;
        }
    }
    private static final class Stats { ExactCount missing = ExactCount.ZERO, stored = ExactCount.ZERO, crafting = ExactCount.ZERO; }
    public static ExactPlanSummary from(ExactCraftingPlan plan, String expression) {
        return from(plan,expression,PlanCycleGraph.from(plan));
    }
    public static ExactPlanSummary from(ExactCraftingPlan plan,String expression,PlanCycleGraph graph) {
        var rows = new LinkedHashMap<AEKey, Stats>();
        plan.used().forEach((key, n) -> rows.computeIfAbsent(key,k -> new Stats()).stored = n);
        plan.infiniteCompletion().forEach((key,n) -> rows.computeIfAbsent(key,k -> new Stats()).missing = n);
        plan.missing().forEach((key, n) -> rows.computeIfAbsent(key,k -> new Stats()).missing = n);
        plan.emitted().forEach((key, n) -> rows.computeIfAbsent(key,k -> new Stats()).crafting = n);
        plan.tasks().forEach((pattern, times) -> pattern.getOutputs().forEach(output -> {
            var stats = rows.computeIfAbsent(output.what(), k -> new Stats());
            stats.crafting = stats.crafting.add(times.multiply(output.amount()));
        }));
        var result = new ArrayList<CraftingPlanSummaryEntry>();
        rows.forEach((key,stats) -> result.add(new Entry(key, stats.missing, stats.stored, stats.crafting,plan.infiniteCompletion().containsKey(key))));
        result.sort(CraftingPlanSummaryEntry::compareTo);
        var summary=new ExactPlanSummary(plan.bytes(), expression, plan.simulation(), result).withTarget(plan.output()).withCycles(graph);
        CraftingTreeCompat.attach(summary);return summary;
    }
    public void validatePacketSize(net.minecraft.core.RegistryAccess registries) {
        var buffer = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), registries);
        try { writeExact(buffer); } finally { buffer.release(); }
    }
    public void writeExact(RegistryFriendlyByteBuf buffer) {
        int start = buffer.writerIndex();
        buffer.writeVarLong(MARKER); buffer.writeVarInt(7);buffer.writeBoolean(timePlanning);buffer.writeBoolean(instantCompletion);
        buffer.writeBoolean(target!=null);if(target!=null)AEKey.writeKey(buffer,target);
        buffer.writeUtf(expression, OrderAmount.MAX_INPUT_LENGTH);
        writeCount(buffer, exactBytes); buffer.writeBoolean(isSimulation());
        buffer.writeVarInt(getEntries().size());
        for (var entry : getEntries()) {
            var row = (Entry)entry;
            AEKey.writeKey(buffer, row.getWhat());
            writeCount(buffer, row.missing); writeCount(buffer, row.stored); writeCount(buffer, row.crafting); buffer.writeBoolean(row.infiniteCompletion);buffer.writeBoolean(row.memoryCrafting);
            if (buffer.writerIndex() - start > MAX_PACKET_BYTES)
                throw new IllegalArgumentException("Exact confirmation is too large to send");
        }
        // Relationship metadata must never make an otherwise valid order fail.
        var graphBuffer=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),buffer.registryAccess());
        try{
            cycles.write(graphBuffer);
            if(buffer.writerIndex()-start+graphBuffer.readableBytes()>MAX_PACKET_BYTES)
                new PlanCycleGraph(cycles.cyclic(),true,List.of(),List.of()).write(buffer);
            else buffer.writeBytes(graphBuffer);
        }finally{graphBuffer.release();}
        if(buffer.writerIndex()-start>MAX_PACKET_BYTES)throw new IllegalArgumentException("Exact confirmation is too large to send");
    }
    public static ExactPlanSummary readExact(RegistryFriendlyByteBuf buffer) {
        if (buffer.readableBytes() > MAX_PACKET_BYTES) throw new IllegalArgumentException("Exact confirmation is too large");
        int version = buffer.readVarInt();
        if (version < 1 || version > 7) throw new IllegalArgumentException("Unknown exact plan version");
        boolean timePlanning=version>=3&&buffer.readBoolean();
        boolean instantCompletion=version>=4&&buffer.readBoolean();
        AEKey target=version>=5&&buffer.readBoolean()?java.util.Objects.requireNonNull(AEKey.readKey(buffer)):null;
        var expression = buffer.readUtf(OrderAmount.MAX_INPUT_LENGTH);
        var bytes = readCount(buffer);
        boolean simulation = buffer.readBoolean();
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_ROWS) throw new IllegalArgumentException("Invalid exact plan size");
        var rows = new ArrayList<CraftingPlanSummaryEntry>(count);
        for (int i = 0; i < count; i++) {var row=new Entry(java.util.Objects.requireNonNull(AEKey.readKey(buffer)),
                readCount(buffer), readCount(buffer), readCount(buffer),version >= 2 && buffer.readBoolean());row.memoryCrafting=version>=7&&buffer.readBoolean();rows.add(row);}
        var result=new ExactPlanSummary(bytes, expression, simulation, rows);
        if(version>=6)result.cycles=PlanCycleGraph.read(buffer);
        result.timePlanning=timePlanning;result.instantCompletion=instantCompletion;result.target=target;CraftingTreeCompat.attach(result);return result;
    }
    private static void writeCount(RegistryFriendlyByteBuf buffer, ExactCount count) { buffer.writeUtf(count.encode(), 65536); }
    private static ExactCount readCount(RegistryFriendlyByteBuf buffer) { return ExactCount.decode(buffer.readUtf(65536)); }
}
