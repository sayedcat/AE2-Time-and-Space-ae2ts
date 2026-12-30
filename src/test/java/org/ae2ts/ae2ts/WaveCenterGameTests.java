package org.ae2ts.ae2ts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.lens.*;

@GameTestHolder("ae2ts_molecular")
@PrefixGameTestTemplate(false)
public final class WaveCenterGameTests {
    @GameTest(template="empty",batch="wave_structure",timeoutTicks=120)
    public static void orientationsAndPortMode(GameTestHelper h) {
        var l=h.getLevel();
        var center=h.absolutePos(new BlockPos(8,80,8));
        var player=GameTestPlayers.create(h);
        player.setGameMode(GameType.CREATIVE);
        int id=SchedulerCatalog.entries().size()-1;
        h.assertTrue(SchedulerCatalog.entries().get(id).name().equals("波函数发生中心")
                && !SchedulerCatalog.supports(id,Direction.UP),"Horizontal scheduler entry");
        for(var front : Direction.Plane.HORIZONTAL) {
            var origin=center.relative(front,3);
            player.setPos(origin.relative(front,2).getCenter());
            var plan=WaveCenterStructure.cells(front);
            h.assertTrue(plan.size()==335 && plan.stream().filter(c->!c.state().isAir()).count()==210,"210 blocks, 125 air");
            for(var cell:plan) {
                l.getChunkAt(origin.offset(cell.pos()));
                l.setBlock(origin.offset(cell.pos()),Blocks.AIR.defaultBlockState(),2);
            }
            h.assertTrue(SchedulerCatalog.build(player,id,front,origin),"Build "+front);
            var shape=WaveCenterStructure.find(l,origin);
            h.assertTrue(shape!=null && shape.rear().equals(center.relative(front.getOpposite(),3))
                    && shape.inputs().get(1).equals(center.relative(front.getClockWise(),3)),"Recognize ports "+front);
            for(var cell:plan)
                h.assertTrue(l.getBlockState(origin.offset(cell.pos())).equals(cell.state()),"Cell "+cell);
            var port=shape.inputs().getFirst();
            var original=l.getBlockState(port);
            l.setBlock(port,original.setValue(PhotosensitivePortBlock.MODE,PhotosensitivePortBlock.Mode.OUTPUT),3);
            h.assertTrue(WaveCenterStructure.find(l,origin)==null,"Item mode rejected");
            l.setBlock(port,original.setValue(PhotosensitivePortBlock.FACING,Direction.DOWN),3);
            h.assertTrue(WaveCenterStructure.find(l,origin)==null,"Inward port rejected");
            l.setBlock(port,original,3);
            l.setBlock(center,Blocks.STONE.defaultBlockState(),3);
            h.assertTrue(WaveCenterStructure.find(l,origin)==null && !SchedulerCatalog.build(player,id,front,origin)
                    && l.getBlockState(center).is(Blocks.STONE),"Do not clear occupied interior");
            l.setBlock(center,Blocks.AIR.defaultBlockState(),3);
            var changed=center.offset(SchedulerCatalog.orient(new BlockPos(-3,-2,2),front));
            h.assertTrue(l.getBlockState(changed).is(ConstraintCubeRegistration.TIME.get()),"Symmetric lower rear cube");
            l.setBlock(changed,PolishedCrystalRegistration.LUX_BLOCK.block().get().defaultBlockState(),3);
            h.assertTrue(WaveCenterStructure.find(l,origin)==null,"Old asymmetric corner rejected");
        }
        player.discard();
        h.succeed();
    }

