package org.ae2ts.ae2ts.crafting.amount;

import appeng.client.gui.me.crafting.CraftAmountScreen;
import net.minecraft.client.Minecraft;

public final class OrderAmountClient {
    private OrderAmountClient() {}
    public static void planningState(OrderAmountNetwork.PlanningState payload) {
        var menu=Minecraft.getInstance().player==null?null:Minecraft.getInstance().player.containerMenu;
        if(menu instanceof TimePlanningMenu state&&menu.containerId==payload.containerId())state.ae2ts$planningState(payload.state());
    }
    public static void restore(OrderAmountNetwork.Restore payload) {
        var client = Minecraft.getInstance();
        if (client.screen instanceof CraftAmountScreen screen && screen.getMenu().containerId == payload.containerId()) {
            ((OrderAmountRestoration)screen).ae2ts$restoreOrder(payload.expression());
        }
    }
}
