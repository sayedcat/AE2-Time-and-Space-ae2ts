package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEParts;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.RelativeSide;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.component.config.DataType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.vector.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class InterfaceKeyGameTests {
    @GameTest(template="empty",timeoutTicks=150) public static void chemicalInputSharesActualItemBudget(GameTestHelper h){
        if(!present(h))return;
        var host=VectorEnergyGameTests.host(h,0);var key=hydrogen();var pos=new BlockPos(4,1,4);
        h.setBlock(pos,MekanismBlocks.ULTIMATE_CHEMICAL_TANK.get());var tank=(TileEntityChemicalTank)h.getBlockEntity(pos);
        tank.getConfig().getConfig(TransmissionType.CHEMICAL).setEjecting(false);setMode(h,tank,DataType.INPUT_OUTPUT);
        tank.getChemicalTank().setStack(key.withAmount(2_000_000));
        h.runAtTickTime(8,()->{
            var iron=AEItemKey.of(net.minecraft.world.item.Items.IRON_INGOT);
            host.keyTransfers().receiveInput(host,iron,Integer.MAX_VALUE-48_576L,n->n);
            VectorTransfer.pull(host,port(h,pos),0,VectorResourceMode.ITEMS);
            h.assertTrue(tank.getChemicalTank().getStored()==1_951_424&&host.keyTransfers().inputRemaining(host)==0,"Native chemical adapter shares remaining 48576 units with item input: "+tank.getChemicalTank().getStored());
            h.runAfterDelay(1,()->{
                VectorTransfer.pull(host,port(h,pos),1,VectorResourceMode.ITEMS);
                h.assertTrue(tank.getChemicalTank().isEmpty() && host.getReturnInventory().getAmount(1)==2_000_000
                        && host.keyTransfers().inputRemaining(host)==Integer.MAX_VALUE-1_951_424L,
                        "Next allowance drains the remaining chemicals and charges only the actual amount");h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=130) public static void timeOfflineUnconfiguredChemicalReturns(GameTestHelper h) { if(present(h)) offlineReturns(h,0); }
    @GameTest(template="empty",timeoutTicks=130) public static void catchupOfflineUnconfiguredChemicalReturns(GameTestHelper h) { if(present(h)) offlineReturns(h,1); }
    @GameTest(template="empty",timeoutTicks=130) public static void surpassOfflineUnconfiguredChemicalReturns(GameTestHelper h) { if(present(h)) offlineReturns(h,2); }
    private static void offlineReturns(GameTestHelper h,int tier) {
        var host=VectorEnergyGameTests.host(h,tier);var key=hydrogen();var pos=new BlockPos(4,1,4);
        var tank=tank(h,pos,DataType.INPUT);var capacity=tank.getChemicalTank().getCapacity();
        tank.getChemicalTank().setStack(key.withAmount(capacity-23));
        host.getReturnInventory().setStack(8,new GenericStack(key,1234));
        int output=VectorEnergyGameTests.link(h,host,pos,true);
        host.vectorConnections().cyclePortMode(output,true);
        h.runAtTickTime(25,()->{
            h.assertTrue(!host.getMainNode().isActive()&&host.getConfig().isEmpty(),"Offline chemicals require no configuration");
            h.assertTrue(tank.getChemicalTank().getStored()==capacity&&host.getReturnInventory().getAmount(8)==1211,"Native MEK receiver partial capacity debits exact chemical amount");
            setMode(h,tank,DataType.NONE);tank.getChemicalTank().setEmpty();
            h.runAfterDelay(15,()->{h.assertTrue(tank.getChemicalTank().isEmpty()&&host.getReturnInventory().getAmount(8)==1211,"Native disabled face retains actual returns");
                setMode(h,tank,DataType.INPUT);
                var saved=host.saveWithFullMetadata(h.getLevel().registryAccess());host.getReturnInventory().clear();host.loadTag(saved,h.getLevel().registryAccess());
                h.runAfterDelay(15,()->{h.assertTrue(tank.getChemicalTank().getStored()==1211&&host.getReturnInventory().isEmpty(),"Full native NBT restores unconfigured chemical returns and cached native face refreshes");
                    host.vectorConnections().disconnect(output);h.succeed();});});
        });
    }
    @GameTest(template="empty", timeoutTicks=260) public static void timeBlockChemicalTransfer(GameTestHelper h) { if (present(h)) transfer(h,0,false); }
    @GameTest(template="empty", timeoutTicks=260) public static void catchupBlockChemicalTransfer(GameTestHelper h) { if (present(h)) transfer(h,1,false); }
    @GameTest(template="empty", timeoutTicks=260) public static void surpassBlockChemicalTransfer(GameTestHelper h) { if (present(h)) transfer(h,2,false); }
    @GameTest(template="empty", timeoutTicks=260) public static void timePartChemicalTransfer(GameTestHelper h) { if (present(h)) transfer(h,0,true); }
    @GameTest(template="empty", timeoutTicks=260) public static void catchupPartChemicalTransfer(GameTestHelper h) { if (present(h)) transfer(h,1,true); }
    @GameTest(template="empty", timeoutTicks=260) public static void surpassPartChemicalTransfer(GameTestHelper h) { if (present(h)) transfer(h,2,true); }
    @GameTest(template="empty", timeoutTicks=180) public static void chemicalSidesAndCachedReplacement(GameTestHelper h) { if (present(h)) sides(h); }
    @GameTest(template="empty", timeoutTicks=240) public static void chemicalInfiniteStockAndRealNetworkReturn(GameTestHelper h) { if (present(h)) network(h); }
    @GameTest(template="empty", timeoutTicks=180) public static void chemicalFiniteNetworkStock(GameTestHelper h) {
        if (!present(h)) return;
        var host=host(h,0,false);var key=hydrogen();
        h.runAtTickTime(80,()->{
            final long[] balance={12000};
            host.timeLogic().grid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Finite chemical stock");}
                public void getAvailableStacks(KeyCounter out){out.add(key,balance[0]);}
                public long extract(AEKey k,long n,Actionable a,IActionSource s){long take=k.equals(key)?Math.min(n,balance[0]):0;if(a==Actionable.MODULATE)balance[0]-=take;return take;}
            }));
            host.getConfig().setStack(0,new GenericStack(key,7000));
            h.runAfterDelay(35,()->{
                h.assertTrue(host.getStorage().getKey(0).equals(key) && host.getStorage().getAmount(0)==7000 && balance[0]==5000,"Finite chemical setting performs actual AE replenishment without excess");
                h.succeed();
            });
        });
    }

    private static boolean present(GameTestHelper h) {
        if (!ModList.get().isLoaded("appmek")) { h.succeed(); return false; }
        return true;
    }
    private static MekanismKey hydrogen() { return MekanismKey.of(MekanismChemicals.HYDROGEN.asStack(1)); }
    private static TimeTechInterfaceHost host(GameTestHelper h,int tier,boolean part) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var pos=new BlockPos(2,1,1);
        if(part) {
            PartHelper.setPart(h.getLevel(),h.absolutePos(pos),null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
            var item=switch(tier) { case 0->TimeTechInterfaceRegistration.TIME_PART.get();case 1->TimeTechInterfaceRegistration.CATCHUP_PART.get();default->TimeTechInterfaceRegistration.SURPASS_PART.get();};
            return PartHelper.setPart(h.getLevel(),h.absolutePos(pos),Direction.UP,null,item);
        }
        h.setBlock(pos,switch(tier){case 0->TimeTechInterfaceRegistration.TIME_BLOCK.get();case 1->TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();default->TimeTechInterfaceRegistration.SURPASS_BLOCK.get();});
        return (TimeTechInterfaceHost)h.getBlockEntity(pos);
    }
    private static TileEntityChemicalTank tank(GameTestHelper h,BlockPos pos,DataType mode) {
        h.setBlock(pos,MekanismBlocks.BASIC_CHEMICAL_TANK.get());
        var tank=(TileEntityChemicalTank)h.getBlockEntity(pos);
        tank.getConfig().getConfig(TransmissionType.CHEMICAL).setEjecting(false);
        setMode(h,tank,mode);
        return tank;
    }
    private static void setMode(GameTestHelper h,TileEntityChemicalTank tank,DataType mode) {
        for(var side:RelativeSide.values()) {
            tank.getConfig().getConfig(TransmissionType.CHEMICAL).setDataType(mode,side);
            tank.getConfig().sideChanged(TransmissionType.CHEMICAL,side);
        }
        h.getLevel().invalidateCapabilities(tank.getBlockPos());
    }
    private static VectorConnections.Port port(GameTestHelper h,BlockPos pos) {
        return new VectorConnections.Port(1,Direction.UP,h.absolutePos(pos),Direction.DOWN);
    }
    private static void transfer(GameTestHelper h,int tier,boolean part) {
        var host=host(h,tier,part);
        var pos=part?new BlockPos(2,2,1):new BlockPos(4,1,1);
        var tank=tank(h,pos,DataType.INPUT_OUTPUT);
        var key=hydrogen();var link=port(h,pos);
        h.runAtTickTime(80,()->{
            h.assertTrue(host.getMainNode().isActive(),"Real powered interface");
            long amount=17001;
            host.getConfig().setStack(0,new GenericStack(key,amount));
            h.assertTrue(host.getConfig().getKey(0).equals(key),"Chemical AEKey accepted as stock configuration");
            host.getStorage().setStack(0,new GenericStack(key,amount));
            VectorTransfer.push(host,link,0,VectorResourceMode.TIME);
            h.assertTrue(tank.getChemicalTank().isEmpty(),"Time-only mode never supplies chemicals");
            VectorTransfer.push(host,link,0,VectorResourceMode.ITEMS);
            h.assertTrue(tank.getChemicalTank().getStored()==amount && host.getStorage().getAmount(0)==0,"Real native tank filled exactly from chemical stock");
            VectorTransfer.pull(host,link,0,VectorResourceMode.REJECT);
            h.assertTrue(tank.getChemicalTank().getStored()==amount,"Reject mode leaves chemicals untouched");
            VectorTransfer.pull(host,link,0,VectorResourceMode.ITEMS);
            h.assertTrue(tank.getChemicalTank().isEmpty() && host.getReturnInventory().getAmount(0)==amount,"Native chemical extracted once into real return buffer");
            VectorTransfer.pull(host,link,1,VectorResourceMode.BOTH);
            h.assertTrue(host.getReturnInventory().getAmount(0)==amount,"No duplicate extraction");
            long limit=tier==2?Long.MAX_VALUE:Integer.MAX_VALUE;
            for(int i=0;i<9;i++) host.getReturnInventory().setStack(i,new GenericStack(key,limit));
            tank.getChemicalTank().setStack(key.withAmount(333));
            VectorTransfer.pull(host,link,2,VectorResourceMode.BOTH);
            h.assertTrue(tank.getChemicalTank().getStored()==333,"Full returns do not consume source chemicals");
            if(host instanceof TimeTechInterfaceBlockEntity block) {
                var data=block.saveWithFullMetadata(h.getLevel().registryAccess());
                var copy=new TimeTechInterfaceBlockEntity(block.getBlockPos(),block.getBlockState());copy.setLevel(h.getLevel());
                try { copy.loadWithComponents(data,h.getLevel().registryAccess());h.assertTrue(copy.getReturnInventory().getAmount(8)==limit && copy.getConfig().getKey(0).equals(key),"Chemical key and full long quantity survive native NBT"); }
                finally { copy.setRemoved(); }
            } else {
                var original=(TimeTechInterfacePart)host;var data=new net.minecraft.nbt.CompoundTag();
                original.writeToNBT(data,h.getLevel().registryAccess());
                original.getReturnInventory().clear();original.readFromNBT(data,h.getLevel().registryAccess());
                h.assertTrue(original.getReturnInventory().getAmount(8)==limit,"Part chemical buffer survives native NBT");
            }
            h.succeed();
        });
    }
    private static void sides(GameTestHelper h) {
        var host=host(h,0,false);var pos=new BlockPos(4,1,1);var tank=tank(h,pos,DataType.NONE);var link=port(h,pos);var key=hydrogen();
        h.runAtTickTime(80,()->{
            host.getStorage().setStack(0,new GenericStack(key,1000));
            VectorTransfer.push(host,link,0,VectorResourceMode.ITEMS);
            h.assertTrue(tank.getChemicalTank().isEmpty() && host.getStorage().getAmount(0)==1000,"Disabled face refuses output");
            setMode(h,tank,DataType.INPUT);VectorTransfer.push(host,link,1,VectorResourceMode.ITEMS);
            h.assertTrue(tank.getChemicalTank().getStored()==1000,"Capability invalidation refreshes cached input");
            VectorTransfer.pull(host,link,0,VectorResourceMode.ITEMS);
            h.assertTrue(tank.getChemicalTank().getStored()==1000,"Input-only face forbids extraction");
            setMode(h,tank,DataType.OUTPUT);VectorTransfer.pull(host,link,1,VectorResourceMode.ITEMS);
            h.assertTrue(tank.getChemicalTank().isEmpty(),"Changed output face permits extraction");
            h.setBlock(pos,Blocks.STONE);host.getStorage().setStack(0,new GenericStack(key,2000));
            VectorTransfer.push(host,link,2,VectorResourceMode.ITEMS);
            h.assertTrue(host.getStorage().getAmount(0)==2000,"Removed tank does not use stale capability");
            var replacement=tank(h,pos,DataType.INPUT_OUTPUT);replacement.getChemicalTank().setStack(key.withAmount(replacement.getChemicalTank().getCapacity()-17));
            VectorTransfer.push(host,link,3,VectorResourceMode.ITEMS);
            h.assertTrue(host.getStorage().getAmount(0)==1983 && replacement.getChemicalTank().getStored()==replacement.getChemicalTank().getCapacity(),"Replacement and partial capacity preserve all chemical units");
            h.succeed();
        });
    }
    private static void network(GameTestHelper h) {
        var host=(TimeTechInterfaceBlockEntity)host(h,2,false);var pos=new BlockPos(4,1,1);var tank=tank(h,pos,DataType.INPUT_OUTPUT);var key=hydrogen();
        h.runAtTickTime(80,()->{
            var counts=new KeyCounter();counts.add(key,60000);
            host.timeLogic().grid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Real chemical balance");}
                public void getAvailableStacks(KeyCounter out){out.addAll(counts);}
                public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)counts.add(k,n);return n;}
                public long extract(AEKey k,long n,Actionable a,IActionSource s){long take=Math.min(n,counts.get(k));if(a==Actionable.MODULATE)counts.remove(k,take);return take;}
            }));
            host.getConfig().setStack(0,new GenericStack(key,1));host.timeLogic().setUnlimited(0,true);
            var links=host.vectorConnections();int number=links.reserve(Direction.EAST);links.connect(number,h.absolutePos(pos),Direction.DOWN);
            links.cycleMode(false); // BOTH -> REJECT
            links.cycleMode(true);links.cycleMode(true);links.cycleMode(true); // BOTH -> REJECT -> TIME -> ITEMS
            h.runAfterDelay(15,()->{
                h.assertTrue(tank.getChemicalTank().getStored()==60000 && counts.get(key)==0,"Real world vector ticker draws actual network chemicals in unlimited mode");
                links.cycleMode(true);links.cycleMode(true); // ITEMS -> BOTH -> REJECT
                links.cycleMode(false);links.cycleMode(false); // REJECT -> TIME -> ITEMS
                host.getConfig().setStack(0,null);
                h.runAfterDelay(15,()->{
                    h.assertTrue(tank.getChemicalTank().isEmpty() && counts.get(key)==60000 && host.getReturnInventory().isEmpty(),"Real world ticker returns exact chemical quantity to network");
                    h.succeed();
                });
            });
        });
    }
}
