package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.vector.VectorResourceMode;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid=Ae2ts.MOD_ID, bus=EventBusSubscriber.Bus.MOD)
public final class InterfaceFluxGameTests {
    private static final BlockPos POS = new BlockPos(2,3,2);
    private static final Map<BlockPos, Receiver> RECEIVERS = new HashMap<>();
    @SubscribeEvent public static void caps(RegisterCapabilitiesEvent e) {
        e.registerBlock(Capabilities.EnergyStorage.BLOCK, (level,pos,state,be,side) -> {
            var receiver = RECEIVERS.get(pos);
            if (receiver != null) receiver.face = side;
            return receiver;
        }, Blocks.BARREL, AEBlocks.INTERFACE.block());
    }
    private static boolean installed() { return ModList.get().isLoaded("appflux"); }
    private static AEKey fe() {
        return com.glodblock.github.appflux.common.me.key.FluxKey.of(
                com.glodblock.github.appflux.common.me.key.type.EnergyType.FE);
    }
    private static TimeTechInterfacePart setup(GameTestHelper h, int tier, boolean creative) {
        h.setBlock(1,3,2,AEBlocks.CREATIVE_ENERGY_CELL.block());
        PartHelper.setPart(h.getLevel(),h.absolutePos(POS),null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
        var item = tier==0 ? TimeTechInterfaceRegistration.TIME_PART.get() : tier==1
                ? TimeTechInterfaceRegistration.CATCHUP_PART.get() : TimeTechInterfaceRegistration.SURPASS_PART.get();
        var part=PartHelper.setPart(h.getLevel(),h.absolutePos(POS),Direction.UP,null,item);
        for (boolean output : new boolean[]{false,true})
            while(part.resourceMode(output)!=VectorResourceMode.REJECT) part.cycleMode(output);
        h.setBlock(3,3,2,AEBlocks.DRIVE.block());
        drive(h).getInternalInventory().setItemDirect(0,creative ? ModItem.CREATIVE_TIME_CELL.toStack() : ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack());
        return part;
    }
    private static appeng.blockentity.storage.DriveBlockEntity drive(GameTestHelper h) {
        return (appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,3,2));
    }
    private static MEStorage network(TimeTechInterfacePart p) { return p.timeLogic().grid().getStorageService().getInventory(); }
    private static IEnergyStorage cap(GameTestHelper h, Direction side) {
        return h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK,h.absolutePos(POS),side);
    }
    private static final class Sink implements MEStorage {
        long count, capacity=Long.MAX_VALUE, perCall=Long.MAX_VALUE, calls, maxRequest;
        public Component getDescription() { return Component.literal("Mounted FE regression storage"); }
        public long insert(AEKey key,long amount,Actionable mode,IActionSource source) {
            if (!key.equals(fe())) return 0;
            long taken=Math.min(amount,Math.min(capacity-count,perCall));
            if(mode==Actionable.MODULATE) { count+=taken;calls++;maxRequest=Math.max(maxRequest,amount); }
            return taken;
        }
        public long extract(AEKey key,long amount,Actionable mode,IActionSource source) {
            if(!key.equals(fe()))return 0;
            long taken=Math.min(amount,count);if(mode==Actionable.MODULATE)count-=taken;return taken;
        }
        public void getAvailableStacks(KeyCounter counter) { if(count>0)counter.add(fe(),count); }
    }
    private static Sink mount(TimeTechInterfacePart p) {
        var sink=new Sink();p.timeLogic().grid().getStorageService().addGlobalStorageProvider(m->m.mount(sink));return sink;
    }
    private static final class Receiver implements IEnergyStorage {
        int stored, actualLimit=Integer.MAX_VALUE; Direction face;
        Runnable onReceive=()->{};
        public int receiveEnergy(int n,boolean sim) {
            int accepted=Math.min(n,Math.min(Integer.MAX_VALUE-stored,sim?Integer.MAX_VALUE:actualLimit));
            if(!sim) { stored+=accepted;onReceive.run(); }return accepted;
        }
        public int extractEnergy(int n,boolean sim){return 0;}
        public int getEnergyStored(){return stored;}
        public int getMaxEnergyStored(){return Integer.MAX_VALUE;}
        public boolean canReceive(){return true;}
        public boolean canExtract(){return false;}
    }
    private static Receiver receiver(GameTestHelper h,TimeTechInterfacePart p) {
        h.getLevel().setBlock(p.adjacentPort().target(),Blocks.BARREL.defaultBlockState(),3);
        var r=new Receiver();RECEIVERS.put(p.adjacentPort().target(),r);return r;
    }

    @GameTest(template="empty",timeoutTicks=160)
    public static void capabilityRealFECellSimulationAndRemoval(GameTestHelper h) {
        var p=setup(h,1,false);
        h.runAtTickTime(80,()->{
            if(!installed()) { h.assertTrue(cap(h,Direction.UP)==null,"No AppFlux means no FE capability or forced dependency");h.succeed();return; }
            drive(h).getInternalInventory().setItemDirect(1,new ItemStack(com.glodblock.github.appflux.common.AFSingletons.FE_CELL_1k));
            h.runAfterDelay(4,()->{
                var cap=cap(h,Direction.UP);h.assertTrue(cap!=null&&cap(h,Direction.NORTH)==null,"Installed face alone exposes FE");
                h.assertTrue(cap.receiveEnergy(12345,true)==12345&&cap.getEnergyStored()==0,"Simulation leaves real FE cell empty");
                h.assertTrue(cap.receiveEnergy(12345,false)==12345&&cap.getEnergyStored()==12345,"Actual input reaches actual AppFlux drive cell");
                h.assertTrue(cap.extractEnergy(2345,true)==2345&&cap.getEnergyStored()==12345,"Simulated output preserves balance");
                h.assertTrue(cap.extractEnergy(2345,false)==2345&&cap.getEnergyStored()==10000,"Actual output removes FE exactly once");
                h.assertTrue(cap.receiveEnergy(-1,false)==0&&cap.extractEnergy(-1,false)==0,"Negative requests do not mutate FE");
                h.assertTrue(cap.getMaxEnergyStored()>=10000,"Capacity respects FE storage");
                p.getHost().removePartFromSide(p.getSide());
                h.assertTrue(cap.receiveEnergy(1,false)==0&&cap.extractEnergy(1,false)==0&&!cap.canReceive(),"Retained wrapper stops immediately after dismantling");h.succeed();
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=180)
    public static void infinityExactThresholdCadenceRejectionAndSwitch(GameTestHelper h) {
        var p=setup(h,2,false);p.setInfinityMode(true);
        h.runAtTickTime(80,()->{
            if(!installed()){h.succeed();return;}
            var sink=mount(p);sink.capacity=50;sink.perCall=25;
            long threshold=TimeInfinityOreProduction.TIME_THRESHOLD_MB;
            network(p).insert(TimeKey.INSTANCE,threshold,Actionable.MODULATE,p.timeLogic().source());
            h.runAfterDelay(12,()->{
                h.assertTrue(sink.calls==0,"Exactly Integer.MAX_VALUE B does not qualify");
                network(p).insert(TimeKey.INSTANCE,1,Actionable.MODULATE,p.timeLogic().source());
                h.runAfterDelay(22,()->{
                    h.assertTrue(sink.count==50&&sink.maxRequest==Long.MAX_VALUE,"+1mB qualifies without ground/target and requests full long");
                    h.assertTrue(network(p).extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,p.timeLogic().source())==threshold+1,"Generation never consumes time");
                    h.assertTrue(p.getReturnInventory().isEmpty(),"Rejected generated FE is not buffered");
                    long calls=sink.calls; p.fluxAccess().tick();p.fluxAccess().tick();
                    h.assertTrue(sink.calls==calls,"Same world tick cannot inject twice");
                    h.runAfterDelay(10,()->{
                        h.assertTrue(sink.calls==calls+1&&sink.count==50,"Exactly one fresh long attempt each ten ticks, even when full");
                        p.setInfinityMode(false);sink.count=0;
                        h.runAfterDelay(12,()->{h.assertTrue(sink.count==0&&sink.calls==calls+1,"Disabling stops with no debt or catchup");h.succeed();});
                    });
                });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=160)
    public static void activeOutputRefundSurvivesNetworkRefusal(GameTestHelper h) {
        var p=setup(h,1,false);var receiver=receiver(h,p);
        h.runAtTickTime(80,()->{
            if(!installed()){h.succeed();return;}
            var sink=mount(p);sink.count=1000;receiver.actualLimit=7;
            receiver.onReceive=()->sink.capacity=sink.count;
            p.fluxAccess().tick();
            h.runAfterDelay(1,()->{
                long buffered=0;
                for(int i=0;i<p.getReturnInventory().size();i++)if(fe().equals(p.getReturnInventory().getKey(i)))buffered+=p.getReturnInventory().getAmount(i);
                h.assertTrue(receiver.stored==7&&sink.count==0&&buffered==993,"Partial real reception and refused refund preserve every paid FE");
                h.assertTrue(receiver.face==Direction.DOWN,"Only adjacent opposite face receives");
                var saved=new net.minecraft.nbt.CompoundTag();p.writeToNBT(saved,h.getLevel().registryAccess());
                p.readFromNBT(saved,h.getLevel().registryAccess());
                h.assertTrue(p.getReturnInventory().getAmount(0)==993,"Refund survives NBT reload");
                sink.capacity=Long.MAX_VALUE;
                h.getLevel().setBlock(p.adjacentPort().target(),Blocks.AIR.defaultBlockState(),3);
                h.runAfterDelay(3,()->{h.assertTrue(p.getReturnInventory().isEmpty()&&sink.count==993,"Persisted refund returns exactly when room reopens");h.succeed();});
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=160)
    public static void sameNetworkOutputSuppressedAndOfflineWrapperStops(GameTestHelper h) {
        var p=setup(h,2,true);
        h.setBlock(POS.above(),AEBlocks.INTERFACE.block());
        PartHelper.setPart(h.getLevel(),h.absolutePos(POS.above().west()),null,null,
                AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
        var receiver=new Receiver();RECEIVERS.put(p.adjacentPort().target(),receiver);
        h.runAtTickTime(80,()->{
            if(!installed()){h.succeed();return;}
            var target=(appeng.api.networking.IInWorldGridNodeHost)h.getBlockEntity(POS.above());
            h.assertTrue(target.getGridNode(Direction.DOWN).getGrid()==p.timeLogic().grid(),"Fixture connects target through a separate cable path");
            var sink=mount(p);sink.count=1000;
            h.runAfterDelay(3,()->{
                h.assertTrue(receiver.stored==0&&sink.count==1000,"No FE output to an AE node on the same network");
                var cap=cap(h,Direction.UP);p.setInfinityMode(true);
                h.setBlock(1,3,2,Blocks.AIR);
                h.runAfterDelay(12,()->{
                    h.assertTrue(!p.getMainNode().isActive()&&cap.receiveEnergy(1,false)==0&&cap.extractEnergy(1,false)==0,"Offline cached capability cannot transfer");
                    long before=sink.calls;
                    h.runAfterDelay(10,()->{h.assertTrue(sink.calls==before,"Offline infinity generates no FE");h.succeed();});
                });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=160)
    public static void timeAndBlockFormsDoNotGainFE(GameTestHelper h) {
        var p=setup(h,0,true);
        h.setBlock(5,3,2,TimeTechInterfaceRegistration.SURPASS_BLOCK.get());
        h.runAtTickTime(80,()->{
            h.assertTrue(cap(h,Direction.UP)==null&&!p.fluxAccess().supported(),"Time part has no FE accessor");
            h.assertTrue(h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK,h.absolutePos(new BlockPos(5,3,2)),Direction.UP)==null,"Surpass block has no new FE capability");
            h.succeed();
        });
    }

    @GameTest(template="empty",timeoutTicks=160)
    public static void activeOutputOneSharedBudgetAcrossEmptyReturnSlots(GameTestHelper h) {
        var p=setup(h,1,false);var receiver=receiver(h,p);
        receiver.onReceive=()->receiver.stored=0;
        h.runAtTickTime(80,()->{
            if(!installed()){h.succeed();return;}
            var sink=mount(p);sink.count=Long.MAX_VALUE;
            final long[] delivered={0};
            var byTick=new HashMap<Long,Long>();
            receiver.onReceive=()->{delivered[0]+=receiver.stored;byTick.merge(h.getLevel().getGameTime(),(long)receiver.stored,Long::sum);receiver.stored=0;};
            h.runAfterDelay(3,()->{
                long expected=Math.min(Integer.MAX_VALUE,com.glodblock.github.appflux.config.AFConfig.getFluxAccessorIO());
                h.assertTrue(!byTick.isEmpty()&&byTick.values().stream().allMatch(n->n==expected)
                        &&sink.count==Long.MAX_VALUE-delivered[0],"One per-world-tick budget even when receiver stays empty and all nine refund slots are available");
                p.fluxAccess().tick();long before=delivered[0];p.fluxAccess().tick();
                h.assertTrue(delivered[0]==before,"Repeated same tick calls cannot deliver again");h.succeed();
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=180)
    public static void infinityLongSaturationAndLostThreshold(GameTestHelper h) {
        var p=setup(h,2,false);p.setInfinityMode(true);
        h.runAtTickTime(80,()->{
            if(!installed()){h.succeed();return;}
            var sink=mount(p);sink.count=37;
            long threshold=TimeInfinityOreProduction.TIME_THRESHOLD_MB;
            network(p).insert(TimeKey.INSTANCE,threshold+1,Actionable.MODULATE,p.timeLogic().source());
            h.runAfterDelay(12,()->{
                h.assertTrue(sink.count==Long.MAX_VALUE&&sink.maxRequest==Long.MAX_VALUE,"Nonempty network saturates exact long capacity without overflow");
                h.assertTrue(cap(h,Direction.UP).getEnergyStored()==Integer.MAX_VALUE,"Native FE display saturates int without corrupting long inventory");
                network(p).extract(TimeKey.INSTANCE,1,Actionable.MODULATE,p.timeLogic().source());
                sink.count=0;long calls=sink.calls;
                h.runAfterDelay(12,()->{
                    h.assertTrue(sink.count==0&&sink.calls==calls,"Dropping back to exact threshold stops generation immediately");
                    drive(h).getInternalInventory().setItemDirect(0,ModItem.CREATIVE_TIME_CELL.toStack());
                    drive(h).getInternalInventory().setItemDirect(1,new ItemStack(com.glodblock.github.appflux.common.AFSingletons.FE_CELL_1k));
                    sink.capacity=0;
                    h.runAfterDelay(12,()->{
                        var cell=(com.glodblock.github.appflux.common.me.cell.FluxCellInventory)
                                appeng.api.storage.StorageCells.getCellInventory(drive(h).getInternalInventory().getStackInSlot(1),null);
                        h.assertTrue(cell.getStoredEnergy()==cell.getMaxEnergy()&&cell.getStoredEnergy()>0,"Creative time qualifies and actual AppFlux disk fills only to finite capacity");
                        h.assertTrue(p.getReturnInventory().isEmpty(),"No rejected generated FE enters return inventory");h.succeed();
                    });
                });
            });
        });
    }
}
