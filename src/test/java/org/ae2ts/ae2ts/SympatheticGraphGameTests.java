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
            for(var e:graph.links())if(e.resource()==ironNode)h.assertTrue(layout.position(e.storage())[0]==before.get(e.storage())[0]+30,"Moving shared iron moves every linked storage");
            int store=graph.links().stream().filter(e->e.resource()==ironNode).findFirst().orElseThrow().storage();
            layout.move(store,-5,11);h.assertTrue(layout.position(iron)[0]==before.get(iron)[0]+25&&layout.position(iron)[1]==before.get(iron)[1]-9,"Dragging a storage also moves its shared resource and other disks");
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
        var graph=new StorageGraph(nodes,List.of(new StorageGraph.Link(0,2,1)),true,false);var layout=new StorageGraphLayout();layout.update(graph);var b=layout.position(1).clone();layout.move(0,10,20);h.assertTrue(Arrays.equals(b,layout.position(1)),"Unconnected empty storage does not move");
        boolean refused=false;try{new StorageGraph(nodes,List.of(new StorageGraph.Link(9,2,1)),true,false);}catch(IllegalArgumentException expected){refused=true;}
        h.assertTrue(refused,"Bad network node index rejected");h.succeed();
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
