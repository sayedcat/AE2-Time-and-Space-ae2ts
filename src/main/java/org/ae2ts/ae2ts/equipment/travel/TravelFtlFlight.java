package org.ae2ts.ae2ts.equipment.travel;

import java.math.BigInteger;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.ae2ts.ae2ts.equipment.gravity.GravityProbeControl;

/** Server-owned, session-only fourfold acceleration without integer overflow. */
@EventBusSubscriber(modid="ae2ts")
public final class TravelFtlFlight {
    public static final BigInteger INITIAL=BigInteger.valueOf(2);
    private static final BigInteger ESCAPE=BigInteger.valueOf(8192),LIGHT=BigInteger.valueOf(65536);
    private static final Map<Player,Session> SESSIONS=new WeakHashMap<>();
    private static final class Session {
        ItemStack armor;Object dimension;int ticks;BigInteger speed=INITIAL;
        Session(Player p){armor=p.getItemBySlot(EquipmentSlot.CHEST).copy();dimension=p.level().dimension();}
    }
    public static boolean active(Player p){return p.isAlive()&&!p.isSpectator()&&!p.isPassenger()&&!p.onGround()
            &&p.getAbilities().flying&&GravityProbeControl.flight(p)
            &&TravelArmorModules.tier(p.getItemBySlot(EquipmentSlot.CHEST))==5;}
    public static BigInteger speed(Player p){var s=SESSIONS.get(p);return active(p)&&s!=null?s.speed:INITIAL;}
    public static int warning(BigInteger speed){return speed.compareTo(LIGHT)>=0?2:speed.compareTo(ESCAPE)>=0?1:0;}
    public static void advance(ServerPlayer p){
        var s=SESSIONS.get(p);
        if(!active(p)){
            org.ae2ts.ae2ts.genesis.GenesisTrigger.advance(p,false,INITIAL);
            if(s!=null){SESSIONS.remove(p);send(p,INITIAL);}return;
        }
        if(s==null||!ItemStack.matches(s.armor,p.getItemBySlot(EquipmentSlot.CHEST))||s.dimension!=p.level().dimension()){
            org.ae2ts.ae2ts.genesis.GenesisTrigger.advance(p,false,INITIAL);
            s=new Session(p);SESSIONS.put(p,s);send(p,INITIAL);
        }
        if(++s.ticks==60){s.ticks=0;s.speed=s.speed.shiftLeft(2);send(p,s.speed);}
        org.ae2ts.ae2ts.genesis.GenesisTrigger.advance(p,true,s.speed);
    }
    private static void send(ServerPlayer p,BigInteger speed){
        if(p.connection.hasChannel(TravelArmorNetwork.FlightState.TYPE))
            PacketDistributor.sendToPlayer(p,new TravelArmorNetwork.FlightState(p.level().dimension().location(),speed));
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post event){if(event.getEntity() instanceof ServerPlayer p)advance(p);}
    private TravelFtlFlight(){}
}
