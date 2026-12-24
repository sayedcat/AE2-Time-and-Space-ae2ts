package org.ae2ts.ae2ts.fiber;

import java.util.*;
import appeng.api.config.*;
import appeng.api.networking.*;
import appeng.parts.networking.CablePart;
import appeng.parts.AEBasePart;
import appeng.me.InWorldGridNode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.ae2ts.ae2ts.lens.LensBeam;
import org.ae2ts.ae2ts.lens.OpticalQueryCache;

/** Per-tick optical budget, never stored as AE/FE and never carried across ticks or grids. */
public final class OpticalLightNetwork {
    public static final long FE_PER_LIGHT_TICK=50_000;
    private record Payment(long tick,double amount) { }
    private static final Map<IGridNode,Payment> SPENT=new WeakHashMap<>();
    private OpticalLightNetwork() { }
    private static final Map<IGrid,OpticalLightNetwork> NETWORKS=new WeakHashMap<>();
    private record Source(java.lang.ref.WeakReference<IGridNode> node,double generated){}
    private List<Source> sources=List.of();
    private static long topology;
    private long safeTick=Long.MIN_VALUE,safeTopology=Long.MIN_VALUE,litTopology=Long.MIN_VALUE;
    private boolean safe;
    private java.lang.ref.WeakReference<OpticalQueryCache.Frame> litFrame=new java.lang.ref.WeakReference<>(null);
    /** Node membership and every native connection mutation invalidate same-tick topology checks. */
    public static void topologyChanged(){topology++;}
    public static OpticalLightNetwork of(IGrid grid){return NETWORKS.computeIfAbsent(grid,g->new OpticalLightNetwork());}
    public static BlockPos position(IGridNode node){
        if(node.getOwner() instanceof AEBasePart part)return part.getBlockEntity().getBlockPos();
        if(node.getOwner() instanceof BlockEntity be)return be.getBlockPos();
        if(node instanceof InWorldGridNode world)return world.getLocation();
        return null;
    }
    public static boolean worldConnectionAllowed(IGridNode a,IGridNode b){
        if(!CollapseRules.inside(a.getLevel())&&!CollapseRules.inside(b.getLevel()))return true;
        if(a.getLevel()!=b.getLevel())return false;
        boolean ao=a.getOwner() instanceof OpticalFiberPart,bo=b.getOwner() instanceof OpticalFiberPart;
        if(a.getOwner() instanceof CablePart&&!ao||b.getOwner() instanceof CablePart&&!bo)return false;
        return ao||bo;
    }
    public static boolean restricted(IGrid grid){return CollapseRules.inside(grid.getPivot().getLevel());}
    public static boolean safe(IGrid grid){
        var network=of(grid);long tick=grid.getPivot().getLevel().getGameTime();
        if(network.safeTick==tick&&network.safeTopology==topology)return network.safe;
        network.safeTick=tick;network.safeTopology=topology;
        network.safe=computeSafe(grid);return network.safe;
    }
    private static boolean computeSafe(IGrid grid){
        boolean optical=false;
        for(var node:grid.getNodes()){
            if(!CollapseRules.inside(node.getLevel()))return false;
            if(node.getOwner() instanceof CablePart&&!(node.getOwner() instanceof OpticalFiberPart))return false;
            optical|=node.getOwner() instanceof OpticalFiberPart;
            for(var connection:node.getConnections()){
                var other=connection.getOtherSide(node);
                if(other.getLevel()!=node.getLevel())return false;
                if(connection.isInWorld()){
                    if(!worldConnectionAllowed(node,other))return false;
                }else{
                    // Internal nodes belonging to one block may communicate; remote tunnels may not bridge the field.
                    var p=position(node);var q=position(other);
                    if(p==null||!p.equals(q))return false;
                }
            }
        }
        return optical;
    }
    public static int illumination(IGridNode node){
        if(!(node.getOwner() instanceof OpticalFiberPart)||!CollapseRules.inside(node.getLevel()))return 0;
        var p=position(node);if(p==null||!node.getLevel().hasChunkAt(p))return 0;
        return LensBeam.receiverLightAt(node.getLevel(),p);
    }
    public static long generatedFE(IGridNode node){return (long)illumination(node)*FE_PER_LIGHT_TICK;}
    public double extract(IGrid grid,double amount,Actionable mode,PowerMultiplier multiplier){
        if(!Double.isFinite(amount)||amount<=0||!safe(grid))return 0;
        long now=grid.getPivot().getLevel().getGameTime();
        double required=multiplier.multiply(amount),taken=0;
        if(!Double.isFinite(required)||required<=0)return 0;
        prepareSources(grid);
        for(var source:sources){
            var node=source.node().get();if(node==null)continue;
            var previous=SPENT.get(node);double spent=previous!=null&&previous.tick()==now?previous.amount():0;
            double paid=Math.min(required-taken,Math.max(0,source.generated()-spent));
            if(mode==Actionable.MODULATE&&paid>0)SPENT.put(node,new Payment(now,spent+paid));
            taken+=paid;if(taken>=required)break;
        }
        return multiplier.divide(taken);
    }
    public boolean powered(IGrid grid){return extract(grid,0.0001,Actionable.SIMULATE,PowerMultiplier.ONE)>0;}
    public boolean illuminated(IGrid grid){
        if(!safe(grid))return false;
        prepareSources(grid);return !sources.isEmpty();
    }
    private void prepareSources(IGrid grid){
        var frame=OpticalQueryCache.frame(grid.getPivot().getLevel());
        if(litFrame.get()==frame&&litTopology==topology)return;
        var next=new ArrayList<Source>();
        for(var node:grid.getNodes())if(node.getOwner() instanceof OpticalFiberPart){
            double generated=PowerUnit.FE.convertTo(PowerUnit.AE,generatedFE(node));
            if(generated>0)next.add(new Source(new java.lang.ref.WeakReference<>(node),generated));
        }
        sources=List.copyOf(next);litFrame=new java.lang.ref.WeakReference<>(frame);litTopology=topology;
    }
}
