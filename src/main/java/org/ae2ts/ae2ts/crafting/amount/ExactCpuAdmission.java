package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.networking.crafting.*;
import java.util.function.Supplier;

public final class ExactCpuAdmission {
    private record Pending(ICraftingPlan shell, ExactCraftingPlan plan) {}
    private static final ThreadLocal<Pending> CURRENT = new ThreadLocal<>();
    public static ICraftingSubmitResult submit(ICraftingPlan shell, ExactCraftingPlan plan,
            Supplier<ICraftingSubmitResult> submit) {
        var previous=CURRENT.get();
        CURRENT.set(new Pending(shell,plan));
        try { return submit.get(); }
        finally { if(previous==null)CURRENT.remove();else CURRENT.set(previous); }
    }
    public static void attached(Object logic, ICraftingPlan shell, ICraftingSubmitResult result) {
        var pending=CURRENT.get();
        if(pending!=null&&pending.shell()==shell&&result.successful())ExactCpuJob.attach(logic,pending.plan(),shell);
    }
    public static ExactCraftingPlan notificationPlan(){var p=CURRENT.get();return p==null?null:p.plan();}
    private ExactCpuAdmission() {}
}
