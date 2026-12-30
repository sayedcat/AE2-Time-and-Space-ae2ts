package org.ae2ts.ae2ts.entity;

public interface LargeDrop {
    int VANILLA_LIMIT = 256;

    long ae2ts$count();
    void ae2ts$count(long count);
    boolean ae2ts$hasReserve();
    void ae2ts$fanProcessingTick();
    boolean ae2ts$consumedWindow();
    /** Leave only the exposed stack on this entity before a recipe takes ownership of it. */
    boolean ae2ts$separateInput();
    int ae2ts$pickupDelay();
}
