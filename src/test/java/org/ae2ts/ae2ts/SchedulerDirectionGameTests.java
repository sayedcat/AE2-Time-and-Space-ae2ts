package org.ae2ts.ae2ts;

import Item.ModItem;
import java.util.HashSet;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.cosmiceye.CosmicEyeStructure;
import org.ae2ts.ae2ts.lithography.LithographyStructure;

@GameTestHolder("ae2ts_molecular")
@PrefixGameTestTemplate(false)
public final class SchedulerDirectionGameTests {
    @GameTest(template="empty", batch="scheduler_belts", timeoutTicks=300)
    public static void beltTravelAndExistingPortModes(GameTestHelper h) {
        var player = GameTestPlayers.create(h);
        var level = h.getLevel();
        player.setGameMode(GameType.CREATIVE);
        var origin = h.absolutePos(BlockPos.ZERO).atY(155);
        var tool = new ItemStack(ModItem.STRUCTURE_SCHEDULER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND,tool);
        var ids = new HashSet<Integer>();
        for (int n=3; n<=9; n++) {
            int id = SchedulerCatalog.laserId(n);
            h.assertTrue(ids.add(id) && SchedulerCatalog.laserLength(id)==n && id==(n==9?11:n+9), "Saved ID " + n);
            for (var v : new Direction[]{Direction.UP,Direction.DOWN}) {
                h.assertFalse(SchedulerCatalog.supports(id,v), "No vertical factory");
                SchedulerSelection.save(tool,id,Direction.NORTH);
                CustomData.update(DataComponents.CUSTOM_DATA,tool,tag->tag.putInt("SchedulerFacing",v.ordinal()));
                h.assertTrue(SchedulerSelection.preview(tool,player,null,null).target().facing()==Direction.NORTH, "Old factory upright");
            }
            for (var flow : Direction.Plane.HORIZONTAL) {
                var facing = SchedulerCatalog.fromIndicatedDirection(id,flow);
                h.assertTrue(SchedulerCatalog.indicatedDirection(id,facing)==flow, "Travel button round trip");
                SchedulerSelection.save(tool,id,facing);
                var cells = LaserProcessingCenterStructure.cells(n);
                for (var c : cells) level.getChunkAt(origin.offset(SchedulerCatalog.orient(c.pos(),facing)));
                player.setPos(origin.getCenter());
                h.assertTrue(SchedulerCatalog.build(player,id,facing,origin), "Factory built "+n+" "+flow);
                var start=origin.offset(SchedulerCatalog.orient(new BlockPos(0,1,1),facing));
                var end=start.relative(flow,n-1);
                var belt=start.relative(flow);
                h.assertTrue(level.getBlockState(belt).getValue(ConveyorBeltBlock.FACING)==flow
                        && origin.equals(LaserProcessingCenterStructure.stationOrigin(level,belt)), "Station recognized " + flow);
                for (var port:new BlockPos[]{start,end}) {
                    level.setBlock(port,level.getBlockState(port).setValue(PhotosensitivePortBlock.MODE,
                            port.equals(start)?PhotosensitivePortBlock.Mode.INPUT:PhotosensitivePortBlock.Mode.OUTPUT),3);
                    var preview=SchedulerSelection.preview(tool,player,port,Direction.UP);
                    h.assertTrue(preview.controller() && preview.marker().equals(port) && preview.target().origin().equals(origin)
                            && preview.box().equals(SchedulerPlacement.bounds(id,facing).move(origin)), "Port anchor " + flow);
                }
                level.removeBlock(belt.above(),false);
                player.setPos(end.getCenter());
                SchedulerSelection.save(tool,id,facing.getClockWise());
                var invalid=SchedulerSelection.preview(tool,player,end,Direction.SOUTH);
                h.assertTrue(invalid.problem(level)!=null,"Show invalid port axis");
                SchedulerSelection.buildAt(player,tool,end,Direction.SOUTH);
                h.assertTrue(level.isEmptyBlock(belt.above()),"Wrong travel axis must not repair or overwrite");
                SchedulerSelection.save(tool,id,facing);
                SchedulerSelection.buildAt(player,tool,end,Direction.SOUTH);
                h.assertTrue(LaserProcessingCenterStructure.matches(level,origin,facing,n)
                        && level.getBlockState(start).getValue(PhotosensitivePortBlock.MODE)==PhotosensitivePortBlock.Mode.INPUT
                        && level.getBlockState(end).getValue(PhotosensitivePortBlock.MODE)==PhotosensitivePortBlock.Mode.OUTPUT,
                        "Preserve modes and repair from far end");
                for (var c:cells) level.setBlock(origin.offset(SchedulerCatalog.orient(c.pos(),facing)),Blocks.AIR.defaultBlockState(),3);
            }
        }
        player.discard();
        h.succeed();
    }

