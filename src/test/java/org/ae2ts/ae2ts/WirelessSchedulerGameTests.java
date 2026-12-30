package org.ae2ts.ae2ts;

import java.util.*;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.features.GridLinkables;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.factory.*;
import org.ae2ts.ae2ts.hollow.*;
import org.ae2ts.ae2ts.spatial.*;
import org.ae2ts.ae2ts.cosmiceye.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class WirelessSchedulerGameTests {
    static final class Stock implements MEStorage {
        final KeyCounter values=new KeyCounter();boolean rejectInsert,shortExtract,denied;int extracts;Runnable onExtract;
        public Component getDescription(){return Component.literal("Wireless build stock");}
        public void getAvailableStacks(KeyCounter out){out.addAll(values);}
        public long extract(AEKey key,long n,Actionable mode,IActionSource source){
            if(denied)return 0;long got=Math.min(n,values.get(key));
            if(mode==Actionable.MODULATE){extracts++;if(shortExtract&&extracts==2)got=Math.max(0,got-1);values.remove(key,got);if(onExtract!=null){var callback=onExtract;onExtract=null;callback.run();}}return got;
        }
        public long insert(AEKey key,long n,Actionable mode,IActionSource source){if(rejectInsert)return 0;if(mode==Actionable.MODULATE)values.add(key,n);return n;}
        void add(Item item,int n){values.add(AEItemKey.of(item),n);}
        long get(Item item){return values.get(AEItemKey.of(item));}
    }
    static void network(GameTestHelper h,java.util.function.BiConsumer<WirelessAccessPointBlockEntity,Stock> run){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,AEBlocks.WIRELESS_ACCESS_POINT.block());var remote=h.absolutePos(new BlockPos(3,1,1));h.getLevel().setChunkForced(remote.getX()>>4,remote.getZ()>>4,true);h.getLevel().getChunkAt(remote);h.setBlock(3,1,1,AEBlocks.WIRELESS_ACCESS_POINT.block());
        h.runAtTickTime(5,()->{
            var energy=(appeng.api.networking.security.IActionHost)h.getBlockEntity(new BlockPos(1,1,1));var ap=(WirelessAccessPointBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            if(energy.getActionableNode().getGrid()!=ap.getActionableNode().getGrid())appeng.api.networking.GridHelper.createConnection(energy.getActionableNode(),ap.getActionableNode());
            var second=(WirelessAccessPointBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));appeng.api.networking.GridHelper.createConnection(energy.getActionableNode(),second.getActionableNode());
        });
        h.runAtTickTime(80,()->{var ap=(WirelessAccessPointBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));h.assertTrue(ap.isActive(),"Real wireless network active");var stock=new Stock();ap.getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(stock));run.accept(ap,stock);});
    }
    static net.minecraft.server.level.ServerPlayer player(GameTestHelper h,WirelessAccessPointBlockEntity ap){
        var p=GameTestPlayers.create(h);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.getInventory().clearContent();p.setPos(ap.getBlockPos().getCenter());var stack=ModItem.STRUCTURE_SCHEDULER.toStack();
        var handler=GridLinkables.get(stack.getItem());h.assertTrue(handler!=null&&handler.canLink(stack),"AE native binding slot accepts scheduler");
        var menu=new appeng.menu.implementations.WirelessAccessPointMenu(1,p.getInventory(),ap);
        h.assertTrue(menu.slots.get(1).mayPlace(stack),"Actual native binding input accepts scheduler");
        menu.slots.get(1).set(stack);
        stack=menu.slots.get(2).remove(1);
        h.assertTrue(!stack.isEmpty()&&StructureSchedulerItem.connection(stack).equals(ap.getGlobalPos()),"Actual native binding menu links scheduler and returns it in output");
        menu.removed(p);p.setItemInHand(InteractionHand.MAIN_HAND,stack);return p;
    }
    @GameTest(template="empty",batch="wireless_reservation",timeoutTicks=200)
    public static void nativeBindingReservationRefundAndBoundaries(GameTestHelper h){network(h,(ap,stock)->{
        var p=player(h,ap);try{
            var stack=p.getMainHandItem();var encoded=(net.minecraft.nbt.CompoundTag)stack.save(h.getLevel().registryAccess());var copy=ItemStack.parseOptional(h.getLevel().registryAccess(),encoded);
            h.assertTrue(StructureSchedulerItem.connection(copy).equals(StructureSchedulerItem.connection(stack)),"Actual item component serialization keeps wireless binding");
            stock.add(Items.STONE,12);stock.add(Items.DIRT,5);var need=new LinkedHashMap<Item,Integer>();need.put(Items.STONE,10);need.put(Items.DIRT,4);
            try(var material=SchedulerMaterials.reserve(p,need,false)){h.assertTrue(material!=null&&stock.get(Items.STONE)==2&&stock.get(Items.DIRT)==1,"Material actually reserved before placement");material.placed(Items.STONE);material.placed(Items.STONE);material.placed(Items.DIRT);}
            h.assertTrue(stock.get(Items.STONE)==10&&stock.get(Items.DIRT)==4,"Interrupted placement returns all unused resources exactly");
            int extracts=stock.extracts;h.assertTrue(SchedulerMaterials.reserve(p,Map.of(Items.STONE,11),false)==null&&stock.extracts==extracts,"Insufficient network stock never extracts partial batch");
            stock.denied=true;h.assertTrue(SchedulerMaterials.reserve(p,Map.of(Items.STONE,1),false)==null,"Storage extraction denial is respected");stock.denied=false;
            stock.shortExtract=true;stock.extracts=0;h.assertTrue(SchedulerMaterials.reserve(p,need,false)==null,"Concurrent short extraction rejects whole reservation");stock.shortExtract=false;
            h.assertTrue(stock.get(Items.STONE)==10&&stock.get(Items.DIRT)==4,"Partial extraction failure rolls back both material types");
            p.setPos(ap.getBlockPos().getCenter().add(1000000,0,0));
            try(var material=SchedulerMaterials.reserve(p,Map.of(Items.STONE,1),false)){h.assertTrue(material!=null&&stock.get(Items.STONE)==9,"Bound network accessible a million blocks away without boosters");}
            h.assertTrue(stock.get(Items.STONE)==10,"Remote unused reservation refunds exactly");p.setPos(ap.getBlockPos().getCenter());
            stock.rejectInsert=true;try(var material=SchedulerMaterials.reserve(p,Map.of(Items.STONE,3),false)){h.assertTrue(material!=null,"Refund fallback reservation succeeds");material.placed(Items.STONE);}
            h.assertTrue(stock.get(Items.STONE)==7&&p.getInventory().countItem(Items.STONE)==2,"Rejected network refund goes to real player inventory without loss");stock.rejectInsert=false;
            var saved=stack.copy();new StructureSchedulerItem.LinkHandler().unlink(stack);h.assertTrue(StructureSchedulerItem.connection(stack)==null,"AE unlink clears binding");
            try(var material=SchedulerMaterials.reserve(p,Map.of(Items.STONE,2),false)){h.assertTrue(material!=null,"Unlinked scheduler still uses backpack");material.placed(Items.STONE);}
            h.assertTrue(p.getInventory().countItem(Items.STONE)==1&&stock.get(Items.STONE)==7,"Unlinked exact inventory spending keeps network unchanged");
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,saved);
            try(var material=SchedulerMaterials.reserve(p,Map.of(Items.STONE,2),false)){
                h.assertTrue(material!=null&&material.available(Items.STONE)==2,"Offhand wireless scheduler resolves its network");
                material.placed(Items.STONE);
                material.placed(Items.STONE);
            }
            h.assertTrue(stock.get(Items.STONE)==6&&p.getInventory().countItem(Items.STONE)==0,"Offhand consumes the last backpack stone and one network stone");
            var second=(WirelessAccessPointBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));h.assertTrue(second.isActive(),"Second real wireless point on same grid active");p.setPos(second.getBlockPos().getCenter().add(second.getRange()-1,0,0));
            try(var material=SchedulerMaterials.reserve(p,Map.of(Items.STONE,1),false)){h.assertTrue(material!=null,"Same-grid nearby access point relays bound network outside anchor range");material.placed(Items.STONE);}
            h.assertTrue(stock.get(Items.STONE)==5,"Relayed wireless build spends original network stock");
            for(int i=0;i<p.getInventory().items.size();i++)p.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
            stock.rejectInsert=true;
            try(var material=SchedulerMaterials.reserve(p,Map.of(Items.STONE,2),false)){h.assertTrue(material!=null,"Full inventory refund reservation succeeds");material.placed(Items.STONE);}
            var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,p.getBoundingBox().inflate(5)).stream().filter(e->e.getItem().is(Items.STONE)).mapToInt(e->e.getItem().getCount()).sum();
            h.assertTrue(stock.get(Items.STONE)==3&&drops==1,"Network rejection and full backpack drop exactly one unused material at player");stock.rejectInsert=false;
            h.getLevel().removeBlock(ap.getBlockPos(),false);h.assertTrue(SchedulerMaterials.reserve(p,Map.of(Items.STONE,1),false)==null,"Removed access point cannot resolve stale network");
            h.succeed();
        }finally{h.getLevel().getServer().getPlayerList().remove(p);}
    });}
    @GameTest(template="hollow_empty",batch="wireless_builds",timeoutTicks=300)
    public static void allFiveRealBlueprintsBuildFromNetworkWithEmptyBackpack(GameTestHelper h){network(h,(ap,stock)->{
        // The north-facing time array extends 60 blocks below its port.
        var p=player(h,ap);var l=h.getLevel();var pos=h.absolutePos(new BlockPos(70,66,70));var facing=Direction.NORTH;
        try{
            // Keep the wireless connection nearby, independent of the large blueprint's chunk footprint.
            ap.getInternalInventory().setItemDirect(0,appeng.core.definitions.AEItems.WIRELESS_BOOSTER.stack(64));ap.saveChanges();
            p.setPos(pos.north(2).getCenter());
            int[] selections={6,5,1,0,7};
            for(int kind=0;kind<5;kind++){
                var cells=new LinkedHashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();
                if(kind==0)for(var c:FactoryStructure.cells())cells.put(c.at(pos,facing),c.block().defaultBlockState());
                if(kind==1)for(var c:HollowStructure.cells())cells.put(c.at(pos,facing),c.block().defaultBlockState());
                if(kind==2)for(var c:SpatialStructure.constructionCells())cells.put(pos.offset(c.offset()),c.block().defaultBlockState());
                if(kind==3){
                    var port=AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState();
                    for(var c:RecursiveTimeEntropyBlueprint.cells(port)){
                        if(!RecursiveTimeEntropyBlueprint.rearOffset(c.offset(),port))
                            cells.put(pos.offset(c.offset()),c.block().defaultBlockState());
                    }
                }
                if(kind==4)for(var c:CosmicEyeStructure.cells())cells.put(c.at(pos),c.state());
                for(int x=(pos.getX()-64)>>4;x<=(pos.getX()+64)>>4;x++)for(int z=(pos.getZ()-64)>>4;z<=(pos.getZ()+66)>>4;z++)l.getChunk(x,z);
                var cube=HollowBlueprint.open();
                if(kind==1)for(int y=0;y<cube.height();y++)for(int z=cube.minDepth();z<=cube.maxDepth();z++)for(int x=-cube.radius();x<=cube.radius();x++)l.setBlock(new HollowStructure.Cell(x,y,z,Blocks.AIR).at(pos,facing),Blocks.AIR.defaultBlockState(),2);
                for(var at:cells.keySet())l.setBlock(at,Blocks.AIR.defaultBlockState(),2);
                var controller=kind==0?SpacetimeFactoryNucleusRegistration.BLOCK.get().defaultBlockState():kind==1?GeometricDeconstructionCubeRegistration.BLOCK.get().defaultBlockState():kind==2?AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState():kind==3?AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState():CosmicEyeRegistration.BLOCK.get().defaultBlockState().setValue(CosmicEyeBlock.FACING,Direction.UP);
                l.setBlock(pos,controller,3);stock.values.clear();var needs=new HashMap<Item,Integer>();
                for(var e:cells.entrySet())if(!e.getValue().isAir()&&!l.getBlockState(e.getKey()).is(e.getValue().getBlock()))needs.merge(e.getValue().getBlock().asItem(),1,Integer::sum);
                needs.forEach(stock::add);
                if(kind==0){
                    var missing=cells.entrySet().stream().filter(e->!e.getValue().isAir()&&!e.getKey().equals(pos)).toList();
                    var blocked=missing.get(1).getKey();l.setBlock(blocked,Blocks.BEDROCK.defaultBlockState(),3);int before=stock.extracts;
                    h.assertTrue(!FactoryScheduler.build(p,(FactoryBlockEntity)l.getBlockEntity(pos))&&stock.extracts==before,"Real obstruction preflight never withdraws network resources");
                    l.removeBlock(blocked,false);stock.onExtract=()->l.setBlock(blocked,Blocks.BEDROCK.defaultBlockState(),3);
                    h.assertTrue(!FactoryScheduler.build(p,(FactoryBlockEntity)l.getBlockEntity(pos)),"Concurrent obstruction interrupts actual builder");
                    var actual=new HashMap<Item,Integer>();for(var e:missing)if(l.getBlockState(e.getKey()).is(e.getValue().getBlock()))actual.merge(e.getValue().getBlock().asItem(),1,Integer::sum);
                    h.assertTrue(actual.values().stream().mapToInt(Integer::intValue).sum()==1,"Exactly first real placement completes before interruption");
                    for(var e:needs.entrySet())h.assertTrue(stock.get(e.getKey())==e.getValue()-actual.getOrDefault(e.getKey(),0),"Actual interrupted builder refunds exact unused material "+e.getKey());
                    for(var e:missing)l.removeBlock(e.getKey(),false);stock.values.clear();needs.forEach(stock::add);
                }
                h.assertTrue(p.getInventory().items.stream().allMatch(s->s.isEmpty()||s.getItem() instanceof StructureSchedulerItem),"Backpack has no build materials kind "+kind);
                SchedulerSelection.select(p,new SchedulerSelection.Select(selections[kind],facing.ordinal(),false));
                var anchor=SchedulerSelection.preview(p.getMainHandItem(),p,pos,Direction.UP);
                h.assertTrue(anchor!=null&&anchor.controller()&&anchor.target().origin().equals(pos),"Correct existing anchor kind "+kind);
                p.setShiftKeyDown(true);
                var hit=new net.minecraft.world.phys.BlockHitResult(pos.getCenter(),Direction.UP,pos,false);
                if(kind==2||kind==3){
                    var first=needs.entrySet().iterator().next();stock.values.remove(AEItemKey.of(first.getKey()),1);
                    int before=stock.extracts;
                    p.gameMode.useItemOn(p,l,p.getMainHandItem(),InteractionHand.MAIN_HAND,hit);
                    h.assertTrue(stock.extracts==before,"Shortage blocks all network withdrawals kind "+kind);
                    h.assertTrue(cells.entrySet().stream().filter(e->!e.getKey().equals(pos)&&!e.getValue().isAir()).allMatch(e->l.isEmptyBlock(e.getKey())),"Failed build leaves blueprint empty kind "+kind);
                    stock.add(first.getKey(),1);
                }
                var result=p.gameMode.useItemOn(p,l,p.getMainHandItem(),InteractionHand.MAIN_HAND,hit);p.setShiftKeyDown(false);
                h.assertTrue(result.consumesAction(),"Actual scheduler real game-mode interaction builds from network kind "+kind);
                stock.values.removeZeros();h.assertTrue(stock.values.isEmpty(),"Exact network quantity consumed kind "+kind);
                h.assertTrue(cells.entrySet().stream().allMatch(e->e.getValue().isAir()?l.getBlockState(e.getKey()).isAir():l.getBlockState(e.getKey()).is(e.getValue().getBlock())),"Every actual blueprint cell placed kind "+kind);
                for(var at:cells.keySet())l.setBlock(at,Blocks.AIR.defaultBlockState(),2);l.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
            }
            h.succeed();
        }finally{l.getServer().getPlayerList().remove(p);}
    });}
}
