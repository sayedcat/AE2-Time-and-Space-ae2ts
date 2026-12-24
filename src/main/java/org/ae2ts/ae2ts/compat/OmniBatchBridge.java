package org.ae2ts.ae2ts.compat;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.KeyCounter;
import org.ae2ts.ae2ts.crafting.EulerBatchDispatch;

public final class OmniBatchBridge {
    private static final boolean AVAILABLE=available();
    private static boolean available(){
        try{Class.forName("com.atir.molecularmanipulator.api.crafting.OmniBatchCraftingApi",false,OmniBatchBridge.class.getClassLoader());return true;}
        catch(ClassNotFoundException|LinkageError absent){return false;}
    }
    public static void register(){if(AVAILABLE)OmniBatchSupport.register();}
    public static ICraftingProvider wrap(ICraftingProvider provider,IPatternDetails pattern){
        return AVAILABLE?OmniBatchSupport.wrap(provider,pattern):provider;
    }
    private OmniBatchBridge(){}
}
