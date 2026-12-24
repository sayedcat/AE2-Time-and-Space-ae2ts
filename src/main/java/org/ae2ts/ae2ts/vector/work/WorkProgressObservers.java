package org.ae2ts.ae2ts.vector.work;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.item.ItemStack;

/** Precise adapters first, then observable recipe progress; never infer work from light or idle ticks. */
public final class WorkProgressObservers {
    public interface Observer {
        Object before(BlockEntity machine) throws ReflectiveOperationException;
        long advanced(BlockEntity machine, Object before) throws ReflectiveOperationException;
        default long advancedMilliBuckets(BlockEntity machine,Object before) throws ReflectiveOperationException {
            long ticks=advanced(machine,before);
            return ticks<=0?0:ticks>Long.MAX_VALUE/500?Long.MAX_VALUE:ticks*500;
        }
    }
    private static final Map<String, Observer> REGISTERED = new ConcurrentHashMap<>();
    private static volatile Map<String,Observer> profiles=Map.of();
    private record Resolved(long revision,Observer observer) {}
    private static long revision;
    private static final Map<Class<?>,Resolved> RESOLVED=new java.util.WeakHashMap<>();
    private static final Observer NONE = new Observer() {
        public Object before(BlockEntity machine) { return null; }
        public long advanced(BlockEntity machine,Object before) { return 0; }
    };
    private record Counter(WorkTimeSource source,Object identity,long value) {}
    private record ArsSnapshot(int remaining, Object recipe, ItemStack input) {}
    private record ForgeSnapshot(Object data,int counter) {}
    static {
        register("com.stal111.forbidden_arcanus.common.block.entity.forge.HephaestusForgeBlockEntity", new Observer() {
            public Object before(BlockEntity machine) {
                var manager=OptionalWorkAdapters.field(machine,"ritualManager");
                var data=OptionalWorkAdapters.field(manager,"activeRitualData");
                return data==null?null:new ForgeSnapshot(data,OptionalWorkAdapters.number(data,"counter",-1));
            }
            public long advanced(BlockEntity machine,Object before) {
                var old=(ForgeSnapshot)before;
                // Keep the actual data object: native completion clears the manager's
                // active reference, but its final increment still counts exactly once.
                int now=OptionalWorkAdapters.number(old.data(),"counter",-1);
                return old.counter()>=0&&now>old.counter()?(long)now-old.counter():0;
            }
        });
        register("com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity", new Observer() {
            public Object before(BlockEntity machine) throws ReflectiveOperationException {
                return Boolean.TRUE.equals(field(machine,"ritualActive")) ? Boolean.TRUE : null;
            }
            // Precise successful progress (including completion) is reported by the ritual mixin.
            public long advanced(BlockEntity machine,Object before) { return 0; }
        });
        register("com.hollingsworth.arsnouveau.common.block.tile.ImbuementTile", new Observer() {
            public Object before(BlockEntity machine) throws ReflectiveOperationException {
                var recipe = field(machine,"recipe");
                int ticks = number(machine,"craftTicks");
                if (recipe == null || ticks <= 0 || number(machine,"backoff") > 0) return null;
                return new ArsSnapshot(ticks,recipe,((ItemStack)field(machine,"stack")).copy());
            }
            public long advanced(BlockEntity machine,Object before) throws ReflectiveOperationException {
                var snapshot=(ArsSnapshot)before;
                int remaining=number(machine,"craftTicks");
                // Invalid recipes are cleared by the actual machine tick, including the
                // countdown-before-validation path. Do not run its recipe scan a second time.
                if (field(machine,"recipe") != snapshot.recipe()) return 0;
                if (remaining < snapshot.remaining()) return snapshot.remaining()-remaining;
                // setItem resets the countdown on the final successful tick.
                return snapshot.remaining()==1 && !ItemStack.isSameItemSameComponents(snapshot.input(),(ItemStack)field(machine,"stack")) ? 1 : 0;
            }
        });
    }
    private static final Observer COUNTER = new Observer() {
        public Object before(BlockEntity machine) {
            var source=machine instanceof WorkTimeSource s?s:machine.getLevel().getCapability(WorkTimeSource.CAPABILITY,machine.getBlockPos(),null);
            return source==null?null:new Counter(source,source.workIdentity(),source.completedBaseWorkTicks());
        }
        public long advanced(BlockEntity machine,Object before) {
            var old=(Counter)before;var source=old.source();
            long now=source.completedBaseWorkTicks();
            return java.util.Objects.equals(old.identity(),source.workIdentity()) && old.value()>=0 && now>old.value() ? now-old.value() : 0;
        }
    };
    private WorkProgressObservers() {}
    /** Integrations supply an exact base-work observer; idle/paused calls must return zero. */
    public static void register(String blockEntityClass,Observer observer) {
        REGISTERED.put(blockEntityClass,java.util.Objects.requireNonNull(observer));
        synchronized(RESOLVED) { revision++; RESOLVED.clear(); }
    }
    static void profiles(Map<String,Observer> values) {
        synchronized(RESOLVED) {profiles=Map.copyOf(values);revision++;RESOLVED.clear();}
    }
    private static Observer resolve(Class<?> type) {
        synchronized(RESOLVED) {
            var cached=RESOLVED.get(type);
            if(cached!=null&&cached.revision()==revision)return cached.observer();
            Observer found=NONE;
            for(var c=type;c!=null;c=c.getSuperclass()) {
                found=profiles.getOrDefault(c.getName(),REGISTERED.getOrDefault(c.getName(),NONE));
                if(found!=NONE)break;
            }
            RESOLVED.put(type,new Resolved(revision,found));return found;
        }
    }
    private record Sample(Observer observer,Object value) {}
    public static Object before(BlockEntity machine) {
        if (MolecularAssemblyPolicy.excluded(machine)) return null;
        if (!WorkTimeCollection.watched(machine)) return null;
        Observer observer = machine instanceof WorkTimeSource ? COUNTER : resolve(machine.getClass());
        try {
            if(observer==NONE && machine.getLevel().getCapability(WorkTimeSource.CAPABILITY,machine.getBlockPos(),null)!=null)observer=COUNTER;
            // Automatic discovery is for collection only; acceleration never requires an observer.
            if(observer==NONE && !WorkTimeCollection.participants(machine,false).isEmpty())observer=GenericRecipeWorkObserver.INSTANCE;
            Object value=observer.before(machine);
            return value==null ? null : new Sample(observer,value);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) { return null; }
    }
    public static void after(BlockEntity machine,Object snapshot) {
        if (!(snapshot instanceof Sample sample)) return;
        try {
            WorkTimeCollection.progressedMilliBuckets(machine,sample.observer().advancedMilliBuckets(machine,sample.value()));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // An incompatible optional mod never produces guessed time or interrupts its machine.
        }
    }
    private static final ClassValue<Map<String,Field>> FIELDS=new ClassValue<>() {
        @Override protected Map<String,Field> computeValue(Class<?> type) {
            var fields=new java.util.HashMap<String,Field>();
            for(var c=type;c!=null;c=c.getSuperclass())for(var f:c.getDeclaredFields()) {
                if (f.trySetAccessible()) fields.putIfAbsent(f.getName(),f);
            }
            return fields;
        }
    };
    private static Object field(Object owner,String name) throws ReflectiveOperationException {
        var field=FIELDS.get(owner.getClass()).get(name);
        if(field==null)throw new NoSuchFieldException(name);
        return field.get(owner);
    }
    private static int number(Object owner,String name) throws ReflectiveOperationException { return ((Number)field(owner,name)).intValue(); }
}
