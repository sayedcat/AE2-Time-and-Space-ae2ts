package org.ae2ts.ae2ts.vector.work;

import com.google.gson.*;
import com.mojang.logging.LogUtils;
import java.lang.reflect.*;
import java.math.BigInteger;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

@EventBusSubscriber(modid="ae2ts")
public final class WorkTimeProfiles extends SimpleJsonResourceReloadListener {
    public WorkTimeProfiles() {super(new Gson(),"ae2ts_work");}
    @SubscribeEvent public static void reload(AddReloadListenerEvent event) {event.addListener(new WorkTimeProfiles());}
    @Override protected void apply(Map<ResourceLocation,JsonElement> resources,ResourceManager manager,ProfilerFiller profiler) {
        var adapters=new HashMap<String,WorkProgressObservers.Observer>();
        resources.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            try {
                var json=entry.getValue().getAsJsonObject();
                var profile=new Profile(json);
                adapters.put(json.get("class").getAsString(),profile);
            } catch(RuntimeException error) {
                LogUtils.getLogger().warn("Invalid AE2TS work profile {}: {}",entry.getKey(),error.toString());
            }
        });
        WorkProgressObservers.profiles(adapters);
    }
    public static WorkProgressObservers.Observer parse(JsonObject json) {return new Profile(json);}
    private record Snapshot(BigInteger progress,BigInteger total,BigInteger completed,Object identity) {}
    private static final class Profile implements WorkProgressObservers.Observer {
        final String progress,total,completed,identity,active;
        final BigInteger baseTicks;
        Profile(JsonObject json) {
            progress=required(json,"progress");total=optional(json,"total");completed=optional(json,"completed");
            identity=optional(json,"identity");active=optional(json,"active");
            baseTicks=json.has("base_ticks")?json.get("base_ticks").getAsBigInteger():BigInteger.ONE;
            if(baseTicks.signum()<=0||baseTicks.bitLength()>63)throw new IllegalArgumentException("base_ticks must be positive long");
            if(total!=null&&completed==null)throw new IllegalArgumentException("cyclic progress requires a successful completion counter");
        }
        public Object before(BlockEntity machine) throws ReflectiveOperationException {
            if(active!=null&&!Boolean.TRUE.equals(read(machine,active)))return null;
            var p=integer(read(machine,progress));
            var t=total==null?BigInteger.ONE:integer(read(machine,total));
            var c=completed==null?BigInteger.ZERO:integer(read(machine,completed));
            if(p.signum()<0||t.signum()<=0||c.signum()<0||total!=null&&p.compareTo(t)>0)return null;
            return new Snapshot(p,t,c,identity==null?null:read(machine,identity));
        }
        public long advanced(BlockEntity machine,Object before) {return 0;}
        @Override public long advancedMilliBuckets(BlockEntity machine,Object before) throws ReflectiveOperationException {
            var old=(Snapshot)before;
            // Completion can clear active/identity. Verify completion independently of the active flag.
            var now=integer(read(machine,progress));
            var cycles=completed==null?BigInteger.ZERO:integer(read(machine,completed)).subtract(old.completed());
            if(now.signum()<0||cycles.signum()<0)return 0;
            if(identity!=null&&cycles.signum()==0&&!Objects.equals(old.identity(),read(machine,identity)))return 0;
            var scale=baseTicks.multiply(BigInteger.valueOf(500));
            BigInteger amount;
            if(total==null) {
                amount=now.subtract(old.progress()).multiply(scale);
            } else {
                var currentTotal=integer(read(machine,total));
                if(cycles.signum()==0&&!old.total().equals(currentTotal))return 0;
                if(cycles.signum()>0) {
                    // A changing recipe duration must not turn new-job progress into old-job work.
                    if(cycles.compareTo(BigInteger.ONE)>0||now.compareTo(BigInteger.ZERO)!=0)return 0;
                    amount=scale.subtract(old.progress().multiply(scale).divide(old.total()));
                } else {
                    if(now.compareTo(old.total())>0)return 0;
                    amount=now.multiply(scale).divide(old.total()).subtract(old.progress().multiply(scale).divide(old.total()));
                }
            }
            return amount.signum()<=0?0:amount.min(BigInteger.valueOf(Long.MAX_VALUE)).longValue();
        }
    }
    private static String required(JsonObject o,String key) {
        String value=optional(o,key);if(value==null||value.isBlank())throw new IllegalArgumentException("Missing "+key);return value;
    }
    private static String optional(JsonObject o,String key) {return o.has(key)?o.get(key).getAsString():null;}
    private static BigInteger integer(Object value) {
        if(value instanceof BigInteger n)return n;
        if(value instanceof Byte||value instanceof Short||value instanceof Integer||value instanceof Long)return BigInteger.valueOf(((Number)value).longValue());
        throw new IllegalArgumentException("Work counters must be integral");
    }
    private static final ClassValue<Map<String,Method>> METHODS=new ClassValue<>() {
        protected Map<String,Method> computeValue(Class<?> type) {
            var methods=new HashMap<String,Method>();
            for(var method:type.getMethods())if(method.getParameterCount()==0&&!Modifier.isStatic(method.getModifiers()))methods.put(method.getName(),method);
            return methods;
        }
    };
    private static Object read(Object owner,String path) throws ReflectiveOperationException {
        for(String segment:path.split("\\.")) {
            if(owner==null)throw new NoSuchFieldException(path);
            if(segment.endsWith("()")) {
                var method=METHODS.get(owner.getClass()).get(segment.substring(0,segment.length()-2));
                if(method==null)throw new NoSuchMethodException(segment);
                owner=method.invoke(owner);
            } else {
                owner=OptionalWorkAdapters.field(owner,segment);
            }
        }
        return owner;
    }
}
