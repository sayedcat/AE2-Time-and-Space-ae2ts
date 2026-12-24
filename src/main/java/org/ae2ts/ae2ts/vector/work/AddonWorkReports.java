package org.ae2ts.ae2ts.vector.work;

import java.math.BigInteger;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class AddonWorkReports {
 public static long ceil(long cost,long rate){return cost<=0||rate<=0?0:1+(cost-1)/rate;}
 public static void progress(Object owner,long before,long after,long total,long base){
  if(after<=before||before<0||total<=0||base<=0)return;
  BlockEntity machine=owner instanceof BlockEntity be?be:WorkTimeAcceleration.currentMachine();
  if(machine==null||!WorkTimeCollection.watched(machine))return;
  var scale=BigInteger.valueOf(base).multiply(BigInteger.valueOf(500));var d=BigInteger.valueOf(total);
  var amount=scale.multiply(BigInteger.valueOf(Math.min(after,total))).divide(d).subtract(scale.multiply(BigInteger.valueOf(Math.min(before,total))).divide(d));
  WorkTimeCollection.progressedMilliBuckets(machine,amount.min(BigInteger.valueOf(Long.MAX_VALUE)).longValue());
 }
 private record Fraction(long total,long base,BigInteger remainder){}
 private static final java.util.Map<Object,Fraction> FRACTIONS=new java.util.WeakHashMap<>();
 public static void paidWork(BlockEntity machine,Object stream,long work,long total,long base){
  if(work<=0||total<=0||base<=0||!WorkTimeCollection.watched(machine))return;var prior=FRACTIONS.get(stream);var remainder=prior!=null&&prior.total()==total&&prior.base()==base?prior.remainder():BigInteger.ZERO;
  var parts=BigInteger.valueOf(work).multiply(BigInteger.valueOf(base)).multiply(BigInteger.valueOf(500)).add(remainder).divideAndRemainder(BigInteger.valueOf(total));
  FRACTIONS.put(stream,new Fraction(total,base,parts[1]));WorkTimeCollection.progressedMilliBuckets(machine,parts[0].min(BigInteger.valueOf(Long.MAX_VALUE)).longValue());
 }
 public static long number(Object owner,String path,long fallback){Object value=owner;for(String part:path.split("\\.")){value=OptionalWorkAdapters.field(value,part);}return value instanceof Number n?n.longValue():fallback;}
 private static final ClassValue<java.util.Map<String,java.lang.reflect.Method>> METHODS=new ClassValue<>(){protected java.util.Map<String,java.lang.reflect.Method> computeValue(Class<?> type){var map=new java.util.HashMap<String,java.lang.reflect.Method>();for(var c=type;c!=null&&c!=Object.class;c=c.getSuperclass()){try{for(var m:c.getDeclaredMethods())if(m.trySetAccessible())map.putIfAbsent(m.getName()+"/"+m.getParameterCount(),m);}catch(RuntimeException|LinkageError ignored){}}return map;}};
 public static Object invoke(Object owner,String method,Object...args){if(owner==null)return null;try{var m=METHODS.get(owner.getClass()).get(method+"/"+args.length);return m==null?null:m.invoke(owner,args);}catch(ReflectiveOperationException|RuntimeException|LinkageError e){return null;}}
 public static long staticNumber(Object owner,String method,int argument,long fallback){Object result=invoke(owner,method,argument);return result instanceof Number n?n.longValue():fallback;}
 public static long call(Object owner,String method,long fallback){Object result=invoke(owner,method);return result instanceof Number n?n.longValue():fallback;}

 private AddonWorkReports(){}
}
