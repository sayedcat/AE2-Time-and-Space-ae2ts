package org.ae2ts.ae2ts;

import appeng.api.config.*;
import appeng.api.inventories.ISegmentedInventory;
import appeng.api.networking.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.*;
import appeng.core.definitions.*;
import appeng.blockentity.storage.IOPortBlockEntity;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.io.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class SpacetimeIOPortGameTests {
    private static SpacetimeIOPortBlockEntity port(GameTestHelper h,BlockPos local){
        h.setBlock(local,SpacetimeIOPortRegistration.BLOCK.get());return (SpacetimeIOPortBlockEntity)h.getBlockEntity(local);
    }
    @GameTest(template="empty",batch="ioUpgrades")
    public static void fourCardsNativeMenuPersistenceAndDrops(GameTestHelper h){
        var be=port(h,new BlockPos(1,2,1));var u=be.getUpgrades();
        h.assertTrue(u.size()==4&&u.getUpgradableItem()==SpacetimeIOPortRegistration.ITEM.get(),"Actual machine inventory has four slots and own upgrade registry");
        for(int i=0;i<4;i++)h.assertTrue(u.addItems(AEItems.SPEED_CARD.stack()).isEmpty(),"Each real acceleration card installs");
        h.assertTrue(!u.addItems(AEItems.SPEED_CARD.stack()).isEmpty()&&u.getInstalledUpgrades(AEItems.SPEED_CARD)==4,"Fifth card rejected without overwriting");
        var cells=be.getSubInventory(ISegmentedInventory.CELLS);cells.setItemDirect(0,AEItems.ITEM_CELL_1K.stack());cells.setItemDirect(11,AEItems.FLUID_CELL_1K.stack());
        var tag=be.saveWithoutMetadata(h.getLevel().registryAccess());var restored=new SpacetimeIOPortBlockEntity(be.getBlockPos(),be.getBlockState());restored.loadWithComponents(tag,h.getLevel().registryAccess());
        h.assertTrue(restored.getUpgrades().getInstalledUpgrades(AEItems.SPEED_CARD)==4&&restored.getInternalInventory().getStackInSlot(11).is(AEItems.FLUID_CELL_1K.asItem()),"Four cards and input/output cells survive real NBT");
        var player=GameTestPlayers.create(h);player.setPos(be.getBlockPos().getCenter());
        try{
            h.getLevel().getBlockState(be.getBlockPos()).useWithoutItem(h.getLevel(),player,new net.minecraft.world.phys.BlockHitResult(be.getBlockPos().getCenter(),Direction.NORTH,be.getBlockPos(),false));
            h.assertTrue(player.containerMenu instanceof SpacetimeIOPortMenu,"Actual right click opens registered custom menu");
            var menu=(SpacetimeIOPortMenu)player.containerMenu;
            h.assertTrue(menu.getSlots(appeng.menu.SlotSemantics.UPGRADE).size()==4,"Menu exposes all four upgrade slots");
            var drops=new ArrayList<ItemStack>();be.addAdditionalDrops(h.getLevel(),be.getBlockPos(),drops);
            h.assertTrue(drops.stream().filter(s->s.is(AEItems.SPEED_CARD.asItem())).mapToInt(ItemStack::getCount).sum()==4,"All four acceleration cards included in native break drops");
            h.assertTrue(drops.stream().filter(s->s.is(AEItems.ITEM_CELL_1K.asItem())||s.is(AEItems.FLUID_CELL_1K.asItem())).mapToInt(ItemStack::getCount).sum()==2,"Both cell banks included in native drops");
            be.clearContent();h.assertTrue(be.getInternalInventory().isEmpty()&&be.getUpgrades().isEmpty(),"Native removal clears all content without duplicate drops");
        }finally{player.discard();}
        var vanilla=new IOPortBlockEntity(appeng.core.definitions.AEBlockEntities.IO_PORT.get(),be.getBlockPos(),AEBlocks.IO_PORT.block().defaultBlockState());
        h.assertTrue(vanilla.getUpgrades().size()==3,"Original AE IO port still has three slots");h.succeed();
    }
    @GameTest(template="empty",batch="ioChannels",timeoutTicks=220)
    public static void everyFaceTransmitsEightChannelsWithoutConsumingOne(GameTestHelper h){
        var level=h.getLevel();var ports=new ArrayList<SpacetimeIOPortBlockEntity>();var targets=new ArrayList<List<IManagedGridNode>>();
        var origin=h.absolutePos(new BlockPos(0,8,0));
        for(int x=(origin.getX()-16)>>4;x<=(origin.getX()+80)>>4;x++)for(int z=(origin.getZ()-16)>>4;z<=(origin.getZ()+16)>>4;z++){
            level.setChunkForced(x,z,true);level.getChunk(x,z);
        }
        for(int i=0;i<6;i++){
            var o=origin.offset(i*12,0,0);level.getChunkAt(o);var direction=Direction.values()[i];
            level.setBlock(o,SpacetimeIOPortRegistration.BLOCK.get().defaultBlockState(),3);ports.add((SpacetimeIOPortBlockEntity)level.getBlockEntity(o));
            level.setBlock(o.relative(direction),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
            level.setBlock(o.relative(direction,2),AEBlocks.CONTROLLER.block().defaultBlockState(),3);targets.add(new ArrayList<>());
        }
        h.runAtTickTime(25,()->{
            for(int i=0;i<6;i++){
                var be=ports.get(i);var d=Direction.values()[i];var node=be.getMainNode().getNode();
                for(var face:Direction.values())h.assertTrue(GridHelper.getExposedNode(level,be.getBlockPos(),face)==node,"Real node capability is exposed on every face");
                h.assertTrue(node.getMaxChannels()==8&&!node.hasFlag(GridFlags.REQUIRE_CHANNEL)&&!node.hasFlag(GridFlags.DENSE_CAPACITY),"Native eight-channel node consumes none");
                var targetPos=be.getBlockPos().relative(d.getOpposite());
                for(int n=0;n<8;n++){
                    var target=GridHelper.createManagedNode(new Object(),new IGridNodeListener<Object>(){@Override public void onSaveChanges(Object o,IGridNode node){}}).setFlags(GridFlags.REQUIRE_CHANNEL).setIdlePowerUsage(0);
                    target.create(level,targetPos);targets.get(i).add(target);GridHelper.createConnection(node,target.getNode());
                }
            }
        });
        h.runAtTickTime(110,()->{
            for(int i=0;i<6;i++){
                var be=ports.get(i);var node=be.getMainNode().getNode();var side=Direction.values()[i];
                h.assertTrue(targets.get(i).stream().allMatch(IManagedGridNode::isActive),"Eight real consumers remain active through face "+side);
                var connection=node.getInWorldConnections().get(side);
                h.assertTrue(connection!=null&&connection.isInWorld()&&connection.getUsedChannels()==8&&node.getUsedChannels()==8,"Physical face carries all eight channels with no port reservation: "+side);
            }
            var be=ports.getFirst();var pos=be.getBlockPos();var state=be.getBlockState();level.removeBlock(pos,false);
            h.runAfterDelay(6,()->{
                h.assertTrue(!be.getMainNode().isReady()&&targets.getFirst().stream().noneMatch(IManagedGridNode::isActive),"Removing port destroys node and splits downstream grid");
                level.setBlock(pos,state,3);h.runAfterDelay(70,()->{try{
                    var replacement=(SpacetimeIOPortBlockEntity)level.getBlockEntity(pos);
                    h.assertTrue(replacement!=be&&replacement.getMainNode().getNode().getMaxChannels()==8,"Replacement initializes native eight-channel conductor");h.succeed();
                }finally{targets.forEach(list->list.forEach(IManagedGridNode::destroy));}});
            });
        });
    }
    @GameTest(template="empty",batch="ioTransfer",timeoutTicks=150)
    public static void allFiveAccelerationLevelsTransferRealCellsWithConservation(GameTestHelper h){
        var be=port(h,new BlockPos(1,3,1));var level=h.getLevel();var energy=be.getBlockPos().above();level.setBlock(energy,AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var stored=new KeyCounter();var diamond=AEItemKey.of(Items.DIAMOND);
        h.runAtTickTime(75,()->{
            var grid=be.getMainNode().getGrid();h.assertTrue(grid!=null&&be.getMainNode().isActive(),"IO works online without a channel consumer");
            grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("IO transfer test storage");}
                public long insert(AEKey k,long n,Actionable m,appeng.api.networking.security.IActionSource s){if(m==Actionable.MODULATE)stored.add(k,n);return n;}
                public long extract(AEKey k,long n,Actionable m,appeng.api.networking.security.IActionSource s){long a=Math.min(n,stored.get(k));if(m==Actionable.MODULATE)stored.remove(k,a);return a;}
                public void getAvailableStacks(KeyCounter result){result.addAll(stored);}
            }));
            var cells=be.getSubInventory(ISegmentedInventory.CELLS);
            be.getConfigManager().putSetting(Settings.FULLNESS_MODE,FullnessMode.FULL);
            for(int count=0;count<=4;count++){
                be.getUpgrades().clear();for(int n=0;n<count;n++)be.getUpgrades().addItems(AEItems.SPEED_CARD.stack());
                var stack=AEItems.ITEM_CELL_64K.stack();var cell=StorageCells.getCellInventory(stack,null);cell.insert(diamond,20000,Actionable.MODULATE,IActionSource.empty());
                stored.reset();be.getConfigManager().putSetting(Settings.OPERATION_MODE,OperationMode.EMPTY);cells.setItemDirect(0,stack);
                be.tickingRequest(be.getMainNode().getNode(),1);long expected=20000;
                long remaining=StorageCells.getCellInventory(cells.getStackInSlot(0),null).getAvailableStacks().get(diamond);
                h.assertTrue(stored.get(diamond)==expected&&remaining==20000-expected,"Actual native transfer is "+expected+" for "+count+" cards; network="+stored.get(diamond)+", cell="+remaining);
                be.getInternalInventory().clear();
            }
            be.getUpgrades().clear();for(int i=0;i<4;i++)be.getUpgrades().addItems(AEItems.SPEED_CARD.stack());
            var stack=AEItems.ITEM_CELL_64K.stack();var cell=StorageCells.getCellInventory(stack,null);stored.reset();stored.add(diamond,10000);
            be.getConfigManager().putSetting(Settings.OPERATION_MODE,OperationMode.FILL);cells.setItemDirect(0,stack);be.tickingRequest(be.getMainNode().getNode(),1);
            h.assertTrue(StorageCells.getCellInventory(cells.getStackInSlot(0),null).getAvailableStacks().get(diamond)==10000&&stored.get(diamond)==0,"Four-card reverse filling conserves network and cell material");
            be.getInternalInventory().clear();be.getConfigManager().putSetting(Settings.OPERATION_MODE,OperationMode.EMPTY);be.getConfigManager().putSetting(Settings.FULLNESS_MODE,FullnessMode.EMPTY);
            var empty=AEItems.ITEM_CELL_1K.stack();cells.setItemDirect(0,empty);be.tickingRequest(be.getMainNode().getNode(),1);
            h.assertTrue(cells.getStackInSlot(0).isEmpty()&&cells.getStackInSlot(6).is(AEItems.ITEM_CELL_1K.asItem()),"Completed cells move to real output bank");h.succeed();
        });
    }
}
