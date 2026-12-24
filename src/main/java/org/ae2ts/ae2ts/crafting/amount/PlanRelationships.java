package org.ae2ts.ae2ts.crafting.amount;

public interface PlanRelationships {
    PlanCycleGraph ae2ts$relationships();
    void ae2ts$relationships(PlanCycleGraph graph);
    static PlanCycleGraph graph(appeng.menu.me.crafting.CraftingPlanSummary summary){
        return summary instanceof ExactPlanSummary exact?exact.cycles():summary instanceof PlanRelationships data?data.ae2ts$relationships():PlanCycleGraph.EMPTY;
    }
}
