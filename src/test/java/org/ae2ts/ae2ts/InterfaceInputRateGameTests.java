package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.helpers.externalstorage.GenericStackInv;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.items.IItemHandler;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.vector.*;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
@EventBusSubscriber(modid=Ae2ts.MOD_ID,bus=EventBusSubscriber.Bus.MOD)
public final class InterfaceInputRateGameTests {
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT);
    private static final Map<Level,Map<BlockPos,IItemHandler>> ITEMS=new WeakHashMap<>();
    private static final Map<Level,Map<BlockPos,GenericStackInv>> GENERIC=new WeakHashMap<>();
    @SubscribeEvent public static void caps(RegisterCapabilitiesEvent event){
        event.registerBlock(Capabilities.ItemHandler.BLOCK,(l,p,s,b,d)->d==Direction.UP?ITEMS.getOrDefault(l,Map.of()).get(p):null,Blocks.STONE);
        event.registerBlock(appeng.api.AECapabilities.GENERIC_INTERNAL_INV,(l,p,s,b,d)->d==Direction.UP?GENERIC.getOrDefault(l,Map.of()).get(p):null,Blocks.STONE);
    }
    private static long returns(TimeTechInterfaceBlockEntity host){long n=0;for(int i=0;i<9;i++)n+=host.getReturnInventory().getAmount(i);return n;}
    private static final class BulkItems implements IItemHandler {
        long balance=12_000_000_000L; int perCall=Integer.MAX_VALUE;
        public int getSlots(){return 2;}
        public ItemStack getStackInSlot(int slot){return new ItemStack(Items.IRON_INGOT,(int)Math.min(balance,Integer.MAX_VALUE));}
        public ItemStack insertItem(int slot,ItemStack stack,boolean sim){return stack;}
        public ItemStack extractItem(int slot,int request,boolean sim){int n=(int)Math.min(balance,Math.min(request,perCall));if(!sim)balance-=n;return n==0?ItemStack.EMPTY:new ItemStack(Items.IRON_INGOT,n);}
        public int getSlotLimit(int slot){return Integer.MAX_VALUE;}
        public boolean isItemValid(int slot,ItemStack stack){return false;}
    }
    private static VectorConnections.Port items(GameTestHelper h,BlockPos pos,BulkItems source){
        h.setBlock(pos,Blocks.STONE);ITEMS.computeIfAbsent(h.getLevel(),l->new HashMap<>()).put(h.absolutePos(pos),source);h.getLevel().invalidateCapabilities(h.absolutePos(pos));
        return new VectorConnections.Port(1,Direction.UP,h.absolutePos(pos),Direction.UP);
    }
    @GameTest(template="empty",timeoutTicks=130) public static void timeSharedInputRate(GameTestHelper h){rate(h,0,1_048_576L);}
    @GameTest(template="empty",timeoutTicks=130) public static void catchupSharedInputRate(GameTestHelper h){rate(h,1,10_000_000L);}
    private static void rate(GameTestHelper h,int tier,long limit){
        var host=VectorEnergyGameTests.host(h,tier);var a=new BulkItems();var b=new BulkItems();
        var first=items(h,new BlockPos(3,1,1),a);var second=items(h,new BlockPos(4,1,4),b);
        h.runAtTickTime(8,()->{
            long before=a.balance+b.balance;
            VectorTransfer.pull(host,first,0,VectorResourceMode.ITEMS);VectorTransfer.pull(host,second,0,VectorResourceMode.ITEMS);
            VectorTransfer.pull(host,first,1,VectorResourceMode.ITEMS);
            h.assertTrue(returns(host)==limit&&before-a.balance-b.balance==limit,"Shared input budget applies across endpoints and repeated calls: "+returns(host));
            host.getReturnInventory().clear();
            h.runAfterDelay(1,()->{
                VectorTransfer.pull(host,second,1,VectorResourceMode.ITEMS);
                h.assertTrue(returns(host)==limit&&before-a.balance-b.balance==2*limit,"Next real tick resets budget exactly");h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=100) public static void surpassInputsBeyondIntWithoutOverflow(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,2);var source=new GenericStackInv(null,1){@Override public long getMaxAmount(AEKey key){return Long.MAX_VALUE;}};
        source.setStack(0,new GenericStack(IRON,Long.MAX_VALUE));var pos=new BlockPos(3,1,1);h.setBlock(pos,Blocks.STONE);
        GENERIC.computeIfAbsent(h.getLevel(),l->new HashMap<>()).put(h.absolutePos(pos),source);h.getLevel().invalidateCapabilities(h.absolutePos(pos));
        var port=new VectorConnections.Port(1,Direction.UP,h.absolutePos(pos),Direction.UP);
        h.runAtTickTime(8,()->{
            long capacity=9L*Integer.MAX_VALUE;VectorTransfer.pull(host,port,0,VectorResourceMode.ITEMS);
            h.assertTrue(host.keyTransfers().inputLimit(host)==Long.MAX_VALUE&&returns(host)==capacity,"Surpass uses long limit; generic native long extraction fills all nine real slots: "+returns(host));
            h.assertTrue(source.getAmount(0)==Long.MAX_VALUE-capacity,"Long extraction conserves exact source balance without overflow");
            VectorTransfer.pull(host,port,1,VectorResourceMode.ITEMS);h.assertTrue(returns(host)==capacity,"Full returns prevent further extraction");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100) public static void partialSourceAndFullDestinationDoNotConsumeUnusedBudget(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);var source=new BulkItems();source.perCall=13;
        var port=items(h,new BlockPos(3,1,1),source);
        h.runAtTickTime(8,()->{
            VectorTransfer.pull(host,port,0,VectorResourceMode.ITEMS);
            h.assertTrue(returns(host)==26&&host.keyTransfers().inputRemaining(host)==1_048_576-26,"Only actual extraction uses shared budget");
            for(int i=0;i<9;i++)host.getReturnInventory().setStack(i,new GenericStack(IRON,Integer.MAX_VALUE));
            long remaining=host.keyTransfers().inputRemaining(host),balance=source.balance;
            VectorTransfer.pull(host,port,1,VectorResourceMode.ITEMS);
            h.assertTrue(host.keyTransfers().inputRemaining(host)==remaining&&source.balance==balance,"Full buffer charges no budget and takes no source resources");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100) public static void realWorldTickerUsesExactInputLimit(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);var source=new BulkItems();var pos=new BlockPos(3,1,1);items(h,pos,source);
        int port=VectorEnergyGameTests.link(h,host,pos,false);host.vectorConnections().cyclePortMode(port,false);
        h.runAtTickTime(8,()->{
            host.vectorConnections().cyclePortMode(port,false);host.vectorConnections().cyclePortMode(port,false);
            h.runAfterDelay(1,()->{h.assertTrue(returns(host)==1_048_576L,"Actual offline block ticker extracts exact one-tick allowance");h.succeed();});
        });
    }
    @GameTest(template="empty",timeoutTicks=100) public static void mixedGenericResourcesShareBudgetAndTimeKeepsOriginalRule(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);var water=AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER);
        var source=new GenericStackInv(null,2){@Override public long getMaxAmount(AEKey key){return Long.MAX_VALUE;}};
        source.setStack(0,new GenericStack(IRON,800_000));source.setStack(1,new GenericStack(water,800_000));
        var pos=new BlockPos(3,1,1);h.setBlock(pos,Blocks.STONE);GENERIC.computeIfAbsent(h.getLevel(),l->new HashMap<>()).put(h.absolutePos(pos),source);
        h.getLevel().invalidateCapabilities(h.absolutePos(pos));var port=new VectorConnections.Port(1,Direction.UP,h.absolutePos(pos),Direction.UP);
        h.runAtTickTime(8,()->{
            VectorTransfer.pull(host,port,0,VectorResourceMode.ITEMS);
            h.assertTrue(returns(host)==1_048_576&&source.getAmount(0)==0&&source.getAmount(1)==551_424,"Items and fluid share exact per-interface budget in native internal units");
            var time=new org.ae2ts.ae2ts.substance.TimeStorage(1234,()->{});time.insert(1234,Actionable.MODULATE);
            VectorTransfer.pullTime(time,host.getReturnInventory());
            h.assertTrue(time.amount()==0&&host.keyTransfers().inputRemaining(host)==0&&returns(host)==1_049_810,"Dedicated time transfer does not consume or reset non-time input budget");h.succeed();
        });
    }
}
