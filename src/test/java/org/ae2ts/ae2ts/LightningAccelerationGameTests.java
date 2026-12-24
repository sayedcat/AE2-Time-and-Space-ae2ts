package org.ae2ts.ae2ts;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.vector.work.LightningWorkTicks;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class LightningAccelerationGameTests {
    @GameTest(template="empty",timeoutTicks=20)
    public static void actualLightningMachinesChooseProcessingClock(GameTestHelper h){
        var names=new String[]{"lightning_assembly_chamber","lightning_simulation_room","tesla_coil","atmospheric_ionizer","crystal_catalyzer"};
        for(int i=0;i<names.length;i++){
            var id=ResourceLocation.parse("ae2lt:"+names[i]);
            h.assertTrue(BuiltInRegistries.BLOCK.containsKey(id),"Real Lightning machine loaded: "+id);
            var p=new BlockPos(i+1,2,1);h.setBlock(p,BuiltInRegistries.BLOCK.get(id));
            var machine=h.getBlockEntity(p);
            h.assertTrue(LightningWorkTicks.gridOwnsWork(machine),"Network machines reserve acceleration for processing: "+names[i]);
        }
        h.succeed();
    }
}