    @GameTest(template="empty",batch="scheduler_litho_input",timeoutTicks=120)
    public static void inputAnchorsAllSixLithographyViews(GameTestHelper h) {
        var level=h.getLevel();
        var p=GameTestPlayers.create(h);
        p.setGameMode(GameType.CREATIVE);
        var pos=h.absolutePos(BlockPos.ZERO).atY(155);
        var tool=new ItemStack(ModItem.STRUCTURE_SCHEDULER.get());
        p.setItemInHand(InteractionHand.MAIN_HAND,tool);
        p.setPos(pos.getCenter());
        for (var d:Direction.values()) {
            SchedulerSelection.save(tool,10,d);
            var origin=pos.subtract(SchedulerCatalog.orient(new BlockPos(3,0,0),d));
            for (var c:LithographyStructure.cells()) level.getChunkAt(origin.offset(SchedulerCatalog.orient(c.pos(),d)));
            level.setBlock(pos,Ae2ts.SHIMMERING_BLOCK.get().defaultBlockState(),3);
            var input=level.getBlockEntity(pos);
            var preview=SchedulerSelection.preview(tool,p,pos,Direction.UP);
            h.assertTrue(preview.controller() && preview.target().origin().equals(origin)
                    && preview.box().equals(SchedulerPlacement.bounds(10,d).move(origin)),"Lithography input anchor "+d);
            SchedulerSelection.buildAt(p,tool,pos,Direction.UP);
            h.assertTrue(LithographyStructure.matches(level,origin,d) && level.getBlockEntity(pos)==input,"Input preserved "+d);
            for (var c:LithographyStructure.cells()) level.setBlock(origin.offset(SchedulerCatalog.orient(c.pos(),d)),Blocks.AIR.defaultBlockState(),3);
        }
        p.discard();
        h.succeed();
    }

    @GameTest(template="empty",batch="scheduler_eye",timeoutTicks=240)
    public static void cosmicEyeFixedAndPartial(GameTestHelper h) {
        var level=h.getLevel();
        var p=GameTestPlayers.create(h);
        var pos=h.absolutePos(BlockPos.ZERO).atY(112);
        p.setPos(pos.getCenter());
        for(int x=(pos.getX()-31)>>4;x<=(pos.getX()+31)>>4;x++)
            for(int z=(pos.getZ()-31)>>4;z<=(pos.getZ()+31)>>4;z++)level.getChunk(x,z);
        var tool=new ItemStack(ModItem.STRUCTURE_SCHEDULER.get());
        p.setItemInHand(InteractionHand.MAIN_HAND,tool);
        p.setGameMode(GameType.CREATIVE);
        h.assertTrue(CosmicEyeStructure.loaded(level,pos),"Eye volume is loaded");
        // Oversized builds in earlier GameTest batches extend beyond their templates.
        for (var cell:CosmicEyeStructure.cells())
            if (!level.isEmptyBlock(cell.at(pos))) level.setBlock(cell.at(pos),Blocks.AIR.defaultBlockState(),3);
        var eye=CosmicEyeRegistration.BLOCK.get().defaultBlockState();
        level.setBlock(pos,eye,3);
        SchedulerSelection.save(tool,7,Direction.DOWN);
        var preview=SchedulerSelection.preview(tool,p,pos,Direction.WEST);
        h.assertTrue(preview.controller() && preview.target().origin().equals(pos) && preview.problem(level)!=null,
                "Anchor at eye and warn about sideways core");
        h.assertFalse(SchedulerCatalog.build(p,7,Direction.UP,pos),"Reject horizontal core");
        level.setBlock(pos,eye.setValue(CosmicEyeBlock.FACING,Direction.UP),3);
        p.setGameMode(GameType.SURVIVAL);
        var block=CosmicEyeStructure.cells().stream().filter(c->!c.core()).findFirst().orElseThrow().block();
        p.getInventory().setItem(1,new ItemStack(block,2));
        SchedulerSelection.buildAt(p,tool,pos,Direction.DOWN);
        int remaining=p.getInventory().countItem(block.asItem());
        var placed=CosmicEyeStructure.cells().stream().filter(c->!c.core()&&level.getBlockState(c.at(pos)).is(c.block())).count();
        h.assertTrue(remaining==0 && placed==2,"Only reserved two blocks placed, remaining="+remaining+" placed="+placed);
        p.setGameMode(GameType.CREATIVE);
        h.assertTrue(SchedulerCatalog.build(p,7,Direction.DOWN,pos) && CosmicEyeStructure.matches(level,pos),"Upright full eye");
        p.discard();
        h.succeed();
    }
}
