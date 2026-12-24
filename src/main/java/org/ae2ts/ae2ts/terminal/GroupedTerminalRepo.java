package org.ae2ts.ae2ts.terminal;

import appeng.menu.me.common.GridInventoryEntry;

public interface GroupedTerminalRepo {
    TerminalPartitions ae2ts$partitions();
    void ae2ts$setPartitions(TerminalPartitions preferences);
    boolean ae2ts$toggleGroup(GridInventoryEntry entry);
    void ae2ts$refreshPartitions();
    long ae2ts$viewRevision();
}
