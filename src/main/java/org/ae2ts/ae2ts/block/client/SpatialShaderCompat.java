package org.ae2ts.ae2ts.block.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;

public final class SpatialShaderCompat {
    private static final MethodHandle SHADOW=shadowQuery();
    private static final MethodHandle SHADER_PACK = shaderPackQuery();
    private static MethodHandle shaderPackQuery() {
        try {
            var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            var instance = api.getMethod("getInstance").invoke(null);
            return MethodHandles.publicLookup().unreflect(api.getMethod("isShaderPackInUse")).bindTo(instance);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }
    public static boolean shaderPackActive() {
        if (SHADER_PACK == null) return false;
        try { return (boolean) SHADER_PACK.invokeExact(); } catch (Throwable ignored) { return false; }
    }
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
