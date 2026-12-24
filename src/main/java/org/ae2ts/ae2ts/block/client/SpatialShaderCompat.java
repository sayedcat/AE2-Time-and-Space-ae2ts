package org.ae2ts.ae2ts.block.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;

public final class SpatialShaderCompat {
    private static final MethodHandle SHADOW=shadowQuery();
    private static MethodHandle shadowQuery(){
        try{return MethodHandles.publicLookup().unreflectGetter(
                Class.forName("net.irisshaders.iris.shadows.ShadowRenderer").getField("ACTIVE"));}
        catch(ReflectiveOperationException|LinkageError ignored){return null;}
    }
    public static boolean shadowPass(){
        if(SHADOW==null)return false;
        try{return (boolean)SHADOW.invokeExact();}catch(Throwable ignored){return true;}
    }
    private SpatialShaderCompat(){}
}
