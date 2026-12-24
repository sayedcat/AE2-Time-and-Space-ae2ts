package org.ae2ts.ae2ts.vector;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity;

public final class VectorEnergyBridge {
    public static final long LIMIT = Long.MAX_VALUE;
    public interface Endpoint {
        long extract(long amount, boolean simulate);
        long receive(long amount, boolean simulate);
        default long quantum() { return 1; }
    }
    private record Address(BlockPos pos, Direction side) {}
    private final Map<Address, EnergyEndpointCache> caches = new LinkedHashMap<>(16,.75f,true);
    private long lastTick = Long.MIN_VALUE;
    private int inputCursor, outputCursor;

    private Endpoint endpoint(ServerLevel level, VectorConnections.Port port) {
        var address = new Address(port.target(), port.targetFace());
        var cache = caches.get(address);
        if (cache == null) {
            cache = new EnergyEndpointCache(level,address.pos(),address.side());
            caches.put(address,cache);
            if (caches.size()>64) caches.remove(caches.keySet().iterator().next());
        }
        return cache.get();
    }

    public void tick(TimeTechInterfaceBlockEntity host) {
        if (!(host.getLevel() instanceof ServerLevel level) || host.isRemoved() || host.getMainNode().isActive()) return;
        long now = level.getGameTime();
        if (lastTick == now) return;
        lastTick = now;
        var inputs = new ArrayList<VectorConnections.Port>();
        var outputs = new ArrayList<VectorConnections.Port>();
        var links = host.vectorConnections();
        for (var port : links.ports()) {
            if (!port.connected() || !level.hasChunkAt(port.target()) || level.getBlockState(port.target()).isAir()
                    || level.getBlockEntity(port.target()) instanceof TimeTechInterfaceBlockEntity) continue;
            var settings = links.settings(port);
            if (settings.inputEnabled() && settings.input()!=VectorResourceMode.REJECT) inputs.add(port);
            if (settings.outputEnabled() && settings.output().outputsResources()) outputs.add(port);
        }
        if (inputs.isEmpty() || outputs.isEmpty()) return;
        int firstInput = Math.floorMod(inputCursor++,inputs.size());
        int firstOutput = Math.floorMod(outputCursor++,outputs.size());
        long budget = LIMIT;
        for (int i=0;i<inputs.size() && budget>0;i++) {
            var input=inputs.get((firstInput+i)%inputs.size());
            var source=endpoint(level,input);
            if (source==null) continue;
            for (int j=0;j<outputs.size() && budget>0;j++) {
                var output=outputs.get((firstOutput+j)%outputs.size());
                // Never pass energy between faces of the same machine.
                if (input.target().equals(output.target())) continue;
                var receiver=endpoint(level,output);
                if (receiver!=null) budget-=transfer(source,receiver,budget);
            }
        }
    }

    public static long transfer(Endpoint source, Endpoint receiver, long limit) {
        if (source==receiver || limit<=0) return 0;
        long a=source.quantum(),b=receiver.quantum(),x=a,y=b;
        if(a<=0 || b<=0) return 0;
        while(y!=0){long remainder=x%y;x=y;y=remainder;}
        if(a/x>Long.MAX_VALUE/b) return 0;
        long quantum=(a/x)*b;
        limit-=limit%quantum;
        long available=checked(source.extract(limit,true),limit);available-=available%quantum;
        if (available==0) return 0;
        long room=checked(receiver.receive(available,true),available);room-=room%quantum;
        if (room==0) return 0;
        long taken=checked(source.extract(room,false),room);
        if (taken==0) return 0;
        long accepted=checked(receiver.receive(taken,false),taken);
        if (accepted<taken) {
            long refund=taken-accepted;
            if (checked(source.receive(refund,false),refund)!=refund)
                throw new IllegalStateException("Energy source refused a receiver's simulated transfer refund");
        }
        return accepted;
    }
    private static long checked(long result,long request) {
        if(result<0 || result>request) throw new IllegalStateException("Invalid energy capability transfer result");
        return result;
    }

