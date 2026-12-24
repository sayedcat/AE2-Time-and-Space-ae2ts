package org.ae2ts.ae2ts;

import java.util.*;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import net.minecraft.core.*;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.create.VectorKineticNetwork;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class VectorStressGameTests {
    private static final BlockPos INPUT=new BlockPos(3,2,1),OUTPUT=new BlockPos(5,2,4);
    private static KineticBlockEntity k(GameTestHelper h,BlockPos p){return (KineticBlockEntity)h.getBlockEntity(p);}
    private static CreativeMotorBlockEntity motor(GameTestHelper h,Axis axis) {
        var face=Direction.fromAxisAndDirection(axis,Direction.AxisDirection.POSITIVE);
        h.setBlock(INPUT.relative(face.getOpposite()),AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING,face));
        return (CreativeMotorBlockEntity)h.getBlockEntity(INPUT.relative(face.getOpposite()));
    }
    @GameTest(template="empty",timeoutTicks=180) public static void timeStressAllAxes(GameTestHelper h){axes(h,0);}
    @GameTest(template="empty",timeoutTicks=180) public static void catchupStressAllAxes(GameTestHelper h){axes(h,1);}
    @GameTest(template="empty",timeoutTicks=180) public static void surpassStressAllAxes(GameTestHelper h){axes(h,2);}
    @GameTest(template="empty",timeoutTicks=180) public static void verticalSourceAllTargetAxes(GameTestHelper h){sourceAxes(h,Axis.Y);}
    @GameTest(template="empty",timeoutTicks=180) public static void northSouthSourceAllTargetAxes(GameTestHelper h){sourceAxes(h,Axis.Z);}
    private static void sourceAxes(GameTestHelper h,Axis sourceAxis){
        var host=VectorEnergyGameTests.host(h,0);var m=motor(h,sourceAxis);
        h.setBlock(INPUT,AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,sourceAxis));
        h.setBlock(OUTPUT,AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Axis.X));
        VectorEnergyGameTests.link(h,host,INPUT,false);VectorEnergyGameTests.link(h,host,OUTPUT,true);
        for(int i=0;i<3;i++){
            final Axis targetAxis=Axis.values()[i];int tick=20+i*25;
            h.runAtTickTime(tick,()->changeAxis(h,targetAxis));
            h.runAtTickTime(tick+10,()->{
                // Independently compare signed RPM along reference outward normals: west/north negative, up positive.
                float input=k(h,INPUT).getSpeed()*(sourceAxis==Axis.Y?1:-1);
                float output=k(h,OUTPUT).getSpeed()*(targetAxis==Axis.Y?1:-1);
                h.assertTrue(input!=0&&input==output,"Matching observer direction for "+sourceAxis+" to "+targetAxis);
            });
        }
        h.runAtTickTime(90,h::succeed);
    }
    private static void axes(GameTestHelper h,int tier){
        var host=VectorEnergyGameTests.host(h,tier);
        var m=motor(h,Axis.X);h.setBlock(INPUT,AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Axis.X));
        h.setBlock(OUTPUT,AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Axis.X));
        VectorEnergyGameTests.link(h,host,INPUT,false);VectorEnergyGameTests.link(h,host,OUTPUT,true);
        h.runAtTickTime(20,()->{
            h.assertTrue(k(h,OUTPUT).getSpeed()==k(h,INPUT).getSpeed()&&k(h,OUTPUT).getSpeed()!=0,"Equal-axis shafts have identical RPM");
            h.assertTrue(Objects.equals(k(h,INPUT).network,k(h,OUTPUT).network),"Both endpoints belong to the actual source kinetic network");
            changeAxis(h,Axis.Y);
            h.runAfterDelay(10,()->{
                h.assertTrue(k(h,OUTPUT).getSpeed()==-k(h,INPUT).getSpeed(),"West to above observer changes signed RPM");
                changeAxis(h,Axis.Z);
                h.runAfterDelay(10,()->{
                    h.assertTrue(k(h,OUTPUT).getSpeed()==k(h,INPUT).getSpeed(),"West to north observer preserves signed RPM");
                    m.generatedSpeed.setValue(-64);m.updateGeneratedRotation();
                    h.runAfterDelay(10,()->{h.assertTrue(k(h,OUTPUT).getSpeed()==-64,"Source reverse and RPM change propagate natively");h.succeed();});
                });
            });
        });
    }
    private static void changeAxis(GameTestHelper h,Axis axis){
        KineticBlockEntity.switchToBlockState(h.getLevel(),h.absolutePos(OUTPUT),AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,axis));
    }
    @GameTest(template="empty",timeoutTicks=150) public static void savedRemoteSourceRejectsMissingBridge(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);motor(h,Axis.X);
        h.setBlock(INPUT,AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Axis.X));
        h.setBlock(OUTPUT,AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Axis.X));
        VectorEnergyGameTests.link(h,host,INPUT,false);int output=VectorEnergyGameTests.link(h,host,OUTPUT,true);
        h.runAtTickTime(20,()->{
            var target=k(h,OUTPUT);var tag=target.saveWithFullMetadata(h.getLevel().registryAccess());
            h.assertTrue(tag.getBoolean("Ae2tsVectorSource"),"Actual native block entity NBT marks remote source");
            host.vectorConnections().disconnect(output);
            h.runAfterDelay(5,()->{
                target.loadWithComponents(tag,h.getLevel().registryAccess());
                h.runAfterDelay(5,()->{h.assertTrue(target.getSpeed()==0&&!target.hasSource(),"Native NBT stale remote source cleared even while original source still runs");h.succeed();});
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=160) public static void nativeMachinesAndEncasedGears(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);motor(h,Axis.X);
        var encased=AllBlocks.ANDESITE_ENCASED_COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS,Axis.X);
        for(var property:encased.getProperties())if(property instanceof net.minecraft.world.level.block.state.properties.BooleanProperty flag && flag.getName().contains("shaft"))encased=encased.setValue(flag,true);
        h.setBlock(INPUT,encased);
        h.setBlock(OUTPUT,AllBlocks.DEPLOYER.getDefaultState());
        VectorEnergyGameTests.link(h,host,INPUT,false);int output=VectorEnergyGameTests.link(h,host,OUTPUT,true);
        h.runAtTickTime(25,()->{
            var source=k(h,INPUT);var hand=k(h,OUTPUT);
            h.assertTrue(hand.getSpeed()!=0&&Objects.equals(source.network,hand.network),"Actual deployer receives remote kinetics from encased cog: source="+source.getSpeed()+" hand="+hand.getSpeed());
            h.assertTrue(source.getOrCreateNetwork().members.containsKey(hand)&&source.getOrCreateNetwork().calculateStress()>0,"Deployer consumes actual source-network stress");
            // Keep the same coordinates and links, replace the machine itself.
            h.setBlock(OUTPUT,AllBlocks.MECHANICAL_CRAFTER.getDefaultState());
            h.runAfterDelay(10,()->{
                var crafter=k(h,OUTPUT);
                h.assertTrue(crafter.getSpeed()!=0&&Objects.equals(source.network,crafter.network),"Replacement mechanical crafter joins actual network");
                // Persist and restore the real vector configuration.
                var tag=new net.minecraft.nbt.CompoundTag();host.vectorConnections().save(tag);
                host.vectorConnections().disconnect(output);
                h.runAfterDelay(5,()->{
                    h.assertTrue(crafter.getSpeed()==0,"Removed virtual link stops real crafter");
                    host.vectorConnections().load(tag);
                    h.runAfterDelay(8,()->{
                        h.assertTrue(crafter.getSpeed()!=0,"Saved vector NBT rebuilds native connection");
                        h.setBlock(INPUT,Blocks.AIR);
                        h.runAfterDelay(8,()->{h.assertTrue(crafter.getSpeed()==0,"Removed input clears remote native speed");h.succeed();});
                    });
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=150) public static void multipleOutputsRealLoadNoCapacityDuplication(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,1);var m=motor(h,Axis.Y);var other=new BlockPos(6,2,1);
        h.setBlock(INPUT,AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Axis.Y));
        h.setBlock(OUTPUT,AllBlocks.MILLSTONE.getDefaultState());h.setBlock(other,AllBlocks.MILLSTONE.getDefaultState());
        VectorEnergyGameTests.link(h,host,INPUT,false);VectorEnergyGameTests.link(h,host,OUTPUT,true);VectorEnergyGameTests.link(h,host,other,true);
        h.runAtTickTime(25,()->{
            var source=k(h,INPUT);var first=k(h,OUTPUT);var second=k(h,other);var net=source.getOrCreateNetwork();
            h.assertTrue(Objects.equals(first.network,second.network)&&Objects.equals(source.network,first.network),"Multiple outputs share one real network");
            h.assertTrue(net.sources.size()==1&&net.sources.containsKey(m),"Bridge creates no capacity or duplicate generators");
            float expected=(first.calculateStressApplied()+second.calculateStressApplied())*Math.abs(source.getTheoreticalSpeed());
            h.assertTrue(net.calculateStress()==expected,"Both remote consumers are counted exactly once");
            h.setBlock(host.getBlockPos().subtract(h.absolutePos(BlockPos.ZERO)),Blocks.AIR);
            h.runAfterDelay(8,()->{h.assertTrue(first.getSpeed()==0&&second.getSpeed()==0,"Breaking interface disconnects every output");h.succeed();});
        });
    }
    @GameTest(template="empty",timeoutTicks=160) public static void stressLoadAndNativeOverloadRecovery(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);var m=motor(h,Axis.Y);
        h.setBlock(INPUT,AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Axis.Y));
        h.setBlock(OUTPUT,AllBlocks.MILLSTONE.getDefaultState());
        VectorEnergyGameTests.link(h,host,INPUT,false);VectorEnergyGameTests.link(h,host,OUTPUT,true);
        h.runAtTickTime(25,()->{
            var source=k(h,INPUT);var load=k(h,OUTPUT);var net=source.getOrCreateNetwork();
            h.assertTrue(net.members.containsKey(load)&&net.calculateStress()>0,"Remote millstone real stress is included in source network");
            net.updateCapacityFor(m,0);net.updateNetwork();
            h.assertTrue(source.isOverStressed()&&load.isOverStressed()&&source.getSpeed()==0&&load.getSpeed()==0,"Create's native network overload stops both ends");
            net.updateCapacityFor(m,m.calculateAddedStressCapacity());net.updateNetwork();
            h.assertTrue(!source.isOverStressed()&&!load.isOverStressed()&&load.getSpeed()!=0,"Native capacity restoration recovers both ends");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180) public static void stressDisconnectAndOnlineStop(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,2);motor(h,Axis.X);
        h.setBlock(INPUT,AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Axis.X));
        h.setBlock(OUTPUT,AllBlocks.ANDESITE_ENCASED_SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Axis.X));
        VectorEnergyGameTests.link(h,host,INPUT,false);int out=VectorEnergyGameTests.link(h,host,OUTPUT,true);
        h.runAtTickTime(20,()->{
            h.assertTrue(k(h,OUTPUT).getSpeed()!=0,"Encased shaft receives native rotation");
            h.setBlock(0,1,1,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
            h.runAfterDelay(35,()->{
                h.assertTrue(host.getMainNode().isActive()&&k(h,OUTPUT).getSpeed()==0,"Online removes bridge and stops remote shaft");
                h.setBlock(0,1,1,Blocks.AIR);
                h.runAfterDelay(45,()->{
                    h.assertTrue(!host.getMainNode().isActive()&&k(h,OUTPUT).getSpeed()!=0,"Offline restores native graph");
                    host.vectorConnections().disconnect(out);
                    h.runAfterDelay(8,()->{h.assertTrue(k(h,OUTPUT).getSpeed()==0&&!k(h,OUTPUT).hasNetwork(),"Disconnect clears native source and network");h.succeed();});
                });
            });
        });
    }
}
