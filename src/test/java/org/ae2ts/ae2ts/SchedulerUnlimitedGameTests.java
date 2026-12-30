package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.stacks.AEItemKey;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.dimension.portal.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class SchedulerUnlimitedGameTests {
    @GameTest(template="empty",batch="scheduler_cross_dimension",timeoutTicks=200)
    public static void actualCrossDimensionBuildAndFailureRefund(GameTestHelper h){WirelessSchedulerGameTests.network(h,(ap,stock)->{
        var p=WirelessSchedulerGameTests.player(h,ap);var anchor=h.getLevel();var other=anchor.getServer().getLevel(Level.NETHER);var center=new BlockPos(320,180,320);
        try{
            h.assertTrue(other!=null&&other!=anchor,"Real other dimension exists");
            for(var offset:TimeCollapsePortalStructure.OFFSETS){var at=center.offset(offset);other.getChunkAt(at);other.setBlock(at,offset.equals(BlockPos.ZERO)?LuxCrystalBlockRegistration.BLOCK.get().defaultBlockState():Blocks.AIR.defaultBlockState(),3);}
            p.teleportTo(other,center.getX()+.5,center.getY(),center.getZ()+2.5,0,0);p.setShiftKeyDown(true);
            h.assertTrue(p.serverLevel()==other&&ap.getInternalInventory().getStackInSlot(0).isEmpty(),"Builder is truly cross dimension; anchor has no boosters");
            var material=Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK_ITEM.get();stock.add(material,41);int before=stock.extracts;
            h.assertTrue(!CollapseStructureScheduler.build(p,center)&&stock.extracts==before,"Cross-dimension shortage extracts nothing");stock.add(material,1);
            var blocked=center.offset(TimeCollapsePortalStructure.OFFSETS.stream().filter(o->!o.equals(BlockPos.ZERO)).findFirst().orElseThrow());
            stock.onExtract=()->other.setBlock(blocked,Blocks.BEDROCK.defaultBlockState(),3);
            h.assertTrue(!CollapseStructureScheduler.build(p,center)&&stock.get(material)==42,"Real interruption refunds unused cross-dimension materials");other.removeBlock(blocked,false);
            h.assertTrue(CollapseStructureScheduler.build(p,center)&&TimeCollapsePortalStructure.matches(other,center)&&stock.get(material)==0,"Actual other-dimension structure builds using exactly 42 anchor-network blocks");
            h.assertTrue(p.getInventory().items.stream().allMatch(s->s.isEmpty()||s.getItem() instanceof StructureSchedulerItem),"No backpack material used or created");
            var scheduler=p.getMainHandItem().copy();stock.add(Items.STONE,10);stock.denied=true;
            h.assertTrue(SchedulerMaterials.reserve(p,Map.of(Items.STONE,1),false)==null&&stock.get(Items.STONE)==10,"Remote storage access denial still respected");stock.denied=false;
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,scheduler);
            try(var held=SchedulerMaterials.reserve(p,Map.of(Items.STONE,4),false)){h.assertTrue(held!=null,"Cross-dimension offhand resolves anchor");held.placed(Items.STONE);}
            h.assertTrue(stock.get(Items.STONE)==9,"Offhand consumes exactly one and returns unused three across dimensions");
            stock.rejectInsert=true;
            try(var held=SchedulerMaterials.reserve(p,Map.of(Items.STONE,3),false)){h.assertTrue(held!=null,"Remote refund fallback reservation");held.placed(Items.STONE);}
            h.assertTrue(stock.get(Items.STONE)==6&&p.getInventory().countItem(Items.STONE)==2,"Rejected cross-dimension refund enters builder backpack once");stock.rejectInsert=false;
            anchor.removeBlock(ap.getBlockPos(),false);
            // The preceding refund left two stones in the backpack. The third requires the missing anchor.
            h.assertTrue(SchedulerMaterials.reserve(p,Map.of(Items.STONE,3),false)==null&&stock.get(Items.STONE)==6
                    &&p.getInventory().countItem(Items.STONE)==2,"Removed anchor rejects without consuming backpack or network stock");
            h.succeed();
        }finally{for(var offset:TimeCollapsePortalStructure.OFFSETS)other.setBlock(center.offset(offset),Blocks.AIR.defaultBlockState(),2);anchor.getServer().getPlayerList().remove(p);}
    });}
    @GameTest(template="empty",batch="scheduler_anchor_guards",timeoutTicks=240)
    public static void unloadedInvalidAndUnpoweredAnchorsCannotAccess(GameTestHelper h){WirelessSchedulerGameTests.network(h,(ap,stock)->{
        var p=WirelessSchedulerGameTests.player(h,ap);stock.add(Items.STONE,10);var item=p.getMainHandItem();var original=StructureSchedulerItem.connection(item);
        var unloaded=new BlockPos(27000000,100,27000000);h.assertTrue(!h.getLevel().hasChunkAt(unloaded),"Far anchor chunk starts unloaded");
        new StructureSchedulerItem.LinkHandler().link(item,GlobalPos.of(h.getLevel().dimension(),unloaded));
        h.assertTrue(SchedulerMaterials.reserve(p,Map.of(Items.STONE,1),false)==null&&!h.getLevel().hasChunkAt(unloaded),"Unloaded anchor refused without loading chunk");
        new StructureSchedulerItem.LinkHandler().link(item,GlobalPos.of(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,net.minecraft.resources.ResourceLocation.parse("fixture:missing")),unloaded));
        h.assertTrue(SchedulerMaterials.reserve(p,Map.of(Items.STONE,1),false)==null,"Missing dimension binding refused");
        new StructureSchedulerItem.LinkHandler().link(item,original);p.setPos(ap.getBlockPos().getCenter().add(500000,0,0));
        stock.denied=true;h.assertTrue(SchedulerMaterials.reserve(p,Map.of(Items.STONE,1),false)==null,"Far access preserves storage permissions");stock.denied=false;
        h.getLevel().removeBlock(h.absolutePos(new BlockPos(1,1,1)),false);
        h.runAfterDelay(65,()->{
            try{h.assertTrue(!ap.isActive()&&SchedulerMaterials.reserve(p,Map.of(Items.STONE,1),false)==null&&stock.get(Items.STONE)==10,"Unpowered bound anchor cannot use remote storage or backpack fallback");h.succeed();}
            finally{h.getLevel().getServer().getPlayerList().remove(p);}
        });
    });}
}
