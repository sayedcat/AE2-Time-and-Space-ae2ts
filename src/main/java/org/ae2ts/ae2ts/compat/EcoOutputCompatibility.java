package org.ae2ts.ae2ts.compat;

import appeng.api.config.Actionable;
import appeng.api.stacks.AEKey;
import java.util.UUID;

public final class EcoOutputCompatibility {
 private static final ClassValue<Boolean> SUPPORTED=new ClassValue<>(){
  @Override protected Boolean computeValue(Class<?> type){
   try{return type.getMethod("insertForJob",UUID.class,AEKey.class,long.class,Actionable.class).getReturnType()==long.class
    &&type.getMethod("insertExactForJob",UUID.class,AEKey.class,java.math.BigInteger.class,Actionable.class).getReturnType()==java.math.BigInteger.class;}
   catch(NoSuchMethodException e){return false;}
  }
 };
 public static boolean supports(Class<?> type){return SUPPORTED.get(type);}
 private EcoOutputCompatibility(){}
}
