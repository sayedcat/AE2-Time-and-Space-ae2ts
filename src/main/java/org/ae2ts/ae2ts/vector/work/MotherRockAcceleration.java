package org.ae2ts.ae2ts.vector.work;

import appeng.api.config.Actionable;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.ae2ts.ae2ts.motherrock.*;
import org.ae2ts.ae2ts.substance.TimeKey;

/** Random-growth acceleration for time and Lux rocks only; never selects spatial natural ticks. */
public final class MotherRockAcceleration {
    private static final class Frame {long tick=Long.MIN_VALUE;final Set<BlockPos> targets=new HashSet<>();}
    private static final Map<ServerLevel,Frame> LAST=new WeakHashMap<>();
    public static void tick(ServerLevel level,BlockPos pos){
        if(!level.hasChunkAt(pos))return;
        var state=level.getBlockState(pos);
        if(!(state.getBlock() instanceof TimeCrystalMotherRockBlock)&&!(state.getBlock() instanceof LuxMotherRockBlock))return;
        var frame=LAST.computeIfAbsent(level,k->new Frame());long now=level.getGameTime();
        if(frame.tick!=now){frame.targets.clear();frame.tick=now;}
        var clocks=frame.targets;
        if(clocks.contains(pos)||!WorkTimeCollection.participants(level,pos,false).isEmpty())return;
        var suppliers=new ArrayList<>(WorkTimeCollection.participants(level,pos,true));
        suppliers.removeIf(h->h.timeAccelerationTier(pos)<0);
        suppliers.sort(Comparator.comparingInt((org.ae2ts.ae2ts.meinterface.TimeTechInterfaceHost h)->h.timeAccelerationTier(pos)).reversed());
        for(var host:suppliers){
            int tier=host.timeAccelerationTier(pos);if(tier!=suppliers.getFirst().timeAccelerationTier(pos))break;
            var grid=host.timeLogic().grid();if(grid==null)continue;
            var inv=grid.getStorageService().getInventory();var source=host.timeLogic().source();long cost=WorkTimeAcceleration.costMilliBuckets(tier);
            if(inv.extract(TimeKey.INSTANCE,cost,Actionable.SIMULATE,source)!=cost)continue;
            long paid=inv.extract(TimeKey.INSTANCE,cost,Actionable.MODULATE,source);
            if(paid!=cost){if(paid>0){long returned=inv.insert(TimeKey.INSTANCE,paid,Actionable.MODULATE,source);if(returned<paid)host.getReturnInventory().receive(TimeKey.INSTANCE,paid-returned,n->n);}continue;}
            clocks.add(pos.immutable());
            for(int i=1;i<(128<<tier);i++){
                var live=level.getBlockState(pos);
                if(live.getBlock()!=state.getBlock()||!host.timeLogic().online())break;
                live.randomTick(level,pos,level.random);
            }
            return;
        }
    }
    private MotherRockAcceleration(){}
}
