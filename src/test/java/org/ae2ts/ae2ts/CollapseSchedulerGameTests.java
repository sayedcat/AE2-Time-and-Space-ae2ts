package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.dimension.portal.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class CollapseSchedulerGameTests {
    static Item material(){return Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK_ITEM.get();}
    static void prepare(GameTestHelper h,BlockPos center){for(var offset:TimeCollapsePortalStructure.OFFSETS){var pos=center.offset(offset);h.getLevel().getChunkAt(pos);h.getLevel().setBlock(pos,offset.equals(BlockPos.ZERO)?LuxCrystalBlockRegistration.BLOCK.get().defaultBlockState():Blocks.AIR.defaultBlockState(),3);}}
    static ServerPlayer player(GameTestHelper h,BlockPos center){var p=GameTestPlayers.create(h);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.setPos(center.getCenter().add(0,0,2));p.setShiftKeyDown(true);p.setItemInHand(InteractionHand.MAIN_HAND,ModItem.STRUCTURE_SCHEDULER.toStack());return p;}
    static InteractionResult use(ServerPlayer p,BlockPos center){return p.getMainHandItem().useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(center.getCenter(),Direction.UP,center,false)));}
    static long count(GameTestHelper h,BlockPos center){return TimeCollapsePortalStructure.OFFSETS.stream().filter(o->!o.equals(BlockPos.ZERO)&&h.getLevel().getBlockState(center.offset(o)).is(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK.get())).count();}
    @GameTest(template="empty",timeoutTicks=60)
    public static void inventoryTemplateMissingMaterialsObstructionAndCreative(GameTestHelper h){
        var center=h.absolutePos(new BlockPos(6,8,6));prepare(h,center);var p=player(h,center);
        try{
            h.assertTrue(TimeCollapsePortalStructure.OFFSETS.size()==43&&TimeCollapsePortalStructure.materials().get(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK.get())==42,"Real activation template has exact 42 external blocks");
            p.getInventory().setItem(1,new ItemStack(material(),41));h.assertTrue(use(p,center)==InteractionResult.FAIL&&count(h,center)==0&&p.getInventory().countItem(material())==41,"Insufficient inventory leaves structure and materials unchanged");
            p.getInventory().setItem(1,new ItemStack(material(),42));var first=center.offset(TimeCollapsePortalStructure.OFFSETS.getFirst());h.getLevel().setBlock(first,Blocks.STONE.defaultBlockState(),3);
            h.assertTrue(use(p,center)==InteractionResult.FAIL&&p.getInventory().countItem(material())==42&&h.getLevel().getBlockState(first).is(Blocks.STONE),"Obstruction preserved and full batch unspent");
            h.getLevel().removeBlock(first,false);h.getLevel().setBlock(first,Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK.get().defaultBlockState(),3);
            h.assertTrue(use(p,center)==InteractionResult.CONSUME&&TimeCollapsePortalStructure.matches(h.getLevel(),center)&&p.getInventory().countItem(material())==1,"Actual scheduler builds exact missing 41 blocks and preserves existing one");
            h.assertTrue(use(p,center)==InteractionResult.CONSUME&&p.getInventory().countItem(material())==1,"Repeat completed build spends nothing");
            h.assertTrue(h.getLevel().getBlockState(center).is(LuxCrystalBlockRegistration.BLOCK.get()),"Build retains Lux core without activating portal");
            prepare(h,center);p.setShiftKeyDown(false);h.assertTrue(use(p,center)==InteractionResult.PASS&&count(h,center)==0,"Non-sneaking use does not build");p.setShiftKeyDown(true);
            p.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);p.getAbilities().mayBuild=false;h.assertTrue(!use(p,center).consumesAction()&&count(h,center)==0,"Adventure item-use restrictions prevent building");
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.getInventory().setItem(1,ItemStack.EMPTY);h.assertTrue(use(p,center)==InteractionResult.CONSUME&&TimeCollapsePortalStructure.matches(h.getLevel(),center),"Creative builds full real template without materials");
            var high=new BlockPos(center.getX()+16,h.getLevel().getMaxBuildHeight()-2,center.getZ());h.getLevel().getChunkAt(high);h.getLevel().setBlock(high,LuxCrystalBlockRegistration.BLOCK.get().defaultBlockState(),3);h.assertTrue(!CollapseStructureScheduler.build(p,high),"Height boundary rejects partial build");
            h.succeed();
        }finally{h.getLevel().getServer().getPlayerList().remove(p);}
    }
    static final class Stock implements MEStorage {
        long count;boolean obstruct;BlockPos target;GameTestHelper helper;
        public Component getDescription(){return Component.literal("Collapse build stock");}
        public void getAvailableStacks(KeyCounter out){out.add(AEItemKey.of(material()),count);}
        public long extract(AEKey key,long amount,Actionable mode,IActionSource source){if(!key.equals(AEItemKey.of(material())))return 0;long n=Math.min(count,amount);if(mode==Actionable.MODULATE){count-=n;if(obstruct){obstruct=false;helper.getLevel().setBlock(target,Blocks.STONE.defaultBlockState(),3);}}return n;}
        public long insert(AEKey key,long amount,Actionable mode,IActionSource source){if(!key.equals(AEItemKey.of(material())))return 0;if(mode==Actionable.MODULATE)count+=amount;return amount;}
    }
    @GameTest(template="empty",timeoutTicks=160)
    public static void wirelessActualItemBuildAndInterruptedReservationRefund(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,AEBlocks.WIRELESS_ACCESS_POINT.block());
        var center=h.absolutePos(new BlockPos(6,8,6));prepare(h,center);
        h.runAtTickTime(10,()->{
            var ap=(appeng.blockentity.networking.WirelessAccessPointBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            var power=appeng.api.networking.GridHelper.getNodeHost(h.getLevel(),h.absolutePos(new BlockPos(1,1,1))).getGridNode(Direction.EAST);
            if(ap.getActionableNode().getGrid()!=power.getGrid())appeng.api.networking.GridHelper.createConnection(ap.getActionableNode(),power);
        });
        h.runAtTickTime(80,()->{
            var ap=(appeng.blockentity.networking.WirelessAccessPointBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));h.assertTrue(ap.isActive(),"Real wireless access point online");
            var stock=new Stock();stock.count=42;stock.helper=h;ap.getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(stock));
            var p=player(h,center);p.setPos(ap.getBlockPos().getCenter());new StructureSchedulerItem.LinkHandler().link(p.getMainHandItem(),GlobalPos.of(h.getLevel().dimension(),ap.getBlockPos()));
            try{
                h.assertTrue(use(p,center)==InteractionResult.CONSUME&&TimeCollapsePortalStructure.matches(h.getLevel(),center)&&stock.count==0&&p.getInventory().countItem(material())==0,"Bound scheduler builds all 42 from real ME network without backpack materials");
                prepare(h,center);stock.count=42;stock.obstruct=true;stock.target=center.offset(TimeCollapsePortalStructure.OFFSETS.get(1));
                h.assertTrue(use(p,center)==InteractionResult.FAIL&&count(h,center)==1&&stock.count==41,"Concurrent obstruction after reservation spends one actual placement and refunds 41");
                h.assertTrue(h.getLevel().getBlockState(stock.target).is(Blocks.STONE),"Concurrent obstacle remains untouched");
                h.getLevel().removeBlock(stock.target,false);h.assertTrue(use(p,center)==InteractionResult.CONSUME&&TimeCollapsePortalStructure.matches(h.getLevel(),center)&&stock.count==0,"Retry fills exact remaining 41 and reaches activation template");
                prepare(h,center);stock.count=42;p.setPos(ap.getBlockPos().getCenter().add(1000,0,0));h.assertTrue(use(p,center)==InteractionResult.CONSUME&&stock.count==0&&count(h,center)==42,"Bound scheduler builds beyond wireless signal range");
                h.succeed();
            }finally{h.getLevel().getServer().getPlayerList().remove(p);}
        });
    }
}
