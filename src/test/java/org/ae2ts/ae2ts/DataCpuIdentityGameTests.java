package org.ae2ts.ae2ts;

import appeng.api.networking.IGridNode;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.me.service.CraftingService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public class DataCpuIdentityGameTests {
    @GameTest(template="empty", timeoutTicks=40)
    public static void distinctPersistentVirtualCpuIdentity(GameTestHelper h) throws Exception {
        var pos=h.absolutePos(new BlockPos(2,2,2));
        h.getLevel().setBlock(pos,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),3);
        var port=(AccessPortBlockEntity)h.getLevel().getBlockEntity(pos);
        var pool=port.craftingCpu();
        var ctor=TimeArrayCraftingCpu.class.getDeclaredConstructor(AccessPortBlockEntity.class,TimeArrayCraftingCpu.class,long.class,long.class);
        ctor.setAccessible(true);
        var first=ctor.newInstance(port,pool,1024L,1L);
        var second=ctor.newInstance(port,pool,1024L,2L);
        var restored=ctor.newInstance(port,pool,1024L,1L);
        h.assertTrue(!pool.stableIdentity().equals(first.stableIdentity()),"Pool and child differ");
        h.assertTrue(!first.stableIdentity().equals(second.stableIdentity()),"Sibling tasks differ");
        h.assertTrue(first.stableIdentity().equals(restored.stableIdentity()),"Restored task keeps identity");
        if(net.neoforged.fml.ModList.get().isLoaded("data_energistics")) {
            var method=CraftingService.class.getDeclaredMethod("dataEnergistics$nativeCpuStableIdentity",CraftingCPUCluster.class,IGridNode.class);
            method.setAccessible(true);
            // Null node proves our HEAD hook handles virtual CPUs before coordinate lookup.
            h.assertTrue(first.stableIdentity().equals(method.invoke(null,first.cluster,null)),"Actual merged Data Energistics helper uses task identity");
            h.assertTrue(second.stableIdentity().equals(method.invoke(null,second.cluster,null)),"Actual helper distinguishes siblings");
        }
        h.succeed();
    }
}
