package org.ae2ts.ae2ts;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.vector.*;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
@EventBusSubscriber(modid=Ae2ts.MOD_ID,bus=EventBusSubscriber.Bus.MOD)
public final class VectorEnergyGameTests {
    private static final Map<Level,Map<BlockPos,Store>> STORES=new WeakHashMap<>();
    public static final class Store implements IEnergyStorage {
        public int amount,capacity=Integer.MAX_VALUE,perCall=Integer.MAX_VALUE;
        public boolean input=true,output=true; public Direction face;
        public int receiveEnergy(int n,boolean sim){int accepted=input?Math.min(n,Math.min(capacity-amount,perCall)):0;if(!sim)amount+=accepted;return accepted;}
        public int extractEnergy(int n,boolean sim){int accepted=output?Math.min(n,Math.min(amount,perCall)):0;if(!sim)amount-=accepted;return accepted;}
        public int getEnergyStored(){return amount;}public int getMaxEnergyStored(){return capacity;}
        public boolean canReceive(){return input;}public boolean canExtract(){return output;}
    }
    @SubscribeEvent public static void caps(RegisterCapabilitiesEvent event){
        event.registerBlock(Capabilities.EnergyStorage.BLOCK,(level,pos,state,be,side)->{
            var storage=STORES.getOrDefault(level,Map.of()).get(pos);
            return storage!=null && storage.face==side?storage:null;
        },Blocks.BARREL);
    }
    public static Store store(GameTestHelper h,BlockPos pos,int amount){
        h.setBlock(pos,Blocks.BARREL);var store=new Store();store.amount=amount;store.face=Direction.UP;
        STORES.computeIfAbsent(h.getLevel(),k->new HashMap<>()).put(h.absolutePos(pos),store);
        h.getLevel().invalidateCapabilities(h.absolutePos(pos));return store;
    }
    public static TimeTechInterfaceBlockEntity host(GameTestHelper h,int tier){
        h.setBlock(1,1,1,switch(tier){case 0->TimeTechInterfaceRegistration.TIME_BLOCK.get();case 1->TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();default->TimeTechInterfaceRegistration.SURPASS_BLOCK.get();});
        return (TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(1,1,1));
    }
    public static int link(GameTestHelper h,TimeTechInterfaceBlockEntity host,BlockPos pos,boolean output){
        var links=host.vectorConnections();int n=links.reserve(Direction.UP);links.connect(n,h.absolutePos(pos),Direction.UP);
        if(output){links.cyclePortMode(n,false);links.cyclePortItems(n);}
        return n;
    }
    @GameTest(template="empty",timeoutTicks=150) public static void timeOfflineEnergy(GameTestHelper h){flow(h,0);}
    @GameTest(template="empty",timeoutTicks=150) public static void catchupOfflineEnergy(GameTestHelper h){flow(h,1);}
    @GameTest(template="empty",timeoutTicks=150) public static void surpassOfflineEnergy(GameTestHelper h){flow(h,2);}
    private static void flow(GameTestHelper h,int tier){
        var host=host(h,tier);var a=new BlockPos(3,1,1);var b=new BlockPos(4,1,4);
        var source=store(h,a,100000);source.perCall=137;var receiver=store(h,b,0);receiver.capacity=700;
        link(h,host,a,false);int output=link(h,host,b,true);
        h.runAtTickTime(8,()->{
            h.assertTrue(!host.getMainNode().isActive() && receiver.amount==700 && source.amount==99300,"Every real tick transfers source FE directly, respecting receiver capacity: source="+source.amount+" receiver="+receiver.amount+" online="+host.getMainNode().isActive());
            h.assertTrue(host.getStorage().isEmpty()&&host.getReturnInventory().isEmpty(),"No interface energy buffer or network stock");
            host.vectorConnections().disconnect(output);receiver.amount=0;
            h.runAfterDelay(5,()->{h.assertTrue(receiver.amount==0&&source.amount==99300,"Disconnect immediately stops energy transfer");h.succeed();});
        });
    }
    @GameTest(template="empty",timeoutTicks=190) public static void energyOnlineStopAndFaceReplacement(GameTestHelper h){
        var host=host(h,2);var a=new BlockPos(3,1,1);var b=new BlockPos(4,1,4);
        var source=store(h,a,10000);source.perCall=11;var receiver=store(h,b,0);receiver.face=Direction.DOWN;
        link(h,host,a,false);link(h,host,b,true);
        h.runAtTickTime(10,()->{
            h.assertTrue(receiver.amount==0&&source.amount==10000,"Selected receiver face enforced: source="+source.amount+" receiver="+receiver.amount);
            receiver.face=Direction.UP;h.getLevel().invalidateCapabilities(h.absolutePos(b));
            h.runAfterDelay(4,()->{
                h.assertTrue(receiver.amount>0&&source.amount+receiver.amount==10000,"Capability face update refreshes without loss");
                h.setBlock(0,1,1,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
                h.runAfterDelay(35,()->{
                    h.assertTrue(host.getMainNode().isActive(),"Interface became online");int before=receiver.amount;
                    h.runAfterDelay(4,()->{
                        h.assertTrue(receiver.amount==before,"Online bridge performs no energy movement");
                        h.setBlock(0,1,1,Blocks.AIR);
                        h.runAfterDelay(45,()->{
                            h.assertTrue(!host.getMainNode().isActive()&&receiver.amount>before,"Offline resumes direct energy");
                            h.setBlock(b,Blocks.STONE);int left=source.amount;
                            h.runAfterDelay(4,()->{h.assertTrue(source.amount==left,"Replaced target does not use stale receiver");h.succeed();});
                        });
                    });
                });
            });
        });
    }
    @GameTest(template="empty") public static void energyLongLimitAndActualTransferConservation(GameTestHelper h){
        final long[] balances={Long.MAX_VALUE,0};
        VectorEnergyBridge.Endpoint source=new VectorEnergyBridge.Endpoint(){
            public long extract(long n,boolean sim){long v=Math.min(n,balances[0]);if(!sim)balances[0]-=v;return v;}
            public long receive(long n,boolean sim){long v=Math.min(n,Long.MAX_VALUE-balances[0]);if(!sim)balances[0]+=v;return v;}
        };
        VectorEnergyBridge.Endpoint target=new VectorEnergyBridge.Endpoint(){
            public long extract(long n,boolean sim){return 0;}
            public long receive(long n,boolean sim){long v=Math.min(n,Long.MAX_VALUE-balances[1]);if(!sim)balances[1]+=v;return v;}
        };
        h.assertTrue(VectorEnergyBridge.transfer(source,target,VectorEnergyBridge.LIMIT)==Long.MAX_VALUE&&balances[0]==0&&balances[1]==Long.MAX_VALUE,"Exact long maximum moves in one operation without overflow");
        balances[0]=1000;balances[1]=0;
        var shortReceiver=new VectorEnergyBridge.Endpoint(){
            public long extract(long n,boolean sim){return 0;}
            public long receive(long n,boolean sim){long v=sim?n:Math.min(37,n);if(!sim)balances[1]+=v;return v;}
        };
        h.assertTrue(VectorEnergyBridge.transfer(source,shortReceiver,1000)==37&&balances[0]==963&&balances[1]==37,"Actual receiver short acceptance refunds source directly");
        h.succeed();
    }
}
