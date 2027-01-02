package org.ae2ts.ae2ts.wormhole.client;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.ae2ts.ae2ts.wormhole.WormholeNetwork.*;
import org.ae2ts.ae2ts.wormhole.WormholeView;

@EventBusSubscriber(modid="ae2ts", value=Dist.CLIENT)
public final class WormholeClient {
    static List<Opening> openings = List.of();
    static final Map<GlobalPos,WormholeView> views = new HashMap<>();
    static GlobalPos arriving;
    private static Transfer transition;
    private static Vec3 movement;
    private static long deadline;

    public static void visible(Visible packet) {
        openings = packet.openings();
        prune();
    }

    public static void receive(WormholeView packet) {
        if (openings.stream().anyMatch(m -> packet.at().equals(m.to()))) views.put(packet.at(),packet);
    }

    private static void prune() {
        views.keySet().removeIf(k -> !k.equals(arriving) && openings.stream().noneMatch(m -> k.equals(m.to())));
        WormholeRenderer.prune(views.keySet());
    }

    public static void transfer(Transfer t) {
        var mc=Minecraft.getInstance();
        if (mc.player==null || mc.level==null) return;
        if (t.begin()) {
            if (mc.level.dimension()!=t.from().dimension()) return;
            if (arriving!=null) {
                arriving=null;
                prune();
            }
            movement=mc.player.getDeltaMovement();
            transition=t;
            deadline=System.nanoTime()+5_000_000_000L;
            return;
        }
        if (transition==null || !transition.from().equals(t.from()) || !transition.to().equals(t.to())) return;
        transition=null;
        if (mc.level.dimension()!=t.to().dimension()) return;
        mc.player.setDeltaMovement(movement);
        mc.player.fallDistance=0;
        // The server has already sent the landing chunk. Use the live destination sample
        // as a temporary backdrop until the terrain renderer finishes compiling it.
        if (!mc.levelRenderer.isSectionCompiled(mc.player.blockPosition()) && views.containsKey(t.to())) {
            arriving=t.to();
            deadline=System.nanoTime()+3_000_000_000L;
        }
    }

    public static boolean changingDimension() {
        return transition!=null && transition.from().dimension()!=transition.to().dimension()
                && System.nanoTime()<deadline;
    }

    @SubscribeEvent public static void screen(ScreenEvent.Opening event) {
        if (changingDimension() && event.getNewScreen() instanceof ReceivingLevelScreen) event.setCanceled(true);
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        if (System.nanoTime()>=deadline) transition=null;
        if (arriving!=null && (mc.player==null || mc.level==null || mc.level.dimension()!=arriving.dimension()
                || System.nanoTime()>=deadline || mc.levelRenderer.isSectionCompiled(mc.player.blockPosition()))) {
            arriving=null;
            prune();
        }
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        transition=null; arriving=null;
        openings=List.of();
        views.clear();
        prune();
    }
    private WormholeClient() {}
}
