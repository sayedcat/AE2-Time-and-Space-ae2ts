package org.ae2ts.ae2ts.machine;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/** A row keeps its identity across reordering and reloads, even when its recipe is reused. */
public record ProcessingTask(UUID id, Phase phase) {
    public enum Phase { RUNNING, PAUSED, REFUNDING }
    public enum Action { PAUSE, RESUME, STOP }

    public static ProcessingTask start() {
        return new ProcessingTask(UUID.randomUUID(), Phase.RUNNING);
    }

    public boolean paused() { return phase == Phase.PAUSED; }
    public boolean refunding() { return phase == Phase.REFUNDING; }

    public ProcessingTask change(Action action) {
        if (refunding()) return this;
        Phase next = switch (action) {
            case PAUSE -> Phase.PAUSED;
            case RESUME -> Phase.RUNNING;
            case STOP -> Phase.REFUNDING;
        };
        return next == phase ? this : new ProcessingTask(id, next);
    }

    public void save(CompoundTag tag) {
        tag.putUUID("TaskId", id);
        tag.putBoolean("Paused", paused());
        tag.putBoolean("Refunding", refunding());
    }

    public static ProcessingTask load(CompoundTag tag) {
        return new ProcessingTask(tag.hasUUID("TaskId") ? tag.getUUID("TaskId") : UUID.randomUUID(),
                tag.getBoolean("Refunding") ? Phase.REFUNDING : tag.getBoolean("Paused") ? Phase.PAUSED : Phase.RUNNING);
    }

    void write(FriendlyByteBuf buf) {
        buf.writeUUID(id);
        buf.writeEnum(phase);
    }

    static ProcessingTask read(FriendlyByteBuf buf) {
        return new ProcessingTask(buf.readUUID(), buf.readEnum(Phase.class));
    }
}
