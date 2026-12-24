package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import com.glodblock.github.appflux.common.AFSingletons;
import com.glodblock.github.appflux.common.me.key.FluxKey;
import com.glodblock.github.appflux.common.me.key.type.EnergyType;
import com.glodblock.github.appflux.common.tileentities.TileFluxAccessor;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.vector.VectorEnergyBridge;
import sonar.fluxnetworks.api.FluxCapabilities;
import sonar.fluxnetworks.api.energy.IFNEnergyStorage;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
@EventBusSubscriber(modid=Ae2ts.MOD_ID,bus=EventBusSubscriber.Bus.MOD)
public final class VectorEnergyCompatGameTests {
    @GameTest(template="empty",timeoutTicks=100) public static void storedReturnEnergyExportsWithoutExtractingNewSourceEnergy(GameTestHelper h) {
        var host=VectorEnergyGameTests.host(h,1);var pos=new BlockPos(4,1,4);
        var target=VectorEnergyGameTests.store(h,pos,0);target.capacity=234;
        var fe=FluxKey.of(EnergyType.FE);host.getReturnInventory().setStack(8,new GenericStack(fe,321));
        int output=VectorEnergyGameTests.link(h,host,pos,true);
        host.vectorConnections().cyclePortMode(output,true);
        h.runAtTickTime(25,()->{
            long remaining=0;for(int i=0;i<9;i++)if(fe.equals(host.getReturnInventory().getKey(i)))remaining+=host.getReturnInventory().getAmount(i);
            h.assertTrue(target.amount==234&&remaining==87&&host.getConfig().isEmpty(),"Actual stored FE key can leave unconfigured return buffer through native FE exporter: received="+target.amount+" remaining="+remaining);
            h.succeed();
        });
    }
    private static final Map<Level,Map<BlockPos,LongStore>> STORES=new WeakHashMap<>();
    private static final Map<Level,Map<BlockPos,com.brandon3055.brandonscore.api.power.OPStorage>> OPS=new WeakHashMap<>();
    private static final Map<Level,Map<BlockPos,appeng.helpers.externalstorage.GenericStackInv>> GENERIC=new WeakHashMap<>();
    private static final class LongStore implements IFNEnergyStorage {
        long amount,capacity=Long.MAX_VALUE;
        public long receiveEnergyL(long n,boolean sim){long taken=Math.min(n,capacity-amount);if(!sim)amount+=taken;return taken;}
        public long extractEnergyL(long n,boolean sim){long taken=Math.min(n,amount);if(!sim)amount-=taken;return taken;}
        public long getEnergyStoredL(){return amount;}public long getMaxEnergyStoredL(){return capacity;}
        public boolean canExtract(){return true;}public boolean canReceive(){return true;}
    }
    @SubscribeEvent public static void caps(RegisterCapabilitiesEvent event){event.registerBlock(FluxCapabilities.BLOCK,
            (level,pos,state,be,side)->side==Direction.UP?STORES.getOrDefault(level,Map.of()).get(pos):null,Blocks.BARREL);
        event.registerBlock(com.brandon3055.brandonscore.capability.CapabilityOP.BLOCK,
            (level,pos,state,be,side)->side==Direction.UP?OPS.getOrDefault(level,Map.of()).get(pos):null,Blocks.BARREL);
        event.registerBlock(appeng.api.AECapabilities.GENERIC_INTERNAL_INV,
            (level,pos,state,be,side)->GENERIC.getOrDefault(level,Map.of()).get(pos),Blocks.BARREL);
    }
    @GameTest(template="empty") public static void genericEnergyNeverEntersOfflineReturnBuffer(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);var a=new BlockPos(3,1,1);h.setBlock(a,Blocks.BARREL);
        var inventory=new appeng.helpers.externalstorage.GenericStackInv(null,2);
        var fe=FluxKey.of(EnergyType.FE);var iron=AEItemKey.of(net.minecraft.world.item.Items.IRON_INGOT);
        inventory.setCapacity(fe.getType(),1000);inventory.setCapacity(iron.getType(),1000);
        inventory.setStack(0,new GenericStack(fe,300));inventory.setStack(1,new GenericStack(iron,3));
        GENERIC.computeIfAbsent(h.getLevel(),k->new HashMap<>()).put(h.absolutePos(a),inventory);
        h.getLevel().invalidateCapabilities(h.absolutePos(a));
        int port=VectorEnergyGameTests.link(h,host,a,false);
        org.ae2ts.ae2ts.vector.VectorTransfer.pull(host,host.vectorConnections().get(port),0,org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH);
        long energy=0,items=0;
        for(int i=0;i<host.getReturnInventory().size();i++){var s=host.getReturnInventory().getStack(i);if(s!=null){if(s.what().equals(fe))energy+=s.amount();if(s.what().equals(iron))items+=s.amount();}}
        h.assertTrue(energy==0&&items==3,"Generic FE stays out of offline return buffer while ordinary items still transfer: energy="+energy+" items="+items+" canExtract="+inventory.canExtract());
        long remaining=0;for(int i=0;i<inventory.size();i++)if(fe.equals(inventory.getKey(i)))remaining+=inventory.getAmount(i);
        h.assertTrue(remaining==300,"Generic energy source remains intact");h.succeed();
    }
    private static LongStore store(GameTestHelper h,BlockPos pos,long amount){
        h.setBlock(pos,Blocks.BARREL);var store=new LongStore();store.amount=amount;
        STORES.computeIfAbsent(h.getLevel(),k->new HashMap<>()).put(h.absolutePos(pos),store);h.getLevel().invalidateCapabilities(h.absolutePos(pos));return store;
    }
    @GameTest(template="empty",timeoutTicks=100) public static void longEnergySharedTickBudgetAndNoBridgeBuffer(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,2);var a=new BlockPos(3,1,1);var b=new BlockPos(4,1,1);var c=new BlockPos(4,1,4);
        var first=store(h,a,Long.MAX_VALUE);var second=store(h,b,Long.MAX_VALUE);var receiver=store(h,c,0);
        h.runAtTickTime(10,()->{
            VectorEnergyGameTests.link(h,host,a,false);VectorEnergyGameTests.link(h,host,b,false);VectorEnergyGameTests.link(h,host,c,true);
            // Refill two sources then explicitly call twice in the same real world tick.
            first.amount=Long.MAX_VALUE;second.amount=Long.MAX_VALUE;receiver.amount=0;
            var bridge=new VectorEnergyBridge();bridge.tick(host);bridge.tick(host);
            long sum=(first.amount==0?0:1)+(second.amount==0?0:1);
            h.assertTrue(receiver.amount==Long.MAX_VALUE&&sum==1,"Single interface long maximum is shared across all sources and repeated calls: "+first.amount+" / "+second.amount+" / "+receiver.amount);
            h.assertTrue(host.getStorage().isEmpty()&&host.getReturnInventory().isEmpty(),"No energy enters bridge stock or returns");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100) public static void nativeOpLongEnergy(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);var a=new BlockPos(3,1,1);var b=new BlockPos(4,1,4);
        h.setBlock(a,Blocks.BARREL);h.setBlock(b,Blocks.BARREL);
        var source=new com.brandon3055.brandonscore.api.power.OPStorage(Long.MAX_VALUE,Long.MAX_VALUE,Long.MAX_VALUE);
        var receiver=new com.brandon3055.brandonscore.api.power.OPStorage(Long.MAX_VALUE,Long.MAX_VALUE,Long.MAX_VALUE);
        source.modifyEnergyStored(Long.MAX_VALUE);
        OPS.computeIfAbsent(h.getLevel(),k->new HashMap<>()).put(h.absolutePos(a),source);
        OPS.get(h.getLevel()).put(h.absolutePos(b),receiver);
        h.getLevel().invalidateCapabilities(h.absolutePos(a));h.getLevel().invalidateCapabilities(h.absolutePos(b));
        VectorEnergyGameTests.link(h,host,a,false);VectorEnergyGameTests.link(h,host,b,true);
        h.runAtTickTime(8,()->{h.assertTrue(source.getOPStored()==0&&receiver.getOPStored()==Long.MAX_VALUE,"Native OP long storage transfers exactly at 1 OP per FE");h.succeed();});
    }
    @GameTest(template="empty",timeoutTicks=180) public static void longSourceToRealFluxAccessorNetwork(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);var a=new BlockPos(3,1,1);var b=new BlockPos(4,1,4);
        var source=store(h,a,0);
        h.setBlock(b,AFSingletons.FLUX_ACCESSOR);h.setBlock(5,1,4,AEBlocks.CREATIVE_ENERGY_CELL.block());
        VectorEnergyGameTests.link(h,host,a,false);VectorEnergyGameTests.link(h,host,b,true);
        h.runAtTickTime(80,()->{
            var accessor=(TileFluxAccessor)h.getBlockEntity(b);final long[] received={0};var fe=FluxKey.of(EnergyType.FE);
            accessor.getStorage().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Real accessor FE sink");}
                public long insert(AEKey key,long n,Actionable mode,IActionSource action){long take=key.equals(fe)?Math.min(n,Long.MAX_VALUE-received[0]):0;if(mode==Actionable.MODULATE)received[0]+=take;return take;}
                public void getAvailableStacks(KeyCounter out){out.add(fe,received[0]);}
            }));
            source.amount=Long.MAX_VALUE;
            h.runAfterDelay(2,()->{h.assertTrue(received[0]==Long.MAX_VALUE&&source.amount==0,"Long capability directly inserts exact 9.2E FE into actual Flux Accessor network");h.succeed();});
        });
    }
    @GameTest(template="empty",timeoutTicks=180) public static void nativeWindGeneratorToRealFluxAccessor(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,1);var a=new BlockPos(3,1,1);var b=new BlockPos(4,1,4);
        h.setBlock(a,mekanism.generators.common.registries.GeneratorsBlocks.WIND_GENERATOR.get());
        h.setBlock(b,AFSingletons.FLUX_ACCESSOR);h.setBlock(5,1,4,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var wind=(mekanism.generators.common.tile.TileEntityWindGenerator)h.getBlockEntity(a);
        int input=VectorEnergyGameTests.link(h,host,a,false);VectorEnergyGameTests.link(h,host,b,true);
        // Wind generator output is the native front face, not its top.
        host.vectorConnections().disconnect(input);input=host.vectorConnections().reserve(Direction.UP);
        host.vectorConnections().connect(input,h.absolutePos(a),wind.getDirection());
        h.runAtTickTime(80,()->{
            var accessor=(TileFluxAccessor)h.getBlockEntity(b);final long[] received={0};var fe=FluxKey.of(EnergyType.FE);
            accessor.getStorage().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Wind FE receiver");}
                public long insert(AEKey key,long n,Actionable mode,IActionSource action){if(!key.equals(fe))return 0;if(mode==Actionable.MODULATE)received[0]+=n;return n;}
                public void getAvailableStacks(KeyCounter out){out.add(fe,received[0]);}
            }));
            wind.getEnergyContainer().setEnergy(100000);
            long before=wind.getEnergyContainer().getEnergy();
            var bridge=new VectorEnergyBridge();bridge.tick(host);
            long spent=before-wind.getEnergyContainer().getEnergy();
            double ratio=mekanism.common.util.UnitDisplayUtils.EnergyUnit.FORGE_ENERGY.getConversion();
            h.assertTrue(received[0]>0 && java.math.BigDecimal.valueOf(received[0]).multiply(java.math.BigDecimal.valueOf(ratio)).compareTo(java.math.BigDecimal.valueOf(spent))==0,"Native Mekanism joules exactly match delivered FE at configured conversion");
            h.runAfterDelay(5,()->{h.assertTrue(received[0]>0 && host.getReturnInventory().isEmpty()&&host.getStorage().isEmpty(),"Actual wind generator native energy reaches actual accessor without interface buffer: received="+received[0]+" wind="+wind.getEnergyContainer().getEnergy()+" direction="+wind.getDirection());h.succeed();});
        });
    }
}
