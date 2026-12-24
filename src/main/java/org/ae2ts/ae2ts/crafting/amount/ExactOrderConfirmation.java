package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.stacks.AEKey;

public interface ExactOrderConfirmation {
    void ae2ts$planExact(AEKey key, ExactCount amount, String expression);
    default void ae2ts$branchCount(appeng.api.stacks.AEItemKey pattern,ExactCount executions){throw new UnsupportedOperationException();}
    default void ae2ts$branchCount(appeng.api.stacks.AEItemKey pattern,AEKey output,ExactCount executions){ae2ts$branchCount(pattern,executions);}
    default ExactCraftingPlan ae2ts$currentExactPlan(){return null;}
    default void ae2ts$patternReplaced(net.minecraft.world.item.ItemStack before,net.minecraft.world.item.ItemStack after){}
}
