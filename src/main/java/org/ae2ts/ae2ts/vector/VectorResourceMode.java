package org.ae2ts.ae2ts.vector;

import appeng.api.stacks.AEKey;
import org.ae2ts.ae2ts.substance.TimeKey;

public enum VectorResourceMode {
    TIME, ITEMS, BOTH, REJECT;
    public boolean accepts(AEKey key) {
        return this != REJECT && key != null && (this == BOTH || (key == TimeKey.INSTANCE) == (this == TIME));
    }
    public VectorResourceMode next() { return values()[(ordinal() + 1) % values().length]; }
    public static VectorResourceMode output(boolean items, boolean time) {
        return items ? time ? BOTH : ITEMS : time ? TIME : REJECT;
    }
    public boolean outputsResources() { return this==ITEMS||this==BOTH; }
    public static VectorResourceMode fromId(int id) { return id >= 0 && id < values().length ? values()[id] : BOTH; }
}
