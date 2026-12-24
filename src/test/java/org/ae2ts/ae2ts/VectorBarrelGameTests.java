package org.ae2ts.ae2ts;

import appeng.api.stacks.*;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.vector.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VectorBarrelGameTests {
    @GameTest(template="empty",timeoutTicks=200) public static void timeBarrelRealTicker(GameTestHelper h){run(h,0);}
    @GameTest(template="empty",timeoutTicks=200) public static void catchupBarrelRealTicker(GameTestHelper h){run(h,1);}
    @GameTest(template="empty",timeoutTicks=200) public static void surpassBarrelRealTicker(GameTestHelper h){run(h,2);}
    private static void run(GameTestHelper h,int variant){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var block=switch(variant){case 0->TimeTechInterfaceRegistration.TIME_BLOCK.get();case 1->TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();default->TimeTechInterfaceRegistration.SURPASS_BLOCK.get();};
        h.setBlock(2,1,1,block);h.setBlock(4,1,1,Blocks.BARREL);
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        var barrel=(BarrelBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
        var links=host.vectorConnections();
        links.connect(links.reserve(Direction.EAST),barrel.getBlockPos(),Direction.WEST);
        for(int i=0;i<4&&links.inputMode()!=VectorResourceMode.REJECT;i++)links.cycleMode(false);
        for(int i=0;i<4&&(!links.outputEnabled()||links.outputMode()!=VectorResourceMode.BOTH);i++)links.cycleMode(true);
        h.runAtTickTime(60,()->{
            h.assertTrue(host.getMainNode().isActive(),"Interface online");
            var key=AEItemKey.of(Items.OAK_PLANKS);
            host.getConfig().setStack(0,new GenericStack(key,1000));
            host.getStorage().setStack(0,new GenericStack(key,1000));
            h.runAfterDelay(30,()->{
                int received=0;for(int i=0;i<barrel.getContainerSize();i++)received+=barrel.getItem(i).getCount();
                h.assertTrue(received==1000,"Real ticker sends all 1000 planks to barrel; actual="+received+", stock="+host.getStorage().getAmount(0));
                h.assertTrue(host.getReturnInventory().isEmpty(),"Rejected input does not pull items back");
                h.succeed();
            });
        });
    }
}
