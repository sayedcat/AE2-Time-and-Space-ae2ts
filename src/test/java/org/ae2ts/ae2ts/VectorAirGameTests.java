package org.ae2ts.ae2ts;

import java.util.*;
import me.desht.pneumaticcraft.api.PNCCapabilities;
import me.desht.pneumaticcraft.api.pressure.PressureTier;
import me.desht.pneumaticcraft.api.tileentity.IAirHandlerMachine;
import me.desht.pneumaticcraft.common.capabilities.MachineAirHandler;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
@EventBusSubscriber(modid="ae2ts",bus=EventBusSubscriber.Bus.MOD)
public final class VectorAirGameTests {
    @GameTest(template="empty",timeoutTicks=140) public static void liquidCompressorKeepsFuelWhileAirTransfers(GameTestHelper h){compressorFuel(h,false);}
    @GameTest(template="empty",timeoutTicks=140) public static void advancedLiquidCompressorKeepsFuelWhileAirTransfers(GameTestHelper h){compressorFuel(h,true);}
    private static void compressorFuel(GameTestHelper h,boolean advanced){
        var host=VectorEnergyGameTests.host(h,2);
        var id=ResourceLocation.fromNamespaceAndPath("pneumaticcraft",advanced?"advanced_liquid_compressor":"liquid_compressor");
        h.setBlock(INPUT,BuiltInRegistries.BLOCK.get(id));
        var compressor=(me.desht.pneumaticcraft.common.block.entity.compressor.LiquidCompressorBlockEntity)h.getBlockEntity(INPUT);
        var source=h.getLevel().getCapability(PNCCapabilities.AIR_HANDLER_MACHINE,h.absolutePos(INPUT),Direction.UP);
        var target=store(h,OUTPUT,1000,0);
        var fuel=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,h.absolutePos(INPUT),Direction.UP);
        int in=VectorEnergyGameTests.link(h,host,INPUT,false);int out=VectorEnergyGameTests.link(h,host,OUTPUT,true);
        // Resource output was enabled by the common link helper.
        // Also create a distinct interface that used to steal fuel into its own return buffer.
        h.setBlock(1,1,3,org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.TIME_BLOCK.get());
        var other=(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(1,1,3));
        VectorEnergyGameTests.link(h,other,INPUT,false);
        h.runAtTickTime(5,()->{
            // Direct native capability filling and extraction still work; restriction is vector-local.
            h.assertTrue(fuel.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA,16000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE)==16000,"Native compressor accepts real lava fuel");
            source.addAir(10000);
            for(int i=0;i<20;i++)org.ae2ts.ae2ts.vector.VectorTransfer.pull(other,other.vectorConnections().get(1),i,org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS);
            h.assertTrue(fuel.getFluidInTank(0).getAmount()==16000&&other.getReturnInventory().isEmpty(),"Second offline interface never drains compressor fuel");
            h.runAfterDelay(25,()->{
                h.assertTrue(target.getAir()>0,"Native air continues transferring while compressor retains fuel");
                h.assertTrue(fuel.getFluidInTank(0).getAmount()>0&&host.getReturnInventory().isEmpty()&&other.getReturnInventory().isEmpty(),"Natural fuel consumption allowed; neither offline interface steals lava");
                var lava=org.ae2ts.ae2ts.vector.VectorAirBridge.fuelTank(compressor);
                h.assertTrue(lava,"Both native compressor tiers use fuel protection");h.succeed();
            });
        });
    }
    private static final BlockPos INPUT=new BlockPos(3,1,1),OUTPUT=new BlockPos(5,1,4);
    private static final Map<Level,Map<BlockPos,MachineAirHandler>> STORES=new WeakHashMap<>();
    @SubscribeEvent public static void caps(RegisterCapabilitiesEvent event){
        event.registerBlock(PNCCapabilities.AIR_HANDLER_MACHINE,(level,pos,state,be,side)->side==Direction.UP?STORES.getOrDefault(level,Map.of()).get(pos):null,Blocks.BARREL);
    }
    private static MachineAirHandler store(GameTestHelper h,BlockPos p,int volume,int air){
        h.setBlock(p,Blocks.BARREL);var handler=new MachineAirHandler(PressureTier.TIER_TWO,volume);handler.addAir(air);
        STORES.computeIfAbsent(h.getLevel(),k->new HashMap<>()).put(h.absolutePos(p),handler);h.getLevel().invalidateCapabilities(h.absolutePos(p));return handler;
    }
    @GameTest(template="empty",timeoutTicks=120) public static void timeOfflineAir(GameTestHelper h){flow(h,0);}
    @GameTest(template="empty",timeoutTicks=120) public static void catchupOfflineAir(GameTestHelper h){flow(h,1);}
    @GameTest(template="empty",timeoutTicks=120) public static void surpassOfflineAir(GameTestHelper h){flow(h,2);}
    private static void flow(GameTestHelper h,int tier){
        var host=VectorEnergyGameTests.host(h,tier);var source=store(h,INPUT,1000,6000);var target=store(h,OUTPUT,3000,0);
        VectorEnergyGameTests.link(h,host,INPUT,false);int output=VectorEnergyGameTests.link(h,host,OUTPUT,true);
        h.runAtTickTime(8,()->{
            h.assertTrue(source.getAir()==1500&&target.getAir()==4500,"Real air equalizes by volume, conserving all 6000 mL");
            h.assertTrue(source.getPressure()==target.getPressure()&&host.getStorage().isEmpty()&&host.getReturnInventory().isEmpty(),"Equal pressure without interface storage or ME inventory");
            target.addAir(-1000);
            h.runAfterDelay(2,()->{
                h.assertTrue(source.getAir()+target.getAir()==5000&&target.getAir()>3500,"Consumed air replenishes from source without creation");
                host.vectorConnections().disconnect(output);int before=source.getAir();target.addAir(-1000);
                h.runAfterDelay(4,()->{h.assertTrue(source.getAir()==before,"Disconnect stops air transfer");h.succeed();});
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180) public static void airOnlineAndFaceReplacement(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,2);var source=store(h,INPUT,1000,6000);var target=store(h,OUTPUT,1000,0);
        VectorEnergyGameTests.link(h,host,INPUT,false);int output=host.vectorConnections().reserve(Direction.UP);host.vectorConnections().connect(output,h.absolutePos(OUTPUT),Direction.DOWN);
        host.vectorConnections().cyclePortMode(output,false);host.vectorConnections().cyclePortItems(output);
        h.runAtTickTime(8,()->{
            h.assertTrue(target.getAir()==0&&source.getAir()==6000,"Selected closed capability face prevents transfer");
            host.vectorConnections().disconnect(output);host.vectorConnections().connect(output,h.absolutePos(OUTPUT),Direction.UP);
            host.vectorConnections().cyclePortMode(output,false);host.vectorConnections().cyclePortItems(output);
            h.runAfterDelay(4,()->{
                h.assertTrue(target.getAir()==3000&&source.getAir()==3000,"New face resolves native air capability");
                h.setBlock(0,1,1,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
                h.runAfterDelay(35,()->{
                    h.assertTrue(host.getMainNode().isActive(),"Host online");target.addAir(-2000);int before=source.getAir();
                    h.runAfterDelay(5,()->{
                        h.assertTrue(source.getAir()==before,"Online host stops air bridge");h.setBlock(0,1,1,Blocks.AIR);
                        h.runAfterDelay(45,()->{
                            h.assertTrue(!host.getMainNode().isActive()&&target.getAir()==2000,"Offline resumes conserved equalization");
                            h.setBlock(OUTPUT,Blocks.STONE);int remaining=source.getAir();
                            h.runAfterDelay(5,()->{h.assertTrue(source.getAir()==remaining,"Replaced block invalidates old handler");h.succeed();});
                        });
                    });
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=100) public static void airNoReverseNoOverflowAndVacuum(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);var source=store(h,INPUT,1000,0);var target=store(h,OUTPUT,1000,6000);
        VectorEnergyGameTests.link(h,host,INPUT,false);VectorEnergyGameTests.link(h,host,OUTPUT,true);
        h.runAtTickTime(8,()->{
            h.assertTrue(source.getAir()==0&&target.getAir()==6000,"Higher output pressure does not pump backwards");
            source.addAir(1234);target.addAir(-6500);
            new org.ae2ts.ae2ts.vector.VectorAirBridge().tick(host);
            h.assertTrue(source.getAir()+target.getAir()==734&&source.getAir()>=-1000&&target.getAir()>=-1000,"Vacuum floor and integer air conservation");
            source.addAir(Integer.MAX_VALUE-source.getAir());target.addAir(-target.getAir());
            source.setBaseVolume(Integer.MAX_VALUE);target.setBaseVolume(Integer.MAX_VALUE);
            new org.ae2ts.ae2ts.vector.VectorAirBridge().tick(host);
            h.assertTrue((long)source.getAir()+target.getAir()==Integer.MAX_VALUE&&source.getAir()>0&&target.getAir()>0,"Extreme air and volume use overflow-safe arithmetic");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=120) public static void realCompressorToNativeChargingStation(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);
        h.setBlock(INPUT,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("pneumaticcraft:air_compressor")));
        h.setBlock(OUTPUT,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("pneumaticcraft:charging_station")));
        var from=connectReal(h,host,INPUT,false);var to=connectReal(h,host,OUTPUT,true);
        h.runAtTickTime(10,()->{
            from.addAir(from.getVolume()*4);int total=from.getAir()+to.getAir();
            h.runAfterDelay(5,()->{
                h.assertTrue(to.getAir()>0&&from.getAir()+to.getAir()==total,"Actual compressor supplies actual charging station, with exact total air: source="+from.getAir()+" target="+to.getAir()+" expected="+total);
                h.assertTrue(host.getReturnInventory().isEmpty()&&host.getStorage().isEmpty(),"Actual air never enters interface inventory");
                for(var port:List.copyOf(host.vectorConnections().ports()))if(port.connected())host.vectorConnections().disconnect(port.number());
                h.runAfterDelay(4,()->{h.assertTrue(from.getAir()+to.getAir()<total,"Disconnect restores ordinary unconnected native leakage");h.succeed();});
            });
        });
    }
    private static IAirHandlerMachine connectReal(GameTestHelper h,org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity host,BlockPos p,boolean output){
        for(var face:Direction.values()){
            var air=h.getLevel().getCapability(PNCCapabilities.AIR_HANDLER_MACHINE,h.absolutePos(p),face);if(air==null)continue;
            int port=host.vectorConnections().reserve(Direction.UP);host.vectorConnections().connect(port,h.absolutePos(p),face);
            if(output){host.vectorConnections().cyclePortMode(port,false);host.vectorConnections().cyclePortItems(port);}return air;
        }
        throw new AssertionError("No native air face at "+p);
    }
    @GameTest(template="empty",timeoutTicks=100) public static void multipleAirOutputsAndSavedConnections(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,1);var source=store(h,INPUT,1000,6000);var first=store(h,OUTPUT,1000,0);var p=new BlockPos(6,1,1);var second=store(h,p,1000,0);
        VectorEnergyGameTests.link(h,host,INPUT,false);VectorEnergyGameTests.link(h,host,OUTPUT,true);VectorEnergyGameTests.link(h,host,p,true);
        h.runAtTickTime(12,()->{
            h.assertTrue(source.getAir()+first.getAir()+second.getAir()==6000&&first.getAir()>0&&second.getAir()>0,"Multiple air outputs share real source air without duplication");
            var tag=new net.minecraft.nbt.CompoundTag();host.vectorConnections().save(tag);
            for(var port:List.copyOf(host.vectorConnections().ports()))if(port.connected())host.vectorConnections().disconnect(port.number());
            var sourceTag=(net.minecraft.nbt.CompoundTag)source.serializeNBT();var firstTag=(net.minecraft.nbt.CompoundTag)first.serializeNBT();var secondTag=(net.minecraft.nbt.CompoundTag)second.serializeNBT();
            source.addAir(-source.getAir());first.addAir(-first.getAir());second.addAir(-second.getAir());
            source.deserializeNBT(sourceTag);first.deserializeNBT(firstTag);second.deserializeNBT(secondTag);host.vectorConnections().load(tag);
            first.addAir(-500);second.addAir(-500);
            h.runAfterDelay(5,()->{
                h.assertTrue(source.getAir()+first.getAir()+second.getAir()==5000&&first.getAir()>0&&second.getAir()>0,"Native air NBT and actual vector NBT restore conserved transfer");
                h.setBlock(1,1,1,Blocks.AIR);int before=source.getAir();first.addAir(-200);
                h.runAfterDelay(5,()->{h.assertTrue(source.getAir()==before,"Removed interface cannot continue air transfer");h.succeed();});
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=100) public static void nativeReceiverOverpressureStillExplodes(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,2);var source=store(h,INPUT,1000000,0);
        h.setBlock(OUTPUT,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("pneumaticcraft:charging_station")));
        VectorEnergyGameTests.link(h,host,INPUT,false);var target=connectReal(h,host,OUTPUT,true);
        h.runAtTickTime(25,()->{
            source.addAir(100000000);
            new org.ae2ts.ae2ts.vector.VectorAirBridge().tick(host);
            h.assertTrue(target.getPressure()>target.getCriticalPressure(),"Air bridge does not suppress native overpressure");
            h.runAfterDelay(8,()->{h.assertTrue(h.getLevel().getBlockEntity(h.absolutePos(OUTPUT))==null,"Native receiver explosion checks still execute");h.succeed();});
        });
    }
    @GameTest(template="empty",timeoutTicks=120) public static void actualTubeClosedFaceAndCapabilityRefresh(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);var source=store(h,INPUT,1000,6000);
        h.setBlock(OUTPUT,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("pneumaticcraft:pressure_tube")));
        var tube=(me.desht.pneumaticcraft.common.block.entity.tube.PressureTubeBlockEntity)h.getBlockEntity(OUTPUT);
        tube.setSideClosed(Direction.UP,true);
        VectorEnergyGameTests.link(h,host,INPUT,false);VectorEnergyGameTests.link(h,host,OUTPUT,true);
        h.runAtTickTime(8,()->{
            h.assertTrue(source.getAir()==6000,"Native tube closed face blocks vector air");
            tube.setSideClosed(Direction.UP,false);tube.initializeHullAirHandlers();
            h.runAfterDelay(4,()->{
                var air=tube.getAirHandler(Direction.UP);
                h.assertTrue(air!=null&&air.getAir()>0&&source.getAir()+air.getAir()==6000,"Reopened native tube refreshes capability and conserves air");h.succeed();
            });
        });
    }
}
