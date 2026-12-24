package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.networking.*;
import appeng.api.networking.pathing.ControllerState;
import appeng.blockentity.networking.ControllerBlockEntity;
import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.vector.*;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class VectorChannelGameTests {
    private static final BlockPos A = new BlockPos(3,1,1), B = new BlockPos(6,1,1), T = new BlockPos(3,1,5);
    private static TimeTechInterfaceBlockEntity host(GameTestHelper h, int tier, BlockPos pos) {
        h.setBlock(pos, switch(tier) { case 0 -> TimeTechInterfaceRegistration.TIME_BLOCK.get();
            case 1 -> TimeTechInterfaceRegistration.CATCHUP_BLOCK.get(); default -> TimeTechInterfaceRegistration.SURPASS_BLOCK.get(); });
        return (TimeTechInterfaceBlockEntity) h.getBlockEntity(pos);
    }
    private static TimeTechInterfaceBlockEntity host(GameTestHelper h, int tier) { return host(h,tier,new BlockPos(1,1,1)); }
    private static ControllerBlockEntity controller(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, AEBlocks.CONTROLLER.block()); h.setBlock(pos.above(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        return (ControllerBlockEntity) h.getBlockEntity(pos);
    }
    private static InterfaceBlockEntity device(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, AEBlocks.INTERFACE.block()); return (InterfaceBlockEntity) h.getBlockEntity(pos);
    }
    private static int link(GameTestHelper h, TimeTechInterfaceBlockEntity host, BlockPos pos, boolean out) {
        var links = host.vectorConnections(); int n = links.reserve(Direction.UP);
        h.assertTrue(links.connect(n,h.absolutePos(pos),Direction.UP),"Connected unique test endpoint");
        if(out) { links.cyclePortMode(n,false); links.cyclePortItems(n); }
        return n;
    }
    private static void same(GameTestHelper h, ControllerBlockEntity c, InterfaceBlockEntity d) {
        h.assertTrue(c.getMainNode().getGrid() == d.getMainNode().getGrid() && d.getMainNode().isActive(),
            "Actual powered AE device belongs to source grid and has channel: active="+d.getMainNode().isActive());
    }
    @GameTest(template="empty",timeoutTicks=180) public static void timeDirectChannel(GameTestHelper h) { direct(h,0); }
    @GameTest(template="empty",timeoutTicks=180) public static void catchupDirectChannel(GameTestHelper h) { direct(h,1); }
    @GameTest(template="empty",timeoutTicks=180) public static void surpassDirectChannel(GameTestHelper h) { direct(h,2); }
    private static void direct(GameTestHelper h,int tier) {
        var host=host(h,tier); var c=controller(h,A); var d=device(h,T);
        link(h,host,A,false); int out=link(h,host,T,true);
        h.runAtTickTime(45,()->{
            same(h,c,d); h.assertTrue(!host.getMainNode().isActive(),"Bridge stays offline and outside source grid");
            h.assertTrue(c.getMainNode().getGrid().getPathingService().getUsedChannels()==1,"Native channel accounting exactly one");
            host.vectorConnections().disconnect(out);
            h.runAfterDelay(40,()->{h.assertTrue(!d.getMainNode().isActive()&&d.getMainNode().getGrid()!=c.getMainNode().getGrid(),"Disconnect splits actual grid");h.succeed();});
        });
    }
    @GameTest(template="empty",timeoutTicks=180) public static void stoneAdjacentReceiverAndNoUntargetedStoneChain(GameTestHelper h) {
        var host=host(h,2);var c=controller(h,A);h.setBlock(T,Blocks.STONE);
        var d=device(h,T.east());h.setBlock(T.west(),Blocks.STONE);var remote=device(h,T.west(2));
        link(h,host,A,false);link(h,host,T,true);
        h.runAtTickTime(45,()->{same(h,c,d);h.assertTrue(!remote.getMainNode().isActive(),"Untargeted ordinary stone does not extend network indefinitely");
            h.setBlock(T,Blocks.AIR);
            h.runAfterDelay(40,()->{h.assertTrue(!d.getMainNode().isActive(),"Removing actual target clears relay");h.succeed();});});
    }
    @GameTest(template="empty",timeoutTicks=240) public static void lastSourceWinsDirectTargetAndDisconnectRestores(GameTestHelper h) { takeover(h,false); }
    @GameTest(template="empty",timeoutTicks=240) public static void lastSourceWinsStoneAndPersistsHostNbt(GameTestHelper h) { takeover(h,true); }
    private static void takeover(GameTestHelper h,boolean stone) {
        var hostA=host(h,0);var hostB=host(h,1,new BlockPos(1,1,3));var a=controller(h,A);var b=controller(h,B);
        if(stone) h.setBlock(T,Blocks.STONE);var d=device(h,stone?T.east():T);
        link(h,hostA,A,false);link(h,hostA,T,true);link(h,hostB,B,false);
        h.runAtTickTime(45,()->{same(h,a,d);int out=link(h,hostB,T,true);
            h.runAfterDelay(45,()->{same(h,b,d);h.assertTrue(a.getMainNode().getGrid()!=b.getMainNode().getGrid(),"Overwritten A never merges with winning B");
                if(stone) {
                    var savedA=hostA.saveWithFullMetadata(h.getLevel().registryAccess());
                    var savedB=hostB.saveWithFullMetadata(h.getLevel().registryAccess());
                    hostB.vectorConnections().load(savedB);hostA.vectorConnections().load(savedA);
                }
                h.runAfterDelay(10,()->{same(h,b,d);hostB.vectorConnections().disconnect(out);
                    h.runAfterDelay(40,()->{same(h,a,d);h.succeed();});});
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=190) public static void adjacentStoneTargetsNativeConflictAndRecovery(GameTestHelper h) { conflict(h,true); }
    @GameTest(template="empty",timeoutTicks=190) public static void adjacentReceiverTargetsNativeConflictAndRecovery(GameTestHelper h) { conflict(h,false); }
    private static void conflict(GameTestHelper h,boolean stone) {
        var hostA=host(h,0);var hostB=host(h,2,new BlockPos(1,1,3));var a=controller(h,A);var b=controller(h,B);
        InterfaceBlockEntity d;
        if(stone) {h.setBlock(T,Blocks.STONE);h.setBlock(T.east(),Blocks.STONE);d=device(h,T.south());}
        else {d=device(h,T);device(h,T.east());}
        link(h,hostA,A,false);link(h,hostA,T,true);link(h,hostB,B,false);int out=link(h,hostB,T.east(),true);
        h.runAtTickTime(50,()->{
            h.assertTrue(a.getMainNode().getGrid()==b.getMainNode().getGrid()
                &&a.getMainNode().getGrid().getPathingService().getControllerState()==ControllerState.CONTROLLER_CONFLICT
                &&!d.getMainNode().isActive(),"Separated real controllers conflict through adjacent target blocks");
            hostB.vectorConnections().disconnect(out);
            h.runAfterDelay(45,()->{same(h,a,d);h.assertTrue(a.getMainNode().getGrid()!=b.getMainNode().getGrid(),"Removing conflicting remote edge restores original grids");h.succeed();});
        });
    }
    @GameTest(template="empty",timeoutTicks=190) public static void targetStoneBesideOtherControllerNetworkConflicts(GameTestHelper h) {
        var host=host(h,0);var a=controller(h,A);var b=controller(h,B);h.setBlock(T,Blocks.STONE);
        var d=device(h,T.east());
        h.runAtTickTime(5,()->{
            var physical=GridHelper.createConnection(b.getMainNode().getNode(),d.getMainNode().getNode());
            link(h,host,A,false);link(h,host,T,true);
            h.runAfterDelay(45,()->{h.assertTrue(a.getMainNode().getGrid().getPathingService().getControllerState()==ControllerState.CONTROLLER_CONFLICT,"Existing other-channel device conflicts through target stone");
                physical.destroy();h.runAfterDelay(45,()->{same(h,a,d);h.succeed();});});
        });
    }
    @GameTest(template="empty",timeoutTicks=150) public static void adjacentTargetsSameControllerMultiblockNoConflict(GameTestHelper h) {
        var host=host(h,2);var a=controller(h,A);h.setBlock(A.east(),AEBlocks.CONTROLLER.block());
        var other=host(h,1,new BlockPos(1,1,3));h.setBlock(T,Blocks.STONE);h.setBlock(T.east(),Blocks.STONE);var d=device(h,T.south());
        link(h,host,A,false);link(h,host,T,true);link(h,other,A.east(),false);link(h,other,T.east(),true);
        h.runAtTickTime(50,()->{same(h,a,d);h.assertTrue(a.getMainNode().getGrid().getPathingService().getControllerState()==ControllerState.CONTROLLER_ONLINE,"Native adjacent controller structure remains valid");h.succeed();});
    }
    @GameTest(template="empty",timeoutTicks=230) public static void onlineDisablesBridgeOfflineRestoresAndHostRemovalCleans(GameTestHelper h) {
        var host=host(h,2);var a=controller(h,A);h.setBlock(T,Blocks.STONE);var d=device(h,T.east());link(h,host,A,false);link(h,host,T,true);
        h.runAtTickTime(40,()->{same(h,a,d);h.setBlock(0,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
            h.runAfterDelay(45,()->{h.assertTrue(host.getMainNode().isActive()&&!d.getMainNode().isActive(),"Online host stops channel relay");h.setBlock(0,1,1,Blocks.AIR);
                h.runAfterDelay(50,()->{same(h,a,d);h.setBlock(1,1,1,Blocks.AIR);
                    h.runAfterDelay(40,()->{h.assertTrue(!d.getMainNode().isActive(),"Removing bridge removes all native remote connections");h.succeed();});});});});
    }
    @GameTest(template="empty",timeoutTicks=180) public static void rejectSourceAndReplaceControllerNeverUsesStaleNode(GameTestHelper h) {
        var host=host(h,1);var a=controller(h,A);var d=device(h,T);int in=link(h,host,A,false);link(h,host,T,true);
        h.runAtTickTime(40,()->{same(h,a,d);host.vectorConnections().cyclePortMode(in,false);
            h.runAfterDelay(35,()->{h.assertTrue(!d.getMainNode().isActive(),"REJECT clears source");
                host.vectorConnections().cyclePortMode(in,false);h.setBlock(A,Blocks.STONE);
                h.runAfterDelay(5,()->{var replacement=controller(h,A);
                    h.runAfterDelay(45,()->{same(h,replacement,d);h.succeed();});});});});
    }
    @GameTest(template="empty",timeoutTicks=180) public static void nativeChannelCapacityNoInventedChannels(GameTestHelper h) {
        var host=host(h,0);var c=controller(h,A);h.setBlock(T,Blocks.STONE);link(h,host,A,false);link(h,host,T,true);
        var consumers=new ArrayList<IManagedGridNode>();
        h.runAtTickTime(5,()->{
            var d=device(h,T.east());
            h.runAfterDelay(5,()->{
                for(int i=0;i<35;i++) {var m=GridHelper.createManagedNode(new Object(),(owner,node)->{})
                    .setFlags(GridFlags.REQUIRE_CHANNEL).setIdlePowerUsage(1).setInWorldNode(false);
                    m.create(h.getLevel(),null);consumers.add(m);GridHelper.createConnection(d.getMainNode().getNode(),m.getNode());}
                h.runAfterDelay(50,()->{
                    long online=consumers.stream().filter(IManagedGridNode::isActive).count();
                    h.assertTrue(online>0&&online<=8&&c.getMainNode().getGrid().getPathingService().getUsedChannels()<=8,"Actual receiver's native eight-channel limit applies: "+online);
                    consumers.forEach(IManagedGridNode::destroy);h.succeed();});
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180) public static void realCableAndTerminalReceiveNativeChannels(GameTestHelper h) {
        var host=host(h,0);var a=controller(h,A);h.setBlock(T,Blocks.STONE);
        h.setBlock(T.east(),AEBlocks.CABLE_BUS.block());
        var bus=(appeng.blockentity.networking.CableBusBlockEntity)h.getBlockEntity(T.east());
        var cable=bus.addPart(appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT),null,null);
        var terminal=bus.addPart(appeng.core.definitions.AEParts.TERMINAL.asItem(),Direction.UP,null);
        link(h,host,A,false);link(h,host,T,true);
        h.runAtTickTime(45,()->{
            h.assertTrue(cable.getGridNode().getGrid()==a.getMainNode().getGrid()&&terminal.getGridNode().isActive(),"Real glass cable and terminal on stone get actual native channel");
            h.assertTrue(a.getMainNode().getGrid().getPathingService().getUsedChannels()==1,"Real terminal uses exactly one channel");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=230) public static void fullHostReplacementRestoresOrderAndSelectedSource(GameTestHelper h) {
        var hostA=host(h,0);var hostB=host(h,2,new BlockPos(1,1,3));var a=controller(h,A);var b=controller(h,B);
        h.setBlock(T,Blocks.STONE);var d=device(h,T.east());
        link(h,hostA,A,false);link(h,hostA,T,true);link(h,hostB,B,false);link(h,hostB,T,true);
        h.runAtTickTime(45,()->{same(h,b,d);
            var savedA=hostA.saveWithFullMetadata(h.getLevel().registryAccess());var savedB=hostB.saveWithFullMetadata(h.getLevel().registryAccess());
            h.setBlock(1,1,1,Blocks.AIR);h.setBlock(1,1,3,Blocks.AIR);
            h.runAfterDelay(40,()->{h.assertTrue(!d.getMainNode().isActive(),"All unloaded hosts leave no phantom connection");
                // Reverse creation order: the previous winner must remain the winner.
                var restoredB=host(h,2,new BlockPos(1,1,3));restoredB.loadTag(savedB,h.getLevel().registryAccess());
                var restoredA=host(h,0);restoredA.loadTag(savedA,h.getLevel().registryAccess());
                h.runAfterDelay(45,()->{same(h,b,d);h.assertTrue(a.getMainNode().getGrid()!=b.getMainNode().getGrid(),"Native BE replacement preserves winner regardless of load order");
                    var data=h.getLevel().getDataStorage().get(new net.minecraft.world.level.saveddata.SavedData.Factory<>(VectorChannelOrder::new,(tag,registries)->new VectorChannelOrder()),"ae2ts_vector_channel_order");
                    var counter=data.save(new CompoundTag(),h.getLevel().registryAccess()).getLong("Last");
                    h.assertTrue(counter>=restoredB.vectorConnections().channelOrder(2),"Persistent world counter retains newest port order");h.succeed();});
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=190) public static void singleHostMostRecentControllerInputWins(GameTestHelper h) {
        var host=host(h,1);var a=controller(h,A);var b=controller(h,B);var d=device(h,T);
        link(h,host,A,false);link(h,host,T,true);
        h.runAtTickTime(40,()->{same(h,a,d);int input=link(h,host,B,false);
            h.runAfterDelay(40,()->{same(h,b,d);h.assertTrue(a.getMainNode().getGrid()!=b.getMainNode().getGrid(),"One interface never joins both controller inputs to same target");
                host.vectorConnections().disconnect(input);h.runAfterDelay(40,()->{same(h,a,d);h.succeed();});});});
    }
    @GameTest(template="empty",timeoutTicks=190) public static void selectedReceiverFaceAndTargetReplacement(GameTestHelper h) {
        var host=host(h,0);var a=controller(h,A);var d=device(h,T);
        d.getMainNode().setExposedOnSides(EnumSet.of(Direction.DOWN));
        link(h,host,A,false);int out=link(h,host,T,true);
        h.runAtTickTime(40,()->{h.assertTrue(!d.getMainNode().isActive(),"Unexposed selected target face does not bypass machine restriction");
            d.getMainNode().setExposedOnSides(EnumSet.allOf(Direction.class));
            h.runAfterDelay(40,()->{same(h,a,d);h.setBlock(T,Blocks.STONE);var nearby=device(h,T.east());
                h.runAfterDelay(40,()->{same(h,a,nearby);host.vectorConnections().disconnect(out);
                    h.runAfterDelay(35,()->{h.assertTrue(!nearby.getMainNode().isActive(),"Direct receiver replaced with stone gets fresh relay and clears on removal");h.succeed();});});});});
    }
}
