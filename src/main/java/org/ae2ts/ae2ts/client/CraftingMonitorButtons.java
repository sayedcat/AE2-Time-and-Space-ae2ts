package org.ae2ts.ae2ts.client;

import appeng.client.gui.me.crafting.CraftingCPUScreen;
import appeng.client.gui.widgets.AE2Button;
import appeng.menu.me.crafting.CraftingStatusMenu;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.ExecuteNow;
import org.ae2ts.ae2ts.mixin.CraftingCPUScreenAccessor;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class CraftingMonitorButtons {
    private CraftingMonitorButtons() {}
    private static final java.util.Map<Object,java.lang.ref.WeakReference<AE2Button>> BUTTONS=new java.util.WeakHashMap<>();

    @SubscribeEvent
    public static void updateExecuteNowButton(ScreenEvent.Render.Pre event) {
        if(event.getScreen() instanceof CraftingCPUScreen<?> screen) {
            var reference=BUTTONS.get(screen);var button=reference==null?null:reference.get();if(button==null)return;
            boolean allowed=screen.getMenu() instanceof org.ae2ts.ae2ts.crafting.ImmediateExecutionMenu state
                    &&state.ae2ts$canExecuteImmediately();
            button.visible=allowed;button.active=allowed;
        }
    }

    @SubscribeEvent
    public static void addExecuteNowButton(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof CraftingCPUScreen<?> screen)) {
            return;
        }

        var suspend = ((CraftingCPUScreenAccessor) screen).ae2ts$getSuspendButton();
        long[] lastRequest = {Long.MIN_VALUE};
        var execute=new AE2Button(
                suspend.getX() - 80, suspend.getY(), 70, suspend.getHeight(),
                Component.translatable("gui.ae2ts.crafting.execute_now"), button -> {
                    long now = net.minecraft.Util.getMillis();
                    if (lastRequest[0] != Long.MIN_VALUE && now - lastRequest[0] < 100) return;
                    lastRequest[0] = now;
                    var menu = screen.getMenu();
                    if(!(menu instanceof org.ae2ts.ae2ts.crafting.ImmediateExecutionMenu state)
                            ||!state.ae2ts$canExecuteImmediately())return;
                    int selectedCpu = menu instanceof CraftingStatusMenu status ? status.getSelectedCpuSerial() : -1;
                    var order = ((CraftingCPUScreenAccessor)screen).ae2ts$getVisualEntries().stream()
                            .map(appeng.menu.me.crafting.CraftingStatusEntry::getWhat).filter(java.util.Objects::nonNull)
                            .limit(org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.MAX_ORDER_KEYS).toList();
                    PacketDistributor.sendToServer(new ExecuteNow(menu.containerId, selectedCpu, order));
                });
        execute.visible=false;execute.active=false;
        BUTTONS.put(screen,new java.lang.ref.WeakReference<>(execute));event.addListener(execute);
    }
}