    private static void lens(ServerLevel level,BlockPos pos,Direction mirror) {
        var axis=mirror!=null && mirror.getAxis()==Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z;
        var support=Direction.get(Direction.AxisDirection.POSITIVE,axis);
        for(int sign : new int[]{-1,1})
            level.setBlock(pos.relative(support,sign),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        var state=mirror==null ? LensRegistration.LENS.get().defaultBlockState()
                : LensRegistration.SHIMMERING.get().defaultBlockState().setValue(GravitationalLensBlock.FACING,mirror);
        level.setBlock(pos,state.setValue(GravitationalLensBlock.MOUNTED,false).setValue(GravitationalLensBlock.AXIS,axis),3);
    }

    private static void prism(ServerLevel l,BlockPos pos,Direction direction) {
        var mirror=pos.relative(direction.getOpposite(),3);
        lens(l,mirror.above(3),null);
        lens(l,mirror,direction);
        l.setBlock(pos,Ae2ts.TRIANGULAR_PRISM.get().defaultBlockState().setValue(TriangularPrismBlock.FACING,direction),3);
        SpectrumNetwork.add(l,pos);
    }

    @GameTest(template="empty",batch="wave_optics",timeoutTicks=120)
    public static void whiteAndRedToBlueThroughMenu(GameTestHelper h) {
        var l=h.getLevel();
        l.setDayTime(6000);
        // Keep the horizontal beams clear of the other tests' scheduler volumes.
        var center=h.absolutePos(new BlockPos(8,180,8));
        for (int dx=-12;dx<=12;dx+=4) for (int dz=-4;dz<=10;dz+=4)
            l.getChunkAt(center.offset(dx,0,dz));
        var origin=center.north(3);
        var rear=center.south(3);
        var target=rear.south(2);
        var player=GameTestPlayers.create(h);
        player.setGameMode(GameType.CREATIVE);
        player.setPos(origin.north(2).getCenter());
        for(var cell:WaveCenterStructure.cells(Direction.NORTH)) {
            var p=origin.offset(cell.pos());
            l.setBlock(p,cell.state(),3);
            if(l.getBlockEntity(p) instanceof WaveCenterEntity || l.getBlockEntity(p) instanceof PhotosensitivePortEntity)
                SpectrumNetwork.add(l,p);
        }
        var host=(WaveCenterEntity)l.getBlockEntity(origin);
        var back=(PhotosensitivePortEntity)l.getBlockEntity(rear);
        lens(l,center.above(6),null);
        var red=center.east(8).below(2);
        prism(l,red,Direction.WEST);
        l.setBlock(target,Ae2ts.LASER_EMITTER.get().defaultBlockState().setValue(LaserEmitterBlock.FACING,Direction.SOUTH),3);
        SpectrumNetwork.add(l,target);
        var laser=(LaserReceiverEntity)l.getBlockEntity(target);
        SpectrumNetwork.recalculate(l);
        h.assertTrue(host.formed() && host.emitted()==0 && back.beams().isEmpty(),"Initially stopped");
        int white=host.strength(0,PrismSpectrum.WHITE),left=host.strength(1,0);
        h.assertTrue(white==13 && left>0 && host.total()==white+left,"Top white "+white+", left red "+left+", total "+host.total());
        l.getBlockState(origin).useWithoutItem(l,player,new BlockHitResult(origin.getCenter(),Direction.NORTH,origin,false));
        h.assertTrue(player.containerMenu instanceof WaveCenterMenu,"Right click opens menu");
        var menu=(WaveCenterMenu)player.containerMenu;
        h.assertTrue(menu.stillValid(player) && !menu.clickMenuButton(player,999),"Validate actions");
        for(int band : new int[]{3,4,0,1,2}) {
            h.assertTrue(menu.clickMenuButton(player,band),"Select band "+band);
            SpectrumNetwork.recalculate(l);
            h.assertTrue(menu.emitted()==white+left && laser.received()!=null && laser.received().color()==band
                    && laser.received().strength()==white+left-2,"Any frequency, attenuation at laser "+band);
            h.assertTrue(back.received()==null && back.beams().getFirst().strength()==white+left-1,"Rear only emits");
        }
        var green=center.west(8);
        prism(l,green,Direction.EAST);
        SpectrumNetwork.recalculate(l);
        int right=host.strength(2,2);
        h.assertTrue(right==8 && menu.total()==white+left+right && menu.emitted()==menu.total(),
                "All three channels right="+right+" total="+menu.total()+" emitted="+menu.emitted());
        for(var p:WaveCenterStructure.find(l,origin).inputs())
            h.assertTrue(((PhotosensitivePortEntity)l.getBlockEntity(p)).beams().isEmpty(),"No duplicate inward beams");
        menu.clickMenuButton(player,3);
        menu.clickMenuButton(player,WaveCenterMenu.SLIDER+50);
        menu.clickMenuButton(player,WaveCenterMenu.MINUS);
        int limit=(menu.total()+1)/2-1;
        SpectrumNetwork.recalculate(l);
        h.assertTrue(menu.limit()==limit && menu.emitted()==limit && laser.received().strength()==limit-2,"Exact cap");
        var saved=host.saveWithoutMetadata(l.registryAccess());
        host.loadWithComponents(saved,l.registryAccess());
        h.assertTrue(host.color()==3 && host.limit()==limit && host.total()==0 && host.emitted()==0,"Only configuration persists");
        // Removing a prism opens a direct path for its white source.
        l.setBlock(green,Blocks.AIR.defaultBlockState(),3);
        SpectrumNetwork.recalculate(l);
        h.assertTrue(host.strength(2,PrismSpectrum.WHITE)==5 && host.strength(2,2)==0,"Mirror still supplies white");
        for(var p:new BlockPos[]{red.east(3).above(3),green.west(3).above(3),center.above(6)}) {
            l.setBlock(p,Blocks.AIR.defaultBlockState(),3);
            SpectrumNetwork.recalculate(l);
            h.assertTrue(menu.emitted()==Math.min(menu.total(),limit),"Live cap follows loss");
        }
        h.assertTrue(menu.total()==0 && back.beams().isEmpty() && laser.received()==null,"No residual light");
        lens(l,center.above(6),null);
        menu.clickMenuButton(player,WaveCenterMenu.MAX);
        SpectrumNetwork.recalculate(l);
        h.assertTrue(menu.emitted()==13,"Restore full white input");
        l.setBlock(rear.south(),Blocks.STONE.defaultBlockState(),3);
        SpectrumNetwork.recalculate(l);
        h.assertTrue(laser.received()==null,"Output cannot pass through a wall");
        l.setBlock(rear.south(),Blocks.AIR.defaultBlockState(),3);
        menu.clickMenuButton(player,WaveCenterMenu.OFF);
        SpectrumNetwork.recalculate(l);
        h.assertTrue(host.total()==13 && host.emitted()==0 && back.beams().isEmpty(),"Stop while illuminated");
        menu.clickMenuButton(player,3);
        // Link the output back to the left input via a normal port and six mirrors.
        l.setBlock(target,Ae2ts.PHOTOSENSITIVE_PORT.get().defaultBlockState()
                .setValue(PhotosensitivePortBlock.FACING,Direction.NORTH),3);
        SpectrumNetwork.add(l,target);
        lens(l,center.offset(0,0,8),Direction.SOUTH);
        lens(l,center.offset(0,-5,8),Direction.EAST);
        lens(l,center.offset(8,-5,8),Direction.WEST);
        lens(l,center.offset(8,4,8),Direction.SOUTH);
        lens(l,center.offset(8,4,0),Direction.NORTH);
        lens(l,center.offset(8,0,0),Direction.WEST);
        SpectrumNetwork.recalculate(l);
        h.assertTrue(host.loop() && host.total()==13 && host.emitted()==0 && back.beams().isEmpty(),"No self amplification");
        l.setBlock(center.offset(8,4,8),Blocks.AIR.defaultBlockState(),3);
        SpectrumNetwork.recalculate(l);
        h.assertTrue(!host.loop() && host.emitted()==13 && !back.beams().isEmpty(),"Resume after disconnect");
        l.setBlock(center.offset(-3,-2,2),Blocks.AIR.defaultBlockState(),3);
        SpectrumNetwork.recalculate(l);
        h.assertTrue(!host.formed() && host.total()==0 && back.beams().isEmpty() && laser.received()==null,"Broken shell");
        player.setPos(center.north(20).getCenter());
        h.assertTrue(!menu.clickMenuButton(player,0) && host.color()==3,"Remote click denied");
        player.discard();
        h.succeed();
    }
}
