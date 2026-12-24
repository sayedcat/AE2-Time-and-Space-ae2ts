package org.ae2ts.ae2ts.vector.work;

import java.lang.reflect.*;
import java.util.*;

public final class OptionalWorkAdapters {
    private OptionalWorkAdapters() {}
    private static final ClassValue<Map<String,Field>> FIELDS=new ClassValue<>() {
        protected Map<String,Field> computeValue(Class<?> type) {
            var result=new HashMap<String,Field>();
            for (var c=type;c!=null;c=c.getSuperclass()) {
                if(c.getName().equals("mekanism.common.tile.base.TileEntityMekanism"))break;
                try {
                    for(var f:c.getDeclaredFields()) if(f.trySetAccessible())result.putIfAbsent(f.getName(),f);
                } catch(LinkageError | RuntimeException ignored) {
                    // Some optional mods declare client-only fields on a shared server class.
                    // Keep the valid recipe fields from its subclasses and other superclasses.
                }
            }
            return result;
        }
    };
    public static Object field(Object owner,String name) {
        if(owner==null)return null;
        var f=FIELDS.get(owner.getClass()).get(name);
        try { return f==null?null:f.get(owner); } catch(IllegalAccessException e) {return null;}
    }
    public static int number(Object owner,String name,int fallback) {
        var value=field(owner,name);return value instanceof Number n?n.intValue():fallback;
    }
    public static long longNumber(Object owner,String name,long fallback) {
        var value=field(owner,name);return value instanceof Number n?n.longValue():fallback;
    }
    public static void crystalScience(net.minecraft.world.level.block.entity.BlockEntity machine,int before,int after) {
        if(after<=before||before<0)return;
        long cost=number(machine,"activeRecipeEnergyCost",0);
        var rawRate=field(machine,"BASIC_ENERGY_COST_PER_TICK");
        if(cost<=0||!(rawRate instanceof Number rate)||rate.doubleValue()!=200.0)return;
        long start=Math.min(before,cost),end=Math.min(after,cost);
        if(end<=start||field(machine,"activeRecipe")==null)return;
        // Base recipe duration is ceil(cost / 200), independent of speed/overload cards.
        var scale=java.math.BigInteger.valueOf((cost+199)/200).multiply(java.math.BigInteger.valueOf(500));
        var total=java.math.BigInteger.valueOf(cost);
        var amount=scale.multiply(java.math.BigInteger.valueOf(end)).divide(total)
                .subtract(scale.multiply(java.math.BigInteger.valueOf(start)).divide(total));
        WorkTimeCollection.progressedMilliBuckets(machine,amount.longValueExact());
    }
    public static void mekanism(Object recipe,int operations,int operatingTicks,int requiredTicks) {
        var machine=WorkTimeAcceleration.currentMachine();
        if(machine==null||operations<=0||requiredTicks<=0)return;
        int base=number(machine,"baseTicksRequired",number(machine,"BASE_TICKS_REQUIRED",requiredTicks));
        // Each recipe stream carries its own fractional progress, including the completion tick.
        // Per-operation floors telescope to exactly baseTicks*500 mB over a whole recipe.
        long start=Math.min(Math.max(0,operatingTicks),(long)requiredTicks);
        long end=Math.min(start+1,(long)requiredTicks);
        var scale=java.math.BigInteger.valueOf(Math.max(1,base)).multiply(java.math.BigInteger.valueOf(500));
        var divisor=java.math.BigInteger.valueOf(requiredTicks);
        var amount=scale.multiply(java.math.BigInteger.valueOf(end)).divide(divisor)
                .subtract(scale.multiply(java.math.BigInteger.valueOf(start)).divide(divisor))
                .multiply(java.math.BigInteger.valueOf(operations));
        WorkTimeCollection.progressedMilliBuckets(machine,amount.min(java.math.BigInteger.valueOf(Long.MAX_VALUE)).longValue());
    }
}
