package org.ae2ts.ae2ts;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.CpuDispatchCapacity;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CpuDispatchRepairGameTests {
    @GameTest(template="empty",batch="spatial_repair",timeoutTicks=80)
    public static void spatialPortConnectsAndRepairsFormation(GameTestHelper h) {
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(2,75,2));
        for(int x=(origin.getX()-47)>>4;x<=(origin.getX()+47)>>4;x++)
            for(int z=(origin.getZ()-34)>>4;z<=(origin.getZ()+34)>>4;z++) {
                level.getChunk(x,z);level.getChunkSource().updateChunkForced(new net.minecraft.world.level.ChunkPos(x,z),true);
            }
        level.setBlock(origin,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);
        for(var c:org.ae2ts.ae2ts.spatial.SpatialStructure.constructionCells())level.setBlock(origin.offset(c.offset()),c.block().defaultBlockState(),2);
        var port=(AccessPortBlockEntity)level.getBlockEntity(origin);
        AccessPortBlockEntity.serverTick(level,origin,port.getBlockState(),port);
        h.assertTrue(port.spatial().formed(),"Real shell and pattern frame form");
        h.assertTrue(port.mainNode().getNode()!=null,"Spatial node created");
        var cell=org.ae2ts.ae2ts.spatial.SpatialStructure.cells().getFirst();var target=origin.offset(cell.offset());
        level.removeBlock(target,false);port.spatial().refresh();
        h.assertTrue(!port.spatial().formed(),"Shell damage invalidates in the same tick");
        level.setBlock(target,cell.block().defaultBlockState(),2);port.spatial().refresh();
        h.assertTrue(port.spatial().formed(),"Repair is accepted without stale recheck delay");
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void offPartialShellDismantlesAndPreservesRearCore(GameTestHelper h) {
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(2,30,2));
        level.setBlock(origin,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),3);
        var port=(AccessPortBlockEntity)level.getBlockEntity(origin);
        var cell=RecursiveTimeEntropyBlueprint.cells(port.getBlockState()).stream()
                .filter(c->!RecursiveTimeEntropyBlueprint.rearOffset(c.offset(),port.getBlockState())).findFirst().orElseThrow();
        var target=origin.offset(cell.offset());level.getChunkAt(target);
        level.setBlock(target,cell.block().defaultBlockState(),3);
        var rear=RecursiveTimeEntropyBlueprint.rear(port);level.getChunkAt(rear);
        level.setBlock(rear,TimeCoreRegistration.EULER.block().get().defaultBlockState(),3);
        var player=GameTestPlayers.create(h);player.setPos(origin.getCenter());
        h.assertTrue(!port.switchedOn(),"Controller starts off");
        h.assertTrue(TimeShellDismantle.dismantle(player,port),"Off and incomplete shell can be dismantled");
        h.assertTrue(level.isEmptyBlock(target),"Matching shell removed");
        h.assertTrue(level.getBlockEntity(origin)==port&&level.getBlockState(rear).is(TimeCoreRegistration.EULER.block().get()),"Controller and rear core preserved");
        h.assertTrue(!TimeShellDismantle.dismantle(player,port),"Repeated dismantle cannot duplicate drops");
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=20)
    public static void currentCpuConfigurationDoesNotOverflow(GameTestHelper h) {
        int[] lanes={0};
        var cpu=(appeng.api.networking.crafting.ICraftingCPU)java.lang.reflect.Proxy.newProxyInstance(
                CpuDispatchRepairGameTests.class.getClassLoader(),new Class<?>[]{appeng.api.networking.crafting.ICraftingCPU.class},
                (proxy,method,args)->{if(method.getName().equals("getCoProcessors"))return lanes[0];throw new UnsupportedOperationException(method.getName());});
        h.assertTrue(CpuDispatchCapacity.batchCopies(cpu)==1,"Base lane");
        lanes[0]=4095;h.assertTrue(CpuDispatchCapacity.batchCopies(cpu)==4096,"Live configuration");
        lanes[0]=Integer.MAX_VALUE;h.assertTrue(CpuDispatchCapacity.batchCopies(cpu)==2147483648L,"No signed int overflow");
        h.succeed();
    }
}
