package org.ae2ts.ae2ts.compat.create;

import java.util.*;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity;
import org.ae2ts.ae2ts.vector.VectorResourceMode;

public final class VectorKineticNetwork {
    private static final Map<Level,Map<BlockPos,Map<BlockPos,Float>>> LEVELS=new WeakHashMap<>();
    private static final Map<Level,Map<BlockPos,KineticBlockEntity>> ENTITIES=new WeakHashMap<>();
    public static float ratio(Axis from,Axis to) { return (from==Axis.Y)==(to==Axis.Y)?1:-1; }
    public static boolean initialized(Level level){return LEVELS.containsKey(level);}
    private static KineticBlockEntity kinetic(Level level,BlockPos pos) {
        return level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof KineticBlockEntity be
                && !be.isRemoved() && be.getBlockState().getBlock() instanceof IRotate ? be:null;
    }
    public static float modifier(KineticBlockEntity from,KineticBlockEntity to) {
        var graph=LEVELS.get(from.getLevel());
        if(graph==null || from.getLevel()!=to.getLevel()) return 0;
        return graph.getOrDefault(from.getBlockPos(),Map.of()).getOrDefault(to.getBlockPos(),0f);
    }
    public static void neighbours(KineticBlockEntity be,List<BlockPos> positions) {
        var graph=LEVELS.get(be.getLevel());if(graph==null)return;
        for(var pos:graph.getOrDefault(be.getBlockPos(),Map.of()).keySet())
            if(kinetic(be.getLevel(),pos)!=null && !positions.contains(pos))positions.add(pos);
    }
    public static void refresh(ServerLevel level,Collection<TimeTechInterfaceBlockEntity> hosts) {
        var next=new HashMap<BlockPos,Map<BlockPos,Float>>();
        for(var host:hosts) {
            if(host.isRemoved() || !level.hasChunkAt(host.getBlockPos()) || level.getBlockEntity(host.getBlockPos())!=host || host.getMainNode().isActive())continue;
            var inputs=new ArrayList<KineticBlockEntity>();var outputs=new ArrayList<KineticBlockEntity>();
            var links=host.vectorConnections();
            for(var port:links.ports()) {
                if(!port.connected())continue;
                var be=kinetic(level,port.target());if(be==null)continue;
                var settings=links.settings(port);
                if(settings.inputEnabled() && settings.input()!=VectorResourceMode.REJECT)inputs.add(be);
                if(settings.outputEnabled() && settings.output().outputsResources())outputs.add(be);
            }
            for(var from:inputs)for(var to:outputs) {
                if(from==to)continue;
                var fromAxis=((IRotate)from.getBlockState().getBlock()).getRotationAxis(from.getBlockState());
                var toAxis=((IRotate)to.getBlockState().getBlock()).getRotationAxis(to.getBlockState());
                float multiplier=ratio(fromAxis,toAxis);
                next.computeIfAbsent(from.getBlockPos(),k->new HashMap<>()).put(to.getBlockPos(),multiplier);
                next.computeIfAbsent(to.getBlockPos(),k->new HashMap<>()).put(from.getBlockPos(),multiplier);
            }
        }
        var entities=new HashMap<BlockPos,KineticBlockEntity>();
        for(var pos:next.keySet())entities.put(pos,kinetic(level,pos));
        var old=LEVELS.getOrDefault(level,Map.of());var oldEntities=ENTITIES.getOrDefault(level,Map.of());
        if(old.equals(next) && oldEntities.equals(entities)){LEVELS.putIfAbsent(level,next);return;}
        var changed=new HashSet<BlockPos>(old.keySet());changed.addAll(next.keySet());
        changed.removeIf(p->Objects.equals(old.get(p),next.get(p)) && oldEntities.get(p)==entities.get(p));
        for(var pos:changed) {
            var be=kinetic(level,pos);
            if(be!=null)RotationPropagator.handleRemoved(level,pos,be);
        }
        for(var pos:changed) {
            var be=kinetic(level,pos);
            if(be!=null && be.hasSource() && old.getOrDefault(pos,Map.of()).containsKey(be.source)
                    && !next.getOrDefault(pos,Map.of()).containsKey(be.source)) {
                be.removeSource();be.sendData();
            }
        }
        LEVELS.put(level,next);
        ENTITIES.put(level,entities);
        // Native propagation copies network ids, accounts all consumers, and resolves conflicts.
        for(var pos:changed) {var be=kinetic(level,pos);if(be!=null)be.attachKinetics();}
    }
    public static void unload(ServerLevel level){LEVELS.remove(level);ENTITIES.remove(level);}
    private VectorKineticNetwork(){}
}
