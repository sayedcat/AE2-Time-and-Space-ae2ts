package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEParts;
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
        event.registerBlock(appeng.api.AECapabilities.GENERIC_INTERNAL_INV,(l,p,s,b,d)->d==Direction.UP||d==Direction.DOWN?GENERIC.getOrDefault(l,Map.of()).get(p):null,Blocks.STONE);
    }
    private static long returns(TimeTechInterfaceHost host){long n=0;for(int i=0;i<9;i++)n=Math.addExact(n,host.getReturnInventory().getAmount(i));return n;}
    private static GenericStackInv generic(GameTestHelper h, BlockPos pos, long amount) {
        var source = new GenericStackInv(null, 2) {
            @Override public long getMaxAmount(AEKey key) { return Long.MAX_VALUE; }
        };
        source.setStack(0, new GenericStack(IRON, amount));
        h.setBlock(pos, Blocks.STONE);
        GENERIC.computeIfAbsent(h.getLevel(), l -> new HashMap<>()).put(h.absolutePos(pos), source);
        h.getLevel().invalidateCapabilities(h.absolutePos(pos));
        return source;
    }
    private static final class Receiver implements MEStorage {
        long received, room = Long.MAX_VALUE;
        @Override public net.minecraft.network.chat.Component getDescription() { return net.minecraft.network.chat.Component.literal("Input test"); }
        @Override public long insert(AEKey key, long amount, Actionable mode, IActionSource src) {
            long accepted = IRON.equals(key) ? Math.min(amount, room) : 0;
            if (mode == Actionable.MODULATE) {
                received = Math.addExact(received, accepted);
                room -= accepted;
            }
            return accepted;
        }
    }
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
    @GameTest(template="empty",timeoutTicks=130) public static void timeSharedInputRate(GameTestHelper h){rate(h,0,Integer.MAX_VALUE);}
    @GameTest(template="empty",timeoutTicks=130) public static void catchupSharedInputRate(GameTestHelper h){rate(h,1,Integer.MAX_VALUE);}
    private static void rate(GameTestHelper h,int tier,long limit){
        var host=VectorEnergyGameTests.host(h,tier);var a=new BulkItems();var b=new BulkItems();
        a.perCall=400_000_000;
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
        var host=VectorEnergyGameTests.host(h,2);var pos=new BlockPos(3,1,1);
        var source=generic(h,pos,Long.MAX_VALUE);
        source.setStack(1,new GenericStack(IRON,37));
        var port=new VectorConnections.Port(1,Direction.UP,h.absolutePos(pos),Direction.UP);
        h.runAtTickTime(8,()->{
            VectorTransfer.pull(host,port,0,VectorResourceMode.ITEMS);
            VectorTransfer.pull(host,port,1,VectorResourceMode.ITEMS);
            var buffer=host.getReturnInventory();
            h.assertTrue(returns(host)==Long.MAX_VALUE && source.getAmount(0)==0 && source.getAmount(1)==37,
                    "One shared long allowance across slots and repeated calls");
            h.assertTrue(buffer.insert(0,IRON,Long.MAX_VALUE,Actionable.MODULATE)==0,"Full slot rejects further inserts");
            var receiver = new Receiver();
            receiver.room=37;
            buffer.returnToNetwork(receiver,IActionSource.empty());
            h.assertTrue(receiver.received==37 && buffer.getAmount(0)==Long.MAX_VALUE-37
                    && buffer.insert(0,IRON,Long.MAX_VALUE,Actionable.SIMULATE)==37,"Partial return and near-full offer conserve the remainder");
            receiver.room=Long.MAX_VALUE-37;
            buffer.returnToNetwork(receiver,IActionSource.empty());
            h.assertTrue(receiver.received==Long.MAX_VALUE && buffer.isEmpty(),"Large return reaches the network without int truncation");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100) public static void partialSourceAndFullDestinationDoNotConsumeUnusedBudget(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);var source=new BulkItems();source.perCall=13;
        var port=items(h,new BlockPos(3,1,1),source);
        h.runAtTickTime(8,()->{
            VectorTransfer.pull(host,port,0,VectorResourceMode.ITEMS);
            h.assertTrue(returns(host)==26&&host.keyTransfers().inputRemaining(host)==Integer.MAX_VALUE-26,"Only actual extraction uses shared budget");
            for(int i=0;i<9;i++)host.getReturnInventory().setStack(i,new GenericStack(IRON,Integer.MAX_VALUE));
            long remaining=host.keyTransfers().inputRemaining(host),balance=source.balance;
            VectorTransfer.pull(host,port,1,VectorResourceMode.ITEMS);
            h.assertTrue(host.keyTransfers().inputRemaining(host)==remaining&&source.balance==balance,"Full buffer charges no budget and takes no source resources");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100) public static void realWorldTickerUsesExactInputLimit(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);var source=new BulkItems();var pos=new BlockPos(3,1,1);items(h,pos,source);
        VectorEnergyGameTests.link(h,host,pos,false);
        long initial=source.balance;
        h.runAtTickTime(9,()->h.assertTrue(source.balance==initial,"No transfer in the first nine active ticks"));
        h.runAtTickTime(10,()->{
            h.assertTrue(returns(host)==Integer.MAX_VALUE && initial-source.balance==Integer.MAX_VALUE,"Default 10t pulls exactly one allowance");
            host.timeLogic().setTransferTenths(false,25);
        });
        h.runAtTickTime(12,()->h.assertTrue(returns(host)==Integer.MAX_VALUE,"2.5t waits for the third tick"));
        h.runAtTickTime(13,()->h.assertTrue(returns(host)==2L*Integer.MAX_VALUE,"First 2.5t round"));
        h.runAtTickTime(15,()->{
            h.assertTrue(returns(host)==3L*Integer.MAX_VALUE,"Second 2.5t round after five ticks");
            host.timeLogic().setTransferTenths(false,5);
        });
        h.runAtTickTime(16,()->{
            h.assertTrue(returns(host)==5L*Integer.MAX_VALUE && initial-source.balance==returns(host),
                    "Two full rounds at 0.5t");
            host.vectorConnections().tick();
            long balance=source.balance;
            host.vectorConnections().tick();
            h.assertTrue(source.balance==balance,"No extra transfers on repeated callback");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=150) public static void timePartInputRate(GameTestHelper h){partRate(h,0);}
    @GameTest(template="empty",timeoutTicks=150) public static void catchupPartInputRate(GameTestHelper h){partRate(h,1);}
    @GameTest(template="empty",timeoutTicks=150) public static void surpassPartInputRate(GameTestHelper h){partRate(h,2);}
    private static void partRate(GameTestHelper h, int tier) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var cable=h.absolutePos(new BlockPos(2,1,1));
        PartHelper.setPart(h.getLevel(),cable,null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
        var item=switch(tier){
            case 0 -> TimeTechInterfaceRegistration.TIME_PART.get();
            case 1 -> TimeTechInterfaceRegistration.CATCHUP_PART.get();
            default -> TimeTechInterfaceRegistration.SURPASS_PART.get();
        };
        var part=PartHelper.setPart(h.getLevel(),cable,Direction.UP,null,item);
        h.runAtTickTime(80,()->{
            h.assertTrue(part.getMainNode().isActive() && part.timeLogic().transferInterval(false)==10,"Online part starts at 10t");
            var receiver=new Receiver();
            part.timeLogic().grid().getStorageService().addGlobalStorageProvider(mounts->mounts.mount(receiver));
            var source=generic(h,new BlockPos(2,2,1),Long.MAX_VALUE);
            part.timeLogic().setTransferTenths(false,tier==2?10:1);
            h.runAfterDelay(1,()->{
                long expected=tier==2?Long.MAX_VALUE:10L*Integer.MAX_VALUE;
                h.assertTrue(receiver.received==expected && source.getAmount(0)==Long.MAX_VALUE-expected && part.getReturnInventory().isEmpty(),
                        "Online part and real grid return every scheduled allowance, received="+receiver.received+" left="+source.getAmount(0));
                if(tier==2) {
                    var buffer=part.getReturnInventory();
                    buffer.setStack(0,new GenericStack(IRON,Long.MAX_VALUE));
                    buffer.setStack(1,new GenericStack(IRON,1));
                    var drops=new ArrayList<ItemStack>();
                    part.addPartDrop(drops,true);
                    buffer.clear();
                    part.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,drops.getFirst().getComponents(),null);
                    h.assertTrue(buffer.getAmount(0)==Long.MAX_VALUE && buffer.getAmount(1)==1,"Part packs amounts beyond the combined long range");
                }
                h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=100) public static void mixedGenericResourcesShareBudgetAndTimeKeepsOriginalRule(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,0);var water=AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER);
        var pos=new BlockPos(3,1,1);var source=generic(h,pos,1_600_000_000);
        source.setStack(1,new GenericStack(water,1_600_000_000));
        var port=new VectorConnections.Port(1,Direction.UP,h.absolutePos(pos),Direction.UP);
        h.runAtTickTime(8,()->{
            VectorTransfer.pull(host,port,0,VectorResourceMode.ITEMS);
            h.assertTrue(returns(host)==Integer.MAX_VALUE&&source.getAmount(0)==0&&source.getAmount(1)==3_200_000_000L-Integer.MAX_VALUE,"Items and fluid share exact per-interface budget in native internal units");
            var time=new org.ae2ts.ae2ts.substance.TimeStorage(1234,()->{});time.insert(1234,Actionable.MODULATE);
            VectorTransfer.pullTime(time,host.getReturnInventory());
            h.assertTrue(time.amount()==0&&host.keyTransfers().inputRemaining(host)==0&&returns(host)==Integer.MAX_VALUE+1234L,"Dedicated time transfer does not consume or reset non-time input budget");h.succeed();
        });
    }
}
