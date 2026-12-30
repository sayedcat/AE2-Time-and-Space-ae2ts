package org.ae2ts.ae2ts.crafting.amount;

public interface TimePlanningMenu {
    // A native preview with a spatial execution option. Never enables the time planning screen.
    int NATIVE_INSTANT = -1;
    /** A completed summary is authoritative; a stale calculation state cannot opt another planner in. */
    static boolean active(appeng.menu.me.crafting.CraftConfirmMenu menu) {
        var plan=menu.getPlan();
        return plan!=null ? plan instanceof ExactPlanSummary exact&&exact.timePlanning()
                : menu instanceof TimePlanningMenu state&&state.ae2ts$planningState()>0;
    }
    int ae2ts$planningState();
    void ae2ts$planningState(int state);
}
