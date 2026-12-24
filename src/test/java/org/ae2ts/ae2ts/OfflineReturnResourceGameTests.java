package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.vector.*;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
@EventBusSubscriber(modid=Ae2ts.MOD_ID,bus=EventBusSubscriber.Bus.MOD)
public final class OfflineReturnResourceGameTests {
    private static final Map<Level,Map<BlockPos,FluidTank>> TANKS=new WeakHashMap<>();
    private static final BlockPos TARGET=new BlockPos(4,1,4);
    private static final AEFluidKey WATER=AEFluidKey.of(Fluids.WATER);
    @SubscribeEvent public static void caps(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.FluidHandler.BLOCK,(level,pos,state,be,side)->
            side==Direction.UP?TANKS.getOrDefault(level,Map.of()).get(pos):null,Blocks.BARREL);
    }
    private static TimeTechInterfaceBlockEntity host(GameTestHelper h,int tier) {
        return VectorEnergyGameTests.host(h,tier);
    }
    private static FluidTank tank(GameTestHelper h,FluidTank tank) {
        h.setBlock(TARGET,Blocks.BARREL);TANKS.computeIfAbsent(h.getLevel(),k->new HashMap<>()).put(h.absolutePos(TARGET),tank);
        h.getLevel().invalidateCapabilities(h.absolutePos(TARGET));return tank;
    }
    private static long remaining(TimeTechInterfaceBlockEntity host,AEKey key) {
        long n=0;for(int i=0;i<9;i++)if(key.equals(host.getReturnInventory().getKey(i)))n+=host.getReturnInventory().getAmount(i);return n;
    }
    @GameTest(template="empty",timeoutTicks=130) public static void timeUnconfiguredReturnFluids(GameTestHelper h){fluid(h,0);}
    @GameTest(template="empty",timeoutTicks=130) public static void catchupUnconfiguredReturnFluids(GameTestHelper h){fluid(h,1);}
    @GameTest(template="empty",timeoutTicks=130) public static void surpassUnconfiguredReturnFluids(GameTestHelper h){fluid(h,2);}
    private static void fluid(GameTestHelper h,int tier) {
        var host=host(h,tier);var tank=tank(h,new FluidTank(1234));
        host.getReturnInventory().setStack(7,new GenericStack(WATER,2000));
        host.getReturnInventory().setStack(8,new GenericStack(TimeKey.INSTANCE,1000));
        int output=VectorEnergyGameTests.link(h,host,TARGET,true);
        host.vectorConnections().cyclePortMode(output,true); // energy helper leaves TIME; resource output needs ITEMS
        h.runAtTickTime(25,()->{
            h.assertTrue(!host.getMainNode().isActive()&&host.getConfig().isEmpty(),"Truly offline with zero resource markers");
            h.assertTrue(tank.getFluidAmount()==1234&&remaining(host,WATER)==766,"Unconfigured water from last return slots transfers up to actual capacity: tank="+tank.getFluidAmount()+" returns="+remaining(host,WATER)+" ports="+host.vectorConnections().ports());
            h.assertTrue(remaining(host,TimeKey.INSTANCE)==1000,"Stored time is not dumped as ordinary resource");
            tank.drain(1000,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            h.runAfterDelay(15,()->{h.assertTrue(tank.getFluidAmount()==1000&&remaining(host,WATER)==0,"Draining receiver resumes exact remaining water, no duplicate");
                host.vectorConnections().disconnect(output);host.getReturnInventory().setStack(7,new GenericStack(WATER,50));
                h.runAfterDelay(15,()->{h.assertTrue(tank.getFluidAmount()==1000&&remaining(host,WATER)==50,"Disconnect preserves returns");h.succeed();});});
        });
    }
    @GameTest(template="empty") public static void duplicateReturnFluidSlotsAndShortAcceptanceConserve(GameTestHelper h) {
        var host=host(h,2);
        host.getReturnInventory().setStack(0,new GenericStack(WATER,101));host.getReturnInventory().setStack(8,new GenericStack(WATER,99));
        var tank=new FluidTank(1000){@Override public int fill(FluidStack fluid,FluidAction action){return super.fill(fluid.copyWithAmount(action.execute()?Math.min(7,fluid.getAmount()):fluid.getAmount()),action);}};
        VectorTransfer.pushFluids(host.getOfflineVectorInventory(),tank,VectorResourceMode.ITEMS);
        h.assertTrue(tank.getFluidAmount()>0&&remaining(host,WATER)+tank.getFluidAmount()==200,"Short actual acceptance restores real fluid without loss or duplication across equal keys");
        var saved=host.saveWithFullMetadata(h.getLevel().registryAccess());host.getReturnInventory().clear();host.loadTag(saved,h.getLevel().registryAccess());
        var normal=new FluidTank(1000);VectorTransfer.pushFluids(host.getOfflineVectorInventory(),normal,VectorResourceMode.ITEMS);
        h.assertTrue(remaining(host,WATER)==0&&normal.getFluidAmount()+tank.getFluidAmount()==200,"Full native NBT reload retains and emits all remaining unconfigured fluid");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=130) public static void genericInterfaceTargetGetsAllReturnTypesWithoutMarkers(GameTestHelper h) {
        var host=host(h,0);h.setBlock(TARGET,TimeTechInterfaceRegistration.CATCHUP_BLOCK.get());
        var target=(TimeTechInterfaceBlockEntity)h.getBlockEntity(TARGET);
        host.getReturnInventory().setStack(0,new GenericStack(WATER,5000));
        host.getReturnInventory().setStack(8,new GenericStack(AEItemKey.of(net.minecraft.world.item.Items.DIAMOND),7));
        int output=VectorEnergyGameTests.link(h,host,TARGET,true);
        host.vectorConnections().cyclePortMode(output,true);
        h.runAtTickTime(30,()->{
            h.assertTrue(host.getReturnInventory().isEmpty()&&remaining(target,WATER)==5000&&remaining(target,AEItemKey.of(net.minecraft.world.item.Items.DIAMOND))==7,"Generic target receives actual mixed item/fluid returns without ghost configuration: source water="+remaining(host,WATER)+" target water="+remaining(target,WATER)+" diamonds="+remaining(target,AEItemKey.of(net.minecraft.world.item.Items.DIAMOND)));
            h.assertTrue(host.getStorage().isEmpty()&&target.getStorage().isEmpty()&&!host.getReturnInventory().canExtract(),"Returns remain outside stocking and public extraction");h.succeed();});
    }
}
