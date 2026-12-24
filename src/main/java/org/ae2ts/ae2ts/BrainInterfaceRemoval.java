package org.ae2ts.ae2ts;

import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Server-clock hold gesture. Packets report input only and never advance elapsed time. */
@EventBusSubscriber(modid="ae2ts")
public final class BrainInterfaceRemoval {
    public static final int HOLD_TICKS=60;
    private static final Map<ServerPlayer,Hold> HOLDS=new WeakHashMap<>();
    private static final class Hold {
        final long start;final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;
        long lastInput;
        Hold(ServerPlayer player){start=lastInput=player.serverLevel().getGameTime();dimension=player.level().dimension();}
    }
    public static boolean eligible(ServerPlayer player){
        if(!player.isAlive()||player.isSpectator()||!player.isShiftKeyDown()||!player.getMainHandItem().isEmpty()
                ||!player.getOffhandItem().isEmpty()||player.containerMenu!=player.inventoryMenu||!BrainInterfaceManager.hasImplant(player))return false;
        double reach=player.blockInteractionRange();
        if(player.pick(reach,0,false).getType()!=HitResult.Type.MISS)return false;
        var start=player.getEyePosition();var end=start.add(player.getViewVector(0).scale(reach));
        for(var entity:player.level().getEntities(player,player.getBoundingBox().expandTowards(end.subtract(start)).inflate(1),e->e.isPickable()&&!e.isSpectator())){
            var box=entity.getBoundingBox().inflate(entity.getPickRadius());
            if(box.contains(start)||box.clip(start,end).isPresent())return false;
        }
        return true;
    }
    public static void input(ServerPlayer player,boolean held){
        if(!held||!eligible(player)){HOLDS.remove(player);return;}
        long now=player.serverLevel().getGameTime();var hold=HOLDS.get(player);
        if(hold==null||hold.dimension!=player.level().dimension()||now<hold.lastInput||now-hold.lastInput>2){hold=new Hold(player);HOLDS.put(player,hold);}
        hold.lastInput=now;
    }
    public static void tick(ServerPlayer player){
        var hold=HOLDS.get(player);if(hold==null)return;
        long now=player.serverLevel().getGameTime();
        if(!eligible(player)||hold.dimension!=player.level().dimension()||now<hold.lastInput||now-hold.lastInput>2){HOLDS.remove(player);return;}
        if(now-hold.start>=HOLD_TICKS){HOLDS.remove(player);BrainInterfaceManager.uninstall(player);}
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event){
        for(var player:List.copyOf(HOLDS.keySet())){
            if(event.getServer().getPlayerList().getPlayer(player.getUUID())!=player){HOLDS.remove(player);continue;}
            tick(player);
        }
    }
    @SubscribeEvent public static void logout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event){HOLDS.remove(event.getEntity());}
    private BrainInterfaceRemoval(){}
}
