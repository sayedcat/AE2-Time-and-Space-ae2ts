package org.ae2ts.ae2ts.equipment.parity;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid="ae2ts")
public final class ParityWatchEvents {
    @SubscribeEvent public static void started(net.neoforged.neoforge.event.server.ServerStartedEvent e){ParityWatchState.get(e.getServer().overworld()).applyTickRate(e.getServer());}
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof ServerPlayer p)ParityWatchNetwork.send(p);}
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p)ParityWatchNetwork.send(p);}
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){if(e.getEntity() instanceof ServerPlayer p)ParityWatchNetwork.send(p);}
    private ParityWatchEvents(){}
}
