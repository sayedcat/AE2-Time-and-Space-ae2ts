package org.ae2ts.ae2ts;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class BrainInterfaceClient {
    private BrainInterfaceClient() {}
    private static boolean holding, installed, hidden;

    static void update(BrainInterfaceNetwork.ImplantState state) {
        installed = state.installed();
        hidden = state.hidden();
        var mc = Minecraft.getInstance();
        // The vanilla close packet precedes this reply. Never replace an unrelated screen.
        if (state.openCreative() && mc.screen == null && mc.player != null && mc.player.isAlive()
                && mc.player.containerMenu == mc.player.inventoryMenu && mc.gameMode != null && mc.gameMode.hasInfiniteItems()) {
            mc.setScreen(new InventoryScreen(mc.player));
        }
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        installed = hidden = holding = false;
    }

    @SubscribeEvent public static void open(ScreenEvent.Opening event) {
        if (!installed || !(event.getNewScreen() instanceof InventoryScreen)) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator() || mc.player.containerMenu != mc.player.inventoryMenu
                || !mc.player.inventoryMenu.getCarried().isEmpty()) return;
        // Leave the vanilla inventory (including creative tabs) accessible on Shift + E.
        if (net.minecraft.client.gui.screens.Screen.hasShiftDown()
                || hidden && mc.gameMode != null && mc.gameMode.hasInfiniteItems()) return;
        event.setCanceled(true);
        PacketDistributor.sendToServer(new BrainInterfaceNetwork.OpenInventory());
    }

    @SubscribeEvent public static void creativeButton(ScreenEvent.Init.Post event) {
        if (!installed || !(event.getScreen() instanceof CreativeModeInventoryScreen screen)) return;
        // Stay outside the tabs, search box, item grid and page buttons.
        event.addListener(Button.builder(Component.literal("+"), button -> {
            var mc = Minecraft.getInstance();
            if (mc.screen != screen || mc.player == null || !mc.player.isCreative()
                    || mc.player.containerMenu != screen.getMenu() || !screen.getMenu().getCarried().isEmpty()) return;
            PacketDistributor.sendToServer(new BrainInterfaceNetwork.OpenInventory());
        }).bounds(screen.getGuiLeft()-22, screen.getGuiTop(), 20, 20)
                .tooltip(Tooltip.create(Component.translatable("gui.ae2ts.brain.show"))).build());
    }
    @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        var mc=net.minecraft.client.Minecraft.getInstance();
        boolean held=mc.player!=null&&mc.screen==null&&!mc.isPaused()&&mc.options.keyUse.isDown()
                &&mc.player.isShiftKeyDown()&&mc.player.getMainHandItem().isEmpty()&&mc.player.getOffhandItem().isEmpty()
                &&mc.hitResult!=null&&mc.hitResult.getType()==net.minecraft.world.phys.HitResult.Type.MISS;
        if(mc.getConnection()!=null&&(held||holding))PacketDistributor.sendToServer(new BrainInterfaceNetwork.RemoveImplant(held));
        holding=held;
    }
}
