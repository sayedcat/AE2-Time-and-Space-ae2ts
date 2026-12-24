package org.ae2ts.ae2ts.compat;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.KeyCounter;
import java.lang.reflect.*;
import org.ae2ts.ae2ts.crafting.ImmediateExecution;

public final class UselessEulerBatch {
    private record Api(Class<?> provider,Method canScale,Method maximum,Method scale,Method operations,Method reusable,Method unwrap){}
    private static final Api API=load();
    private static Api load(){
        if(!net.neoforged.fml.ModList.get().isLoaded("useless_mod"))return null;
        try{
            var provider=Class.forName("com.sorrowmist.useless.api.crafting.SmartDoublingCraftingProvider");
            var patterns=Class.forName("com.sorrowmist.useless.content.machines.advanced_alloy_furnace.ae.SmartDoublingPatterns");
            return new Api(provider,patterns.getMethod("canScale",IPatternDetails.class),patterns.getMethod("maximumSafeMultiplier",IPatternDetails.class),patterns.getMethod("scale",IPatternDetails.class,long.class),patterns.getMethod("operationsPerPush",IPatternDetails.class),patterns.getMethod("reusableInputSlots",IPatternDetails.class,net.minecraft.world.level.Level.class),patterns.getMethod("unwrap",IPatternDetails.class));
        }catch(ReflectiveOperationException|LinkageError unavailable){return null;}
    }
    private static Object invoke(Method method,Object... args){
        try{return method.invoke(null,args);}catch(InvocationTargetException e){throw new IllegalStateException("Useless batch contract failed",e.getCause());}
        catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    public static boolean supports(ICraftingProvider provider){return API!=null&&API.provider().isInstance(provider);}
    public static boolean eligible(IPatternDetails pattern){
        if(API==null)return false;
        // Dynamic component permissions and reusable catalysts retain the established one-copy path.
        return (pattern instanceof appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern
                ||pattern.getClass().getName().startsWith("com.sorrowmist.useless.content.machines.advanced_alloy_furnace.ae."))
                &&UselessDynamicOutputs.describe(pattern).isEmpty()&&(boolean)invoke(API.canScale(),pattern);
    }
    public static long capacity(IPatternDetails pattern){
        if(API==null)return 0;
        long factor=((Number)invoke(API.operations(),pattern)).longValue();
        return factor<=0?0:((Number)invoke(API.maximum(),pattern)).longValue()/factor;
    }
    public static boolean reusable(IPatternDetails pattern,net.minecraft.world.level.Level level){return API!=null&&!((java.util.Set<?>)invoke(API.reusable(),pattern,level)).isEmpty();}
    public static long push(ICraftingProvider provider,IPatternDetails pattern,KeyCounter[] template,long copies){
        if(!supports(provider)||copies<1||provider.isBusy()||!provider.getAvailablePatterns().contains((IPatternDetails)invoke(API.unwrap(),pattern)))return copies;
        var scaled=(IPatternDetails)invoke(API.scale(),pattern,copies);
        var owned=ImmediateExecution.copyInputs(template);
        for(var slot:owned)for(var key:new java.util.ArrayList<>(slot.keySet()))slot.set(key,Math.multiplyExact(slot.get(key),copies));
        return provider.pushPattern(scaled,owned)?0:copies;
    }
    private UselessEulerBatch(){}
}
