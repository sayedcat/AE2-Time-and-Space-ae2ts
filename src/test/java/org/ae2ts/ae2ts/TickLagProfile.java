package org.ae2ts.ae2ts;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.server.level.ServerPlayer;
import java.nio.file.*;
import java.util.*;

/** Diagnostic-only replica run; never registered in the production artifact. */
@EventBusSubscriber(modid="ae2ts")
public final class TickLagProfile {
    private static long start,tickStart;
    private static int ticks;
    private static ServerPlayer player;
    private static final List<Long> times=new ArrayList<>();
    @SubscribeEvent public static void before(ServerTickEvent.Pre event){tickStart=System.nanoTime();}
    @SubscribeEvent public static void after(ServerTickEvent.Post event)throws Exception{
        var server=event.getServer();if(start==0)start=System.nanoTime();ticks++;
        if(ticks==20){
            var profile=new com.mojang.authlib.GameProfile(UUID.randomUUID(),"LagProfile");
            var cookie=net.minecraft.server.network.CommonListenerCookie.createInitial(profile,false);
            player=new ServerPlayer(server,server.overworld(),profile,cookie.clientInformation());
            var connection=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
            new io.netty.channel.embedded.EmbeddedChannel(connection);
            net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
            server.getPlayerList().placeNewPlayer(connection,player,cookie);
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            player.teleportTo(-6.9,-60,-33.6);
            server.overworld().setWeatherParameters(6000,0,false,false);
        }
        if(ticks>100)times.add(System.nanoTime()-tickStart);
        if(ticks%200==0){var recent=times.stream().skip(Math.max(0,times.size()-200)).mapToLong(Long::longValue).summaryStatistics();System.out.println("LAG PROFILE ticks="+ticks+" meanMs="+recent.getAverage()/1e6+" maxMs="+recent.getMax()/1e6);}
        if(System.nanoTime()-start>140_000_000_000L){
            var sorted=times.stream().mapToLong(Long::longValue).sorted().toArray();
            String report="samples="+sorted.length+" meanMs="+Arrays.stream(sorted).average().orElse(0)/1e6+" medianMs="+sorted[sorted.length/2]/1e6+" p95Ms="+sorted[(int)(sorted.length*.95)]/1e6+" maxMs="+sorted[sorted.length-1]/1e6;
            Files.writeString(Path.of("tick-profile.txt"),report);System.out.println("LAG PROFILE FINAL "+report);server.halt(false);
        }
    }
}
