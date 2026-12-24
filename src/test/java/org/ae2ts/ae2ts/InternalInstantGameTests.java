package org.ae2ts.ae2ts;

import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ae2ts_internal") @PrefixGameTestTemplate(false)
public final class InternalInstantGameTests {
    @GameTest(template="hollow_empty",batch="internal_native",timeoutTicks=400)
    public static void nativeOrderMovesIntoCpu(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,5);}
    @GameTest(template="hollow_empty",batch="internal_time",timeoutTicks=400)
    public static void recipeTimeChargedOnce(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,true,true,7);}
    @GameTest(template="hollow_empty",batch="internal_workbench",timeoutTicks=350)
    public static void workbenchUsesCpuAndLiveRecipe(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,8);}
    @GameTest(template="hollow_empty",batch="internal_codec",timeoutTicks=20)
    public static void fixedOrderSurvivesCodec(GameTestHelper h){
        var key=appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.DIAMOND);
        var n=org.ae2ts.ae2ts.crafting.amount.ExactCount.of(100);
        var a=new org.ae2ts.ae2ts.crafting.amount.ExactStatusEntry(2,key,n,n,n,true);
        var b=new org.ae2ts.ae2ts.crafting.amount.ExactStatusEntry(1,key,n,n,n,true);
        var buf=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
        try{a.writeExact(buf);buf.readVarLong();var copy=org.ae2ts.ae2ts.crafting.amount.ExactStatusEntry.readExact(buf);
            h.assertTrue(copy.fixedOrder&&copy.compareTo(b)>0,"Wire status preserves row-major serial ordering");
        }finally{buf.release();}h.succeed();
    }
    @GameTest(template="hollow_empty",batch="internal_factory",timeoutTicks=400)
    public static void factoryRecallsReloadsAndSettles(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,4);}
    @GameTest(template="hollow_empty",batch="internal_hollow",timeoutTicks=400)
    public static void hollowRecallsReloadsAndSettles(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,true,true,4);}
    @GameTest(template="hollow_empty",batch="internal_cancel",timeoutTicks=400)
    public static void cancelUnpaidCpuCustody(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,6);}
}
