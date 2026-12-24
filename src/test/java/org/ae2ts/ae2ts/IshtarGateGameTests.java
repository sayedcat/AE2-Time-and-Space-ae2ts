package org.ae2ts.ae2ts;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.ishtar.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class IshtarGateGameTests {
    @GameTest(template="empty",batch="ishtar",timeoutTicks=400)
    public static void fourDirectionsRealNetworkConstructionAndFailureRefunds(GameTestHelper h){WirelessSchedulerGameTests.network(h,(ap,stock)->{
        var p=WirelessSchedulerGameTests.player(h,ap);var l=h.getLevel();var core=h.absolutePos(new BlockPos(56,110,56));
        try{
            ap.getInternalInventory().setItemDirect(0,appeng.core.definitions.AEItems.WIRELESS_BOOSTER.stack(64));ap.saveChanges();
            var counts=IshtarGateStructure.materials();
            h.assertTrue(IshtarGateStructure.cells().size()==34591&&counts.size()==5,"Exact approved cell and material counts");
            h.assertTrue(counts.get(ConstraintCubeRegistration.TIME.get())==14482,"Time frame count");
            for(int x=(core.getX()-48)>>4;x<=(core.getX()+48)>>4;x++)for(int z=(core.getZ()-48)>>4;z<=(core.getZ()+48)>>4;z++)l.getChunk(x,z);
            h.assertTrue(!IshtarGateStructure.loaded(l,core.above(1000),Direction.NORTH),"Build height rejected");
            h.assertTrue(!IshtarGateStructure.loaded(l,core.east(100000),Direction.NORTH),"Unloaded area rejected without force loading");
            for(var facing:Direction.Plane.HORIZONTAL){
                var aperture=new HashSet<BlockPos>();
                for(var pos:IshtarGateStructure.aperture(core,facing))h.assertTrue(aperture.add(pos),"No duplicate lazy aperture cells");
                h.assertTrue(aperture.size()==7942&&!aperture.contains(core),"Exact lazy aperture and core exclusion "+facing);
                for(int x=-6;x<=6;x++)for(int y=-6;y<=6;y++)for(int z=-23;z<=23;z++){
                    var legacy=core.relative(facing.getCounterClockWise(),x).relative(facing.getOpposite(),z).above(y);
                    h.assertTrue(IshtarGateStructure.position(core,facing,x,y,z).equals(legacy),"Optimized coordinate equals original rotation");
                    h.assertTrue(aperture.contains(legacy)==!legacy.equals(core),"Aperture geometry preserved");
                }
                for(var c:IshtarGateStructure.cells())l.setBlock(c.at(core,facing),Blocks.AIR.defaultBlockState(),2);
                for(var at:IshtarGateStructure.aperture(core,facing))l.setBlock(at,Blocks.AIR.defaultBlockState(),2);
                l.setBlock(core,SilverKeyholeRegistration.BLOCK.get().defaultBlockState().setValue(SilverKeyholeBlock.FACING,facing),3);
                var needs=new LinkedHashMap<Item,Integer>();counts.forEach((block,n)->{if(block!=SilverKeyholeRegistration.BLOCK.get())needs.put(block.asItem(),n);});
                stock.values.clear();needs.forEach(stock::add);
                var first=needs.entrySet().iterator().next();stock.values.remove(appeng.api.stacks.AEItemKey.of(first.getKey()),1);
                int extracts=stock.extracts;
                var hit=new BlockHitResult(core.getCenter(),facing,core,false);
                h.assertTrue(!p.gameMode.useItemOn(p,l,p.getMainHandItem(),InteractionHand.MAIN_HAND,hit).consumesAction(),"Actual ordinary use rejects missing one "+facing);
                h.assertTrue(stock.extracts==extracts&&IshtarGateStructure.cells().stream().filter(c->!c.core()).allMatch(c->l.isEmptyBlock(c.at(core,facing))),"Missing stock changes neither world nor storage");
                stock.add(first.getKey(),1);
                var solid=IshtarGateStructure.cells().stream().filter(c->!c.core()).findFirst().orElseThrow().at(core,facing);
                l.setBlock(solid,Blocks.BEDROCK.defaultBlockState(),2);
                h.assertTrue(!IshtarGateScheduler.build(p,core)&&stock.extracts==extracts&&l.getBlockState(solid).is(Blocks.BEDROCK),"Obstruction preserved before withdrawal");l.removeBlock(solid,false);
                var opening=core.above();l.setBlock(opening,Blocks.STONE.defaultBlockState(),2);
                h.assertTrue(!IshtarGateScheduler.build(p,core)&&stock.extracts==extracts,"Central opening obstruction rejected");l.removeBlock(opening,false);
                stock.onExtract=()->l.setBlock(solid,Blocks.BEDROCK.defaultBlockState(),2);
                h.assertTrue(!IshtarGateScheduler.build(p,core),"Concurrent obstruction interrupts construction");
                for(var e:needs.entrySet())h.assertTrue(stock.get(e.getKey())==e.getValue(),"Unused materials refunded exactly "+e.getKey());l.removeBlock(solid,false);
                h.assertTrue(p.gameMode.useItemOn(p,l,p.getMainHandItem(),InteractionHand.MAIN_HAND,hit).consumesAction(),"Actual ordinary scheduler use builds "+facing);
                h.assertTrue(IshtarGateStructure.matches(l,core,facing),"Real complete structure recognized "+facing);
                stock.values.removeZeros();h.assertTrue(stock.values.isEmpty(),"Exact materials consumed "+facing);
                h.assertTrue(IshtarGateScheduler.build(p,core)&&stock.values.isEmpty(),"Already complete build is free and idempotent");
                l.setBlock(opening,Blocks.STONE.defaultBlockState(),2);h.assertTrue(!IshtarGateStructure.matches(l,core,facing),"Filled opening unforms");l.removeBlock(opening,false);
                l.removeBlock(solid,false);h.assertTrue(!IshtarGateStructure.matches(l,core,facing),"Missing required block unforms");
                for(var c:IshtarGateStructure.cells())l.setBlock(c.at(core,facing),Blocks.AIR.defaultBlockState(),2);
            }
            h.succeed();
        }finally{l.getServer().getPlayerList().remove(p);}
    });}
}

