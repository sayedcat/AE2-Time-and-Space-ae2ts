package org.ae2ts.ae2ts.dimension;

import java.lang.reflect.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.neoforge.capabilities.BaseCapability;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid="ae2ts")
public final class CollapseRules {
    public interface NativeEnergyGuard {}
    public interface NativeItemEnergyGuard { void ae2ts$bindEnergyItem(ItemStack stack); }
    public interface EnergyItemOwner { ItemStack getStack(); }
    // Capabilities may be declared as FE while callers also use the provider's
    // public extension interfaces (for example configurable battery capacity).
    private static final ClassValue<Class<?>[]> INTERFACES=new ClassValue<>(){
        @Override protected Class<?>[] computeValue(Class<?> type){
            var interfaces=new LinkedHashSet<Class<?>>();
            collectInterfaces(type,interfaces);
            return interfaces.toArray(Class<?>[]::new);
        }
    };
    private static void collectInterfaces(Class<?> type,Set<Class<?>> interfaces){
        if(type==null)return;
        if(type.isInterface()&&Modifier.isPublic(type.getModifiers())&&!type.isSealed())interfaces.add(type);
        for(var parent:type.getInterfaces())collectInterfaces(parent,interfaces);
        collectInterfaces(type.getSuperclass(),interfaces);
    }
    private static final ThreadLocal<Level> CONTEXT=new ThreadLocal<>();
    private static final Map<ItemStack,java.lang.ref.WeakReference<Entity>> OWNERS=Collections.synchronizedMap(new WeakHashMap<>());
    public static boolean inside(Level l){return l!=null&&l.dimension().equals(TimeCollapseDimension.KEY);}
    public static boolean outside(BlockPos p){return Math.abs((long)p.getX())>100||Math.abs((long)p.getY())>100||Math.abs((long)p.getZ())>100;}
    public static void in(Level l,Runnable action){var previous=CONTEXT.get();CONTEXT.set(l);try{action.run();}finally{if(previous==null)CONTEXT.remove();else CONTEXT.set(previous);}}
    public static boolean itemBlocked(ItemStack stack){var owner=OWNERS.get(stack);return inside(CONTEXT.get())||(owner!=null&&owner.get()!=null&&inside(owner.get().level()));}
    public static void owner(ItemStack stack,Entity entity){if(!stack.isEmpty())OWNERS.put(stack,new java.lang.ref.WeakReference<>(entity));}
    @SubscribeEvent public static void player(PlayerTickEvent.Pre e){var p=e.getEntity();for(var stack:p.getInventory().items)owner(stack,p);for(var stack:p.getInventory().armor)owner(stack,p);for(var stack:p.getInventory().offhand)owner(stack,p);}
    public static boolean energy(BaseCapability<?,?> cap){String name=cap.typeClass().getName().toLowerCase(Locale.ROOT);
        return name.contains("energy")||name.contains("electric")||name.contains("powerstorage")||name.endsWith(".iopstorage");}
    public static Object protect(BaseCapability<?,?> cap,Object value,BooleanSupplier blocked){
        if(value==null||value instanceof NativeEnergyGuard||!energy(cap)||!cap.typeClass().isInterface())return value;
        var interfaces=new LinkedHashSet<Class<?>>(Arrays.asList(INTERFACES.get(value.getClass())));
        interfaces.add(cap.typeClass());
        return Proxy.newProxyInstance(value.getClass().getClassLoader(),interfaces.toArray(Class<?>[]::new),(proxy,method,args)->{
            String name=method.getName().toLowerCase(Locale.ROOT);
            if(blocked.getAsBoolean()){
                if(name.equals("getdemandedenergy")||name.equals("getofferedenergy"))return 0.0;
                if(name.startsWith("can")&&(name.contains("extract")||name.contains("receive")||name.contains("insert")||name.contains("input")||name.contains("output")))return false;
                if(name.startsWith("extract")||name.startsWith("receive")||name.startsWith("insert")||name.startsWith("inject")||name.equals("changeenergy")||name.equals("use")||name.equals("drawenergy")||name.equals("modifyenergystored")){
                    Class<?> type=method.getReturnType();Number amount=0;
                    if(name.startsWith("insert")||name.startsWith("inject"))if(args!=null){
                        int begin=args.length>1&&args[0] instanceof Integer&&args[1] instanceof Number?1:0;
                        for(int i=begin;i<args.length;i++)if(args[i] instanceof Number n){amount=n;break;}
                    }
                    if(type==long.class)return amount.longValue();if(type==int.class)return amount.intValue();if(type==double.class)return amount.doubleValue();
                    if(type==float.class)return amount.floatValue();if(type==boolean.class)return false;if(type==void.class)return null;
                }
            }
            try{return method.invoke(value,args);}catch(InvocationTargetException ex){throw ex.getCause();}
        });
    }
    private CollapseRules(){}
}