    private static final class EnergyEndpointCache {
        private final BlockCapabilityCache<IEnergyStorage,Direction> fe;
        private final java.util.function.Supplier<Endpoint> flux,op,mek;
        EnergyEndpointCache(ServerLevel level,BlockPos pos,Direction side) {
            fe=BlockCapabilityCache.create(Capabilities.EnergyStorage.BLOCK,level,pos,side);
            flux=ModList.get().isLoaded("fluxnetworks")?Flux.cache(level,pos,side):()->null;
            op=ModList.get().isLoaded("brandonscore")?Op.cache(level,pos,side):()->null;
            mek=ModList.get().isLoaded("mekanism")?Mek.cache(level,pos,side):()->null;
        }
        Endpoint get() {
            Endpoint result=flux.get();if(result!=null)return result;
            result=op.get();if(result!=null)return result;
            result=mek.get();if(result!=null)return result;
            var storage=fe.getCapability();
            return storage==null?null:new Endpoint(){
                public long extract(long n,boolean sim){return storage.canExtract()?storage.extractEnergy((int)Math.min(n,Integer.MAX_VALUE),sim):0;}
                public long receive(long n,boolean sim){return storage.canReceive()?storage.receiveEnergy((int)Math.min(n,Integer.MAX_VALUE),sim):0;}
            };
        }
    }
    private static final class Flux {
        static java.util.function.Supplier<Endpoint> cache(ServerLevel level,BlockPos pos,Direction side) {
            var cache=BlockCapabilityCache.create(sonar.fluxnetworks.api.FluxCapabilities.BLOCK,level,pos,side);
            return ()->{var storage=cache.getCapability();return storage==null?null:new Endpoint(){
                public long extract(long n,boolean sim){return storage.canExtract()?storage.extractEnergyL(n,sim):0;}
                public long receive(long n,boolean sim){return storage.canReceive()?storage.receiveEnergyL(n,sim):0;}
            };};
        }
    }
    private static final class Op {
        static java.util.function.Supplier<Endpoint> cache(ServerLevel level,BlockPos pos,Direction side) {
            var cache=BlockCapabilityCache.create(com.brandon3055.brandonscore.capability.CapabilityOP.BLOCK,level,pos,side);
            return ()->{var storage=cache.getCapability();return storage==null?null:new Endpoint(){
                public long extract(long n,boolean sim){return storage.canExtract()?storage.extractOP(n,sim):0;}
                public long receive(long n,boolean sim){return storage.canReceive()?storage.receiveOP(n,sim):0;}
            };};
        }
    }
    private static final class Mek {
        static java.util.function.Supplier<Endpoint> cache(ServerLevel level,BlockPos pos,Direction side) {
            var cache=BlockCapabilityCache.create(mekanism.common.capabilities.Capabilities.STRICT_ENERGY.block(),level,pos,side);
            return ()->{var storage=cache.getCapability();return storage==null?null:new Endpoint(){
                private final java.math.BigDecimal ratio=java.math.BigDecimal.valueOf(mekanism.common.util.UnitDisplayUtils.EnergyUnit.FORGE_ENERGY.getConversion()).stripTrailingZeros();
                private final java.math.BigInteger numerator=ratio.scale()<0?ratio.unscaledValue().multiply(java.math.BigInteger.TEN.pow(-ratio.scale())):ratio.unscaledValue();
                private final java.math.BigInteger denominator=java.math.BigInteger.TEN.pow(Math.max(0,ratio.scale()));
                private final long feBundle=denominator.divide(numerator.gcd(denominator)).longValueExact();
                private final long jouleBundle=numerator.divide(numerator.gcd(denominator)).longValueExact();
                public long quantum(){return feBundle;}
                private long bundles(long fe){return Math.min(fe/feBundle,Long.MAX_VALUE/jouleBundle);}
                public long extract(long n,boolean sim){
                    long request=bundles(n)*jouleBundle;
                    long taken=storage.extractEnergy(request,mekanism.api.Action.get(!sim));
                    long remainder=taken%jouleBundle;
                    if(!sim && remainder>0 && storage.insertEnergy(remainder,mekanism.api.Action.EXECUTE)!=0)
                        throw new IllegalStateException("Mekanism source refused fractional energy refund");
                    return (taken/jouleBundle)*feBundle;
                }
                public long receive(long n,boolean sim){
                    long request=bundles(n)*jouleBundle;
                    long accepted=request-storage.insertEnergy(request,mekanism.api.Action.get(!sim));
                    long remainder=accepted%jouleBundle;
                    if(!sim && remainder>0 && storage.extractEnergy(remainder,mekanism.api.Action.EXECUTE)!=remainder)
                        throw new IllegalStateException("Mekanism receiver refused fractional energy rollback");
                    return (accepted/jouleBundle)*feBundle;
                }
            };};
        }
    }
}
