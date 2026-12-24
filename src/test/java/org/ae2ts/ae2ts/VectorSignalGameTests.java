package org.ae2ts.ae2ts;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.vector.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VectorSignalGameTests {
    @GameTest(template="empty",timeoutTicks=180) public static void timeOfflineSignals(GameTestHelper h){signals(h,0);}
    @GameTest(template="empty",timeoutTicks=180) public static void catchupOfflineSignals(GameTestHelper h){signals(h,1);}
    @GameTest(template="empty",timeoutTicks=180) public static void surpassOfflineSignals(GameTestHelper h){signals(h,2);}
    private static TimeTechInterfaceBlockEntity host(GameTestHelper h,int tier){
        h.setBlock(1,1,1,switch(tier){case 0->TimeTechInterfaceRegistration.TIME_BLOCK.get();case 1->TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();default->TimeTechInterfaceRegistration.SURPASS_BLOCK.get();});
        return (TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(1,1,1));
    }
    private static int link(GameTestHelper h,TimeTechInterfaceBlockEntity host,BlockPos pos,boolean output){
        var links=host.vectorConnections();int n=links.reserve(Direction.UP);links.connect(n,h.absolutePos(pos),Direction.UP);
        // New connections inherit BOTH input on / output off. Set each independently.
        if(output){links.cyclePortMode(n,false);links.cyclePortItems(n);}
        return n;
    }
    private static void signals(GameTestHelper h,int tier){
        var host=host(h,tier);
        var source=new BlockPos(3,1,1);var direct=new BlockPos(1,1,4);var stone=new BlockPos(4,1,4);var adjacent=stone.east();
        h.setBlock(source,Blocks.REDSTONE_BLOCK);h.setBlock(direct,Blocks.REDSTONE_LAMP);h.setBlock(stone,Blocks.STONE);h.setBlock(adjacent,Blocks.REDSTONE_LAMP);
        int input=link(h,host,source,false);link(h,host,direct,true);int output=link(h,host,stone,true);
        h.runAtTickTime(12,()->{
            h.assertTrue(!host.getMainNode().isActive(),"Host genuinely offline");
            h.assertTrue(h.getBlockState(direct).getValue(RedstoneLampBlock.LIT),"Directly targeted lamp receives offline redstone");
            h.assertTrue(h.getBlockState(adjacent).getValue(RedstoneLampBlock.LIT),"Lamp beside target stone receives signal");
            h.assertTrue(h.getLevel().getSignal(h.absolutePos(stone),Direction.NORTH)==15,"Target emits original strength fifteen");
            host.vectorConnections().disconnect(output);
            h.runAfterDelay(8,()->{
                h.assertTrue(!h.getBlockState(adjacent).getValue(RedstoneLampBlock.LIT),"Disconnect clears stone output");
                h.assertTrue(h.getBlockState(direct).getValue(RedstoneLampBlock.LIT),"Other output remains active");
                h.setBlock(source,Blocks.STONE);
                h.runAfterDelay(8,()->{
                    h.assertTrue(!h.getBlockState(direct).getValue(RedstoneLampBlock.LIT),"Source off clears direct receiver");
                    h.setBlock(source,Blocks.REDSTONE_BLOCK);
                    h.runAfterDelay(8,()->{
                        h.assertTrue(h.getBlockState(direct).getValue(RedstoneLampBlock.LIT),"Source resumes without reconnecting");
                        h.setBlock(1,1,1,Blocks.AIR);
                        h.runAfterDelay(8,()->{h.assertTrue(!h.getBlockState(direct).getValue(RedstoneLampBlock.LIT),"Breaking interface clears actual lamp");h.succeed();});
                    });
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=200) public static void offlineLightIlluminatesAroundStoneAndClears(GameTestHelper h){
        var host=host(h,2);var source=new BlockPos(3,1,1);var target=new BlockPos(4,1,4);
        h.setBlock(source,Blocks.GLOWSTONE);h.setBlock(target,Blocks.STONE);
        link(h,host,source,false);int output=link(h,host,target,true);
        h.runAtTickTime(25,()->{
            h.assertTrue(VectorSignals.light(h.getLevel(),h.absolutePos(target))==15,"Target receives glowstone emission fifteen");
            h.assertTrue(h.getLevel().getBrightness(LightLayer.BLOCK,h.absolutePos(target).east())>=14,"Actual light engine illuminates beside opaque stone");
            host.vectorConnections().disconnect(output);
            h.runAfterDelay(25,()->{
                h.assertTrue(VectorSignals.light(h.getLevel(),h.absolutePos(target))==0,"Disconnected light emission removed");
                // Source is five blocks away, so native source illumination may remain below fourteen.
                h.assertTrue(h.getLevel().getBrightness(LightLayer.BLOCK,h.absolutePos(target).east())<14,"Actual light propagation recalculates after disconnect");
                h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=200) public static void onlineInterfaceStopsSignalsAndOfflineResumes(GameTestHelper h){
        var host=host(h,0);var source=new BlockPos(3,1,1);var target=new BlockPos(4,1,4);
        h.setBlock(source,Blocks.REDSTONE_BLOCK);h.setBlock(target,Blocks.REDSTONE_LAMP);
        link(h,host,source,false);link(h,host,target,true);
        h.runAtTickTime(15,()->{
            h.assertTrue(h.getBlockState(target).getValue(RedstoneLampBlock.LIT),"Offline lamp initially on");
            h.setBlock(0,1,1,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
            h.runAfterDelay(40,()->{
                h.assertTrue(host.getMainNode().isActive()&&!h.getBlockState(target).getValue(RedstoneLampBlock.LIT),"Online host clears signal");
                h.setBlock(0,1,1,Blocks.AIR);
                h.runAfterDelay(50,()->{
                    h.assertTrue(!host.getMainNode().isActive()&&h.getBlockState(target).getValue(RedstoneLampBlock.LIT),"Real network outage restores offline signal");h.succeed();
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=140) public static void analogStrengthMultipleInputsAndSavedConnections(GameTestHelper h){
        var host=host(h,1);var weak=new BlockPos(3,1,1);var strong=new BlockPos(4,1,1);var target=new BlockPos(4,1,4);
        h.setBlock(weak,Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState().setValue(net.minecraft.world.level.block.WeightedPressurePlateBlock.POWER,7));
        h.setBlock(strong,Blocks.REDSTONE_BLOCK);h.setBlock(target,Blocks.STONE);
        link(h,host,weak,false);int input=link(h,host,strong,false);link(h,host,target,true);
        h.runAtTickTime(12,()->{
            h.assertTrue(h.getLevel().getSignal(h.absolutePos(target),Direction.SOUTH)==15,"Strongest input wins");
            host.vectorConnections().cyclePortMode(input,false); // BOTH -> REJECT
            h.runAfterDelay(6,()->{
                h.assertTrue(h.getLevel().getSignal(h.absolutePos(target),Direction.SOUTH)==7,"Analog strength retained after stronger input rejected");
                var saved=host.saveWithFullMetadata(h.getLevel().registryAccess());
                host.vectorConnections().load(new net.minecraft.nbt.CompoundTag());
                h.runAfterDelay(4,()->{
                    h.assertTrue(h.getLevel().getSignal(h.absolutePos(target),Direction.SOUTH)==0,"Removed connections clear output");
                    host.loadWithComponents(saved,h.getLevel().registryAccess());
                    h.runAfterDelay(6,()->{
                        h.assertTrue(h.getLevel().getSignal(h.absolutePos(target),Direction.SOUTH)==7,"Complete native NBT restores per-port input/output settings");h.succeed();
                    });
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=140) public static void lightKeepsSourceBrightnessAndUpdatesOnSourceChange(GameTestHelper h){
        var host=host(h,0);var source=new BlockPos(3,1,1);var target=new BlockPos(4,1,4);
        h.setBlock(source,Blocks.REDSTONE_TORCH);h.setBlock(target,Blocks.STONE);
        link(h,host,source,false);link(h,host,target,true);
        h.runAtTickTime(20,()->{
            h.assertTrue(VectorSignals.light(h.getLevel(),h.absolutePos(target))==7,"Redstone torch transfers actual light seven rather than fifteen");
            h.setBlock(source,Blocks.GLOWSTONE);
            h.runAfterDelay(15,()->{
                h.assertTrue(VectorSignals.light(h.getLevel(),h.absolutePos(target))==15,"Source change refreshes light brightness");
                h.setBlock(source,Blocks.STONE);
                h.runAfterDelay(20,()->{h.assertTrue(VectorSignals.light(h.getLevel(),h.absolutePos(target))==0,"Nonluminous source clears output light");h.succeed();});
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=140) public static void multipleInterfacesDoNotEraseOtherOutputs(GameTestHelper h){
        var first=host(h,0);h.setBlock(2,1,1,TimeTechInterfaceRegistration.SURPASS_BLOCK.get());
        var second=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        var source=new BlockPos(4,1,1);var target=new BlockPos(4,1,4);
        h.setBlock(source,Blocks.REDSTONE_BLOCK);h.setBlock(target,Blocks.REDSTONE_LAMP);
        link(h,first,source,false);link(h,first,target,true);link(h,second,source,false);link(h,second,target,true);
        h.runAtTickTime(12,()->{
            h.assertTrue(h.getBlockState(target).getValue(RedstoneLampBlock.LIT),"Two hosts share receiver");
            h.setBlock(1,1,1,Blocks.AIR);
            h.runAfterDelay(8,()->{
                h.assertTrue(h.getBlockState(target).getValue(RedstoneLampBlock.LIT),"Removing one host retains other real source");
                h.setBlock(2,1,1,Blocks.AIR);
                h.runAfterDelay(8,()->{h.assertTrue(!h.getBlockState(target).getValue(RedstoneLampBlock.LIT),"Removing final host clears receiver");h.succeed();});
            });
        });
    }
}
