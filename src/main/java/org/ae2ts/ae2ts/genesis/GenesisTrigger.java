package org.ae2ts.ae2ts.genesis;

import java.math.BigInteger;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.ae2ts.ae2ts.dimension.TimeCollapseDimension;

public final class GenesisTrigger {
    private static final Map<ServerPlayer,Integer> TICKS=new WeakHashMap<>();
    private static final Set<ServerPlayer> PENDING=Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<ServerPlayer,Integer> FAILED=new WeakHashMap<>();
    public static int progress(ServerPlayer p){return TICKS.getOrDefault(p,0);}
    public static void advance(ServerPlayer p,boolean flying,BigInteger speed){
        if(PENDING.contains(p))return;
        if(FAILED.containsKey(p)){
            if(!flying||p.server.getTickCount()>=FAILED.get(p))FAILED.remove(p);
            else return;
        }
        if(!qualifies(p,flying,speed)){if(TICKS.remove(p)!=null)sendProgress(p,0);return;}
        int ticks=TICKS.merge(p,1,Integer::sum);
        if(ticks==1||ticks%20==0)sendProgress(p,ticks);
        if(ticks<100)return;TICKS.remove(p);
        try{
            long started=System.nanoTime();
            p.closeContainer();
            var ledger=GenesisLedger.open(p.server,true);
            GenesisOffline.prepare(p,ledger);
            ledger.snapshot(p);
            PENDING.add(p);
            com.mojang.logging.LogUtils.getLogger().info("Genesis crossing ready: player={}, speed={}, preparation={}ms",p.getGameProfile().getName(),speed,(System.nanoTime()-started)/1_000_000);
            PacketDistributor.sendToPlayer(p,new GenesisNetwork.Cross());
        }catch(Exception e){
            com.mojang.logging.LogUtils.getLogger().error("Genesis crossing preparation failed",e);
            p.sendSystemMessage(Component.translatable("ae2ts.genesis.failed").append(": "+e.getMessage()));
            FAILED.put(p,p.server.getTickCount()+200);
            sendProgress(p,0);
        }
    }
    private static void sendProgress(ServerPlayer p,int ticks){
        if(p.connection.hasChannel(GenesisNetwork.Progress.TYPE))PacketDistributor.sendToPlayer(p,new GenesisNetwork.Progress(ticks));
    }
    public static boolean qualifies(ServerPlayer p,boolean flying,BigInteger speed){
        var s=p.server;
        return flying&&speed.compareTo(BigInteger.valueOf(65536))>=0&&p.level().dimension().equals(TimeCollapseDimension.KEY)
                &&s.isSingleplayer()&&!s.isPublished()&&s.isSingleplayerOwner(p.getGameProfile())&&s.getPlayerCount()==1;
    }
    public static boolean pending(ServerPlayer p){return PENDING.contains(p);}
    private GenesisTrigger(){}
}
