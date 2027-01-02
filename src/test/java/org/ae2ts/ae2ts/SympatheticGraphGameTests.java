package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.api.storage.StorageCells;
import appeng.api.util.AEColor;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.neural.*;
import java.util.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class SympatheticGraphGameTests {
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT),GOLD=AEItemKey.of(Items.GOLD_INGOT);
    private record Fixture(SympatheticBlockEntity unit,DriveBlockEntity drive,BarrelBlockEntity barrel){}
    private static Fixture setup(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,SympatheticRegistration.BLOCK.get());h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        for(int i=0;i<3;i++){var cell=AEItems.ITEM_CELL_4K.stack();var inventory=StorageCells.getCellInventory(cell,null);if(i<2)inventory.insert(IRON,100+i,Actionable.MODULATE,IActionSource.empty());if(i==1)inventory.insert(GOLD,12,Actionable.MODULATE,IActionSource.empty());drive.getInternalInventory().setItemDirect(i,cell);}
        var p=h.absolutePos(new BlockPos(2,1,2));PartHelper.setPart(h.getLevel(),p,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        PartHelper.setPart(h.getLevel(),p,Direction.SOUTH,null,AEParts.STORAGE_BUS.get());
        h.setBlock(2,1,3,Blocks.BARREL);var barrel=(BarrelBlockEntity)h.getBlockEntity(new BlockPos(2,1,3));barrel.setItem(0,new ItemStack(Items.IRON_INGOT,37));
        return new Fixture((SympatheticBlockEntity)h.getBlockEntity(new BlockPos(2,1,1)),drive,barrel);
    }
    private static StorageGraph scan(Fixture f){var scan=new StorageGraphScan(f.unit.node.getGrid());for(int i=0;i<10000;i++)if(scan.step())return scan.result();throw new AssertionError("Scan did not finish");}
    @GameTest(template="empty",batch="shape_small",timeoutTicks=200)
    public static void preferSmallDisk(GameTestHelper h){shape(h,true,false,false,false);}
    @GameTest(template="empty",batch="shape_large",timeoutTicks=200)
    public static void preferLargeDisk(GameTestHelper h){shape(h,false,false,false,false);}
    @GameTest(template="empty",batch="shape_partial",timeoutTicks=200)
    public static void voidUpgradeNeverDestroysOverflow(GameTestHelper h){shape(h,true,true,false,false);}
    @GameTest(template="empty",batch="shape_partition",timeoutTicks=200)
    public static void shapeRespectsFilter(GameTestHelper h){shape(h,true,false,true,false);}
    @GameTest(template="empty",batch="shape_swap",timeoutTicks=200)
    public static void shapeRefusesReplacedCell(GameTestHelper h){shape(h,true,false,false,true);}

    @GameTest(template="empty",batch="shape_repeat",timeoutTicks=210)
    public static void threeDisksConvergeAndDoNotRedistributeUniqueIron(GameTestHelper h){
        var f=setup(h);
        var third=AEItems.ITEM_CELL_256K.stack();
        StorageCells.getCellInventory(third,null).insert(IRON,40,Actionable.MODULATE,IActionSource.empty());
        f.drive.getInternalInventory().setItemDirect(2,third);
        h.runAtTickTime(65,()->{
            var player=GameTestPlayers.create(h);
            player.setPos(f.unit.getBlockPos().getCenter());
            f.unit.getBlockState().useWithoutItem(h.getLevel(),player,
                    new net.minecraft.world.phys.BlockHitResult(f.unit.getBlockPos().getCenter(),Direction.UP,f.unit.getBlockPos(),false));
            var menu=(SympatheticMenu)player.containerMenu;
            h.runAfterDelay(10,()->menu.shape(true));
            h.runAfterDelay(32,()->{
                h.assertTrue(menu.progress()!=null&&menu.progress().transfers()==2,"Both donors consolidated");
                h.assertTrue(f.drive.getCellInventory(1).getAvailableStacks().get(IRON)==241,"Larger existing stack wins equal capacity tie");
                menu.shape(false);
            });
            h.runAfterDelay(52,()->{
                h.assertTrue(menu.progress().outcome()==SympatheticNetwork.Outcome.NO_MATCH,"No eligible duplicates remain");
                h.assertTrue(f.drive.getCellInventory(1).getAvailableStacks().get(IRON)==241&&f.barrel.getItem(0).getCount()==37,
                        "Reversing priority cannot move unique disk stock to an empty disk or touch barrel");
                player.containerMenu=player.inventoryMenu;h.getLevel().getServer().getPlayerList().remove(player);h.succeed();
            });
        });
    }

    private static void shape(GameTestHelper h,boolean smallFirst,boolean partial,boolean filtered,boolean swap){
        var f=setup(h);
        var big=AEItems.ITEM_CELL_256K.stack();
        var small=AEItems.ITEM_CELL_4K.stack();
        var source=IActionSource.empty();
        var largeCell=StorageCells.getCellInventory(big,null);
        var smallCell=StorageCells.getCellInventory(small,null);
        var named=new ItemStack(Items.IRON_INGOT);
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Distinct"));
        var distinct=AEItemKey.of(named);
        largeCell.insert(IRON,40,Actionable.MODULATE,source);
        largeCell.insert(GOLD,12,Actionable.MODULATE,source);
        largeCell.insert(distinct,31,Actionable.MODULATE,source);
        var type=(appeng.api.storage.cells.IBasicCellItem)small.getItem();
        long start=partial?smallCell.insert(IRON,Long.MAX_VALUE,Actionable.SIMULATE,source)-9:4096;
        smallCell.insert(IRON,start,Actionable.MODULATE,source);
        if(partial)type.getUpgrades(small).addItems(AEItems.VOID_CARD.stack());
        if(filtered)type.getConfigInventory(small).setStack(0,new GenericStack(GOLD,1));
        f.drive.getInternalInventory().setItemDirect(0,big);
        f.drive.getInternalInventory().setItemDirect(1,small);
        f.drive.getInternalInventory().setItemDirect(2,AEItems.ITEM_CELL_1K.stack());
        h.runAtTickTime(65,()->{
            var player=GameTestPlayers.create(h);player.setPos(f.unit.getBlockPos().getCenter());
            f.unit.getBlockState().useWithoutItem(h.getLevel(),player,
                    new net.minecraft.world.phys.BlockHitResult(f.unit.getBlockPos().getCenter(),Direction.UP,f.unit.getBlockPos(),false));
            var menu=(SympatheticMenu)player.containerMenu;
            menu.broadcastChanges();
            h.runAfterDelay(8,()->{
                menu.broadcastChanges();
                h.assertTrue(menu.graph().online()&&menu.graph().links().size()>=5,"Real disk graph received");
                if(partial)h.assertTrue(f.drive.getCellInventory(1).insert(IRON,40,Actionable.SIMULATE,source)==40,"Void card advertises all 40");
                menu.shape(smallFirst);
                menu.shape(!smallFirst); // A second request cannot reverse a running job.
                if(swap)f.drive.getInternalInventory().setItemDirect(1,AEItems.ITEM_CELL_4K.stack());
                h.runAfterDelay(14,()->{
                    menu.broadcastChanges();
                    var a=f.drive.getCellInventory(0).getAvailableStacks();
                    var b=f.drive.getCellInventory(1).getAvailableStacks();
                    long moved=filtered||swap?0:partial?9:smallFirst?40:start;
                    long expected=smallFirst?40-moved:40+moved;
                    h.assertTrue(a.get(IRON)==expected&&b.get(IRON)==(swap?0:start+40-expected),"Disk counts "+a.get(IRON)+" / "+b.get(IRON));
                    h.assertTrue(a.get(GOLD)==12&&a.get(distinct)==31&&b.get(GOLD)==0,"Unique and component-sensitive resources stay put");
                    h.assertTrue(f.drive.getCellInventory(2).getAvailableStacks().isEmpty()&&f.barrel.getItem(0).getCount()==37,"Empty disk and external barrel unchanged");
                    var report=menu.progress();
                    h.assertTrue(report!=null&&report.transfers()==(moved>0?1:0),"Accurate movement report "+report);
                    h.assertTrue(report.outcome()==(swap?SympatheticNetwork.Outcome.STALE:partial||filtered?SympatheticNetwork.Outcome.LIMITED:SympatheticNetwork.Outcome.DONE),"Outcome "+report);
                    if(moved>0)h.assertTrue(report.flows().isEmpty()||report.flows().getFirst().amount()==moved,"Animation amount excludes voided overflow");
                    f.drive.getOriginalCellInventory(0).persist();
                    h.assertTrue(StorageCells.getCellInventory(f.drive.getInternalInventory().getStackInSlot(0).copy(),null).getAvailableStacks().get(IRON)==expected,"Saved cell contents survive reload");
                    player.containerMenu=player.inventoryMenu;h.getLevel().getServer().getPlayerList().remove(player);h.succeed();
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void actualThreeDisksAndExternalBarrelSharedResourceAndReadOnly(GameTestHelper h){
        var f=setup(h);h.runAtTickTime(65,()->{
            h.assertTrue(f.unit.online(),"Unit online");var graph=scan(f);
            h.assertTrue(graph.nodes().stream().filter(StorageGraph.Node::storage).count()==4,"Three individual disks including empty disk plus real external barrel");
            h.assertTrue(graph.nodes().stream().filter(n->!n.storage()&&n.icon().equals(IRON)).count()==1,"One shared iron node across real inventories");
            int iron=-1;for(int i=0;i<graph.nodes().size();i++)if(!graph.nodes().get(i).storage()&&graph.nodes().get(i).icon().equals(IRON))iron=i;
            final int ironNode=iron;h.assertTrue(graph.links().stream().filter(e->e.resource()==ironNode).count()==3,"Iron links to both disks and barrel");
            h.assertTrue(graph.links().stream().filter(e->e.resource()==ironNode).mapToLong(StorageGraph.Link::amount).sum()==238,"Exact per-storage iron counts remain238");
            h.assertTrue(f.barrel.getItem(0).getCount()==37&&f.drive.getCellInventory(0).getAvailableStacks().get(IRON)==100,"Scan never modifies actual storage");
            var layout=new StorageGraphLayout();layout.update(graph);var before=new ArrayList<double[]>();for(int i=0;i<graph.nodes().size();i++)before.add(layout.position(i).clone());
            layout.move(iron,30,-20);
            layout.step(iron);
            h.assertTrue(layout.position(iron)[0]==before.get(iron)[0]+30&&layout.position(iron)[1]==before.get(iron)[1]-20,"Held iron stays under pointer");
            for(var e:graph.links())if(e.resource()==ironNode){
                double dx=layout.position(e.storage())[0]-before.get(e.storage())[0];
                h.assertTrue(dx>0&&dx<30,"Every linked source follows gradually, dx="+dx);
            }
            int store=graph.links().stream().filter(e->e.resource()==ironNode).findFirst().orElseThrow().storage();
            for(int i=0;i<240;i++)layout.step(-1);
            h.assertTrue(!layout.moving(),"Motion settles after release");
            var settled=layout.position(iron).clone();
            layout.move(store,-5,11);layout.step(store);
            h.assertTrue(!Arrays.equals(layout.position(iron),settled),"Moving a storage tugs the shared resource too");
            var old=layout.position(iron).clone();layout.update(graph);h.assertTrue(Arrays.equals(old,layout.position(iron)),"Refresh preserves dragged positions");
            var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
            try{var payload=new SympatheticNetwork.Update(1,1,graph.nodes().size(),graph.links().size(),0,0,graph.nodes(),graph.links(),true,false);SympatheticNetwork.Update.CODEC.encode(buffer,payload);h.assertTrue(SympatheticNetwork.Update.CODEC.decode(buffer).equals(payload)&&buffer.readableBytes()==0,"Actual registry wire roundtrip preserves keys, disks and amounts");}finally{buffer.release();}
            f.drive.getInternalInventory().setItemDirect(0,ItemStack.EMPTY);var changed=scan(f);
            h.assertTrue(changed.nodes().stream().filter(StorageGraph.Node::storage).count()==3,"Removed disk leaves map on next scan");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void actualBlockInteractionMenuClosesOnDistanceRemovalAndOfflineClears(GameTestHelper h){
        var f=setup(h);h.runAtTickTime(65,()->{
            var player=GameTestPlayers.create(h);player.setPos(f.unit.getBlockPos().getCenter());
            var hit=new net.minecraft.world.phys.BlockHitResult(f.unit.getBlockPos().getCenter(),Direction.UP,f.unit.getBlockPos(),false);
            f.unit.getBlockState().useWithoutItem(h.getLevel(),player,hit);
            h.assertTrue(player.containerMenu instanceof SympatheticMenu,"Ordinary native block interaction opens menu");var menu=(SympatheticMenu)player.containerMenu;
            h.assertTrue(menu.slots.isEmpty()&&menu.stillValid(player),"Read-only map has no inventory slots");menu.broadcastChanges();
            h.runAfterDelay(12,()->{
                menu.broadcastChanges();h.assertTrue(menu.graph().online()&&!menu.graph().nodes().isEmpty(),"Real menu scans its network");
                f.unit.node.destroy();menu.broadcastChanges();h.assertTrue(menu.graph().nodes().isEmpty()&&!menu.graph().online(),"Offline unit clears old network data");
                player.setPos(f.unit.getBlockPos().getCenter().add(20,0,0));h.assertTrue(!menu.stillValid(player),"Distance invalidates menu");player.setPos(f.unit.getBlockPos().getCenter());
                h.getLevel().removeBlock(f.unit.getBlockPos(),false);h.assertTrue(!menu.stillValid(player),"Broken machine invalidates menu");
                player.containerMenu=player.inventoryMenu;h.getLevel().getServer().getPlayerList().remove(player);h.succeed();
            });
        });
    }
    @GameTest(template="empty")
    public static void malformedEdgesRejectedAndComponentsStaySeparate(GameTestHelper h){
        var nodes=List.of(new StorageGraph.Node("a",AEItemKey.of(Items.CHEST),"A","",true),new StorageGraph.Node("b",AEItemKey.of(Items.BARREL),"B","",true),new StorageGraph.Node("",IRON,"Iron","",false));
        var graph=new StorageGraph(nodes,List.of(new StorageGraph.Link(0,2,1)),true,false);var layout=new StorageGraphLayout();layout.update(graph);var b=layout.position(1).clone();layout.move(0,10,20);
        for(int i=0;i<30;i++)layout.step(0);
        h.assertTrue(Arrays.equals(b,layout.position(1)),"Unconnected empty storage does not move");
        layout.move(0,b[0]-layout.position(0)[0],b[1]-layout.position(0)[1]);layout.step(0);
        h.assertTrue(Arrays.equals(b,layout.position(0)),"Collision cannot move held storage");
        h.assertTrue(Math.hypot(b[0]-layout.position(1)[0],b[1]-layout.position(1)[1])>=100,"Even unrelated nodes move out of the way on contact");
        var moved=layout.position(1).clone();
        layout.update(new StorageGraph(nodes,List.of(new StorageGraph.Link(0,2,Long.MAX_VALUE)),true,false));
        h.assertTrue(Arrays.equals(moved,layout.position(1))&&layout.graph().links().getFirst().amount()==Long.MAX_VALUE,"Quantity-only refresh preserves motion and exact count");
        boolean refused=false;try{new StorageGraph(nodes,List.of(new StorageGraph.Link(9,2,1)),true,false);}catch(IllegalArgumentException expected){refused=true;}
        h.assertTrue(refused,"Bad network node index rejected");h.succeed();
    }
    @GameTest(template="empty")
    public static void denseSharedCellsKeepClearanceAfterDragging(GameTestHelper h){
        var nodes=new ArrayList<StorageGraph.Node>();
        var links=new ArrayList<StorageGraph.Link>();
        for(int disk=0;disk<4;disk++){
            nodes.add(new StorageGraph.Node("disk"+disk,AEItemKey.of(AEItems.ITEM_CELL_4K.stack()),"Disk","",true));
        }
        for(int item=0;item<160;item++){
            var stack=new ItemStack(Items.IRON_INGOT);
            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Sample "+item));
            nodes.add(new StorageGraph.Node("",AEItemKey.of(stack),"Iron","",false));
            for(int disk=0;disk<4;disk++)links.add(new StorageGraph.Link(disk,item+4,100+disk));
        }
        var layout=new StorageGraphLayout();
        layout.update(new StorageGraph(nodes,links,true,false));
        for(int i=0;i<30;i++){layout.move(0,6,-3);layout.step(0);}
        for(int i=0;i<180;i++)layout.step(-1);
        h.assertTrue(!layout.moving(),"Dense graph settles");
        for(int i=0;i<nodes.size();i++){
            var a=layout.position(i);
            for(int j=0;j<i;j++){
                var b=layout.position(j);
                h.assertTrue(Math.hypot(a[0]-b[0],a[1]-b[1])>=64,"Dense graph keeps distinct node centers");
            }
        }
        h.succeed();
    }
    @GameTest(template="empty")
    public static void newlyMountedStorageAvoidsRetainedPositionsAndResourcesKeepComponents(GameTestHelper h){
        var a=new StorageGraph.Node("a",AEItemKey.of(Items.CHEST),"A","",true);
        var iron=new StorageGraph.Node("",IRON,"Iron","",false);
        var layout=new StorageGraphLayout();layout.update(new StorageGraph(List.of(a,iron),List.of(new StorageGraph.Link(0,1,100)),true,false));
        layout.move(0,12,20);var before=layout.position(0).clone();
        var b=new StorageGraph.Node("b",AEItemKey.of(Items.BARREL),"B","",true);
        layout.update(new StorageGraph(List.of(a,iron,b),List.of(new StorageGraph.Link(0,1,100),new StorageGraph.Link(2,1,30)),true,false));
        h.assertTrue(Arrays.equals(layout.position(0),before)&&Math.hypot(layout.position(0)[0]-layout.position(2)[0],layout.position(0)[1]-layout.position(2)[1])>=100,"Newly mounted storage stays separate from retained storage");
        var named=new ItemStack(Items.IRON_INGOT);named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Separate component"));
        var nodes=List.of(a,iron,new StorageGraph.Node("",AEItemKey.of(named),"Named","",false));
        var graph=new StorageGraph(nodes,List.of(new StorageGraph.Link(0,1,1),new StorageGraph.Link(0,2,2)),true,false);
        h.assertTrue(!graph.nodes().get(1).identity().equals(graph.nodes().get(2).identity()),"Same item with different real components is not merged");h.succeed();
    }
}
