package org.ae2ts.ae2ts.crafting.amount;

public interface PlanningPatternMenu {
    PlanningPatterns.Session ae2ts$patternSession();
    void ae2ts$patternSession(PlanningPatterns.Session session);
    PlanningPatterns.View ae2ts$patternView();
    void ae2ts$patternView(PlanningPatterns.View view);
    void ae2ts$patternsChanged();
    boolean ae2ts$patternsDirty();
    void ae2ts$patternRemoved(net.minecraft.world.item.ItemStack stack);
    java.util.Collection<appeng.api.crafting.IPatternDetails> ae2ts$plannedPatterns();
}
