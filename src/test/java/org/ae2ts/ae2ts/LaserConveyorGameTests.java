package org.ae2ts.ae2ts;

import Item.ModItem;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.lens.*;

@GameTestHolder("ae2ts_molecular") @PrefixGameTestTemplate(false)
public final class LaserConveyorGameTests {
    @GameTest(template="empty",timeoutTicks=80)
    public static void ordinaryBeltsAndOtherItemsPass(GameTestHelper h){
        var l=h.getLevel();var origin=h.absolutePos(new BlockPos(8,22,8));
        for(var c:LaserProcessingCenterStructure.cells(4))l.setBlock(origin.offset(c.pos()),c.state(),3);
        var p=origin.offset(1,1,1);
        for(var input:new ItemStack[]{ModItem.CHIP_SUBSTRATE.toStack(2),ModItem.MECHANICAL_CHIP.toStack(),ModItem.UNFINISHED_SPACETIME_ASSEMBLY.toStack()}){
            var item=new ItemEntity(l,p.getX()+.5,p.getY()+1.8/14.,p.getZ()+.5,input.copy());
            h.assertFalse(LaserConveyorProcessing.hold(item,p),"Only a single substrate can start");
            h.assertTrue(ItemStack.matches(input,item.getItem()),"Other stacks unchanged");
        }
        var item=new ItemEntity(l,p.getX()+.5,p.getY()+1.8/14.,p.getZ()+.5,ModItem.CHIP_SUBSTRATE.toStack());
        l.setBlock(origin,Blocks.AIR.defaultBlockState(),3);
        h.assertFalse(LaserConveyorProcessing.hold(item,p),"Broken factory cannot hold a chip");
        l.setBlock(p.above(),Blocks.AIR.defaultBlockState(),3);
        h.assertFalse(LaserConveyorProcessing.hold(item,p),"Passes an ordinary belt");
        h.succeed();
    }

    // Each prism path terminates in one downward-facing emitter.
    private static void supply(ServerLevel level,BlockPos emitter,Direction dir,int height){
        var turn=emitter.above(height);
        var prism=turn.relative(dir.getOpposite(),8-height).below();
        var mirror=prism.relative(dir.getOpposite(),2);
        var source=mirror.above(3);
        for(var p:new BlockPos[]{source,mirror,turn}){
            level.setBlock(p.east(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
            if(!p.equals(turn))level.setBlock(p.west(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        }
        level.setBlock(source,LensRegistration.LENS.get().defaultBlockState().setValue(GravitationalLensBlock.AXIS,Direction.Axis.X),3);
        var reflect=LensRegistration.SHIMMERING.get().defaultBlockState().setValue(GravitationalLensBlock.AXIS,Direction.Axis.X).setValue(GravitationalLensBlock.FACING,dir);
        level.setBlock(mirror,reflect.setValue(GravitationalLensBlock.MOUNTED,false),3);
        level.setBlock(prism,Ae2ts.TRIANGULAR_PRISM.get().defaultBlockState().setValue(TriangularPrismBlock.FACING,dir),3);
        level.setBlock(turn,reflect.setValue(GravitationalLensBlock.MOUNTED,true),3);
    }

    @GameTest(template="empty",timeoutTicks=160,batch="chip_optics")
    public static void realPrismsBeltsAndPorts(GameTestHelper h){
        runFactory(h,4,true);
    }

    @GameTest(template="empty",timeoutTicks=180,batch="chip_optics")
    public static void skipDarkMiddleStation(GameTestHelper h){
        runFactory(h,5,true);
    }

    @GameTest(template="empty",timeoutTicks=160,batch="chip_optics")
    public static void darkExitCollectsPartiallyFinishedChip(GameTestHelper h){
        runFactory(h,4,false);
    }

    private static void runFactory(GameTestHelper h,int length,boolean lightLast){
        var l=h.getLevel();l.setDayTime(6000);
        // Keep the test lines and their sunlight paths in separate chunks.
        var anchor=h.absolutePos(new BlockPos(5,48,6+(lightLast?(length-4)*32:64)));
        var origin=anchor.east(Math.floorMod(14-anchor.getX(),16));
        var forced=new java.util.ArrayList<net.minecraft.world.level.ChunkPos>();
        for(int x=origin.getX()>>4;x<=(origin.getX()+length-1)>>4;x++){
            for(int z=(origin.getZ()-5)>>4;z<=(origin.getZ()+8)>>4;z++){
                if(l.setChunkForced(x,z,true))forced.add(new net.minecraft.world.level.ChunkPos(x,z));
            }
        }
        for(var c:LaserProcessingCenterStructure.cells(length))l.setBlock(origin.offset(c.pos()),c.state(),3);
        var entry=origin.offset(0,1,1);var exit=entry.east(length-1);
        l.setBlock(entry,l.getBlockState(entry).setValue(PhotosensitivePortBlock.MODE,PhotosensitivePortBlock.Mode.INPUT),3);
        l.setBlock(exit,l.getBlockState(exit).setValue(PhotosensitivePortBlock.MODE,PhotosensitivePortBlock.Mode.OUTPUT),3);
        var first=entry.east().above();var last=exit.west().above();
        supply(l,first,Direction.SOUTH,4);
        if(lightLast)supply(l,last,Direction.NORTH,3);
        var in=(PhotosensitivePortEntity)l.getBlockEntity(entry);
        var out=(PhotosensitivePortEntity)l.getBlockEntity(exit);
        h.runAfterDelay(30,()->{
            SpectrumNetwork.recalculate(l);
            for(int i=1;i<length-1;i++){
                var pos=entry.east(i).above();
                var light=((LaserReceiverEntity)l.getBlockEntity(pos)).received();
                var port=(PhotosensitivePortEntity)l.getBlockEntity(pos.above());
                if(!pos.equals(first) && !(lightLast && pos.equals(last))){
                    h.assertTrue(port.received()==null && light==null,"Unlit station at "+pos);
                    continue;
                }
                h.assertTrue(new SpectrumNetwork.Combined(1,5).equals(port.received()),"Port needs S5 yellow, got "+port.received());
                h.assertTrue(new SpectrumNetwork.Combined(1,4).equals(light),"Emitter needs S4 yellow, got "+light+" at "+pos);
            }
            h.assertTrue(in.handler(Direction.WEST).insertItem(0,ModItem.CHIP_SUBSTRATE.toStack(),false).isEmpty(),"Load substrate");
            long start=l.getGameTime();
            h.succeedWhen(()->{
                h.assertTrue(out.stored()==1,"Expected one output, input="+in.stored()+" output="+out.stored());
                h.assertTrue(in.stored()==0 && l.getGameTime()-start>=(lightLast?40:20),"Each lit station requires full exposure");
                var result=out.handler(Direction.EAST).getStackInSlot(0);
                if(lightLast){
                    h.assertTrue(ItemStack.matches(result,ModItem.MECHANICAL_CHIP.toStack()),"Two lit stations produce one mechanical chip");
                    h.assertTrue(((LaserReceiverEntity)l.getBlockEntity(last)).processingProgress==20,"Last lit station processed the chip");
                }else{
                    var data=result.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY);
                    h.assertTrue(result.is(ModItem.CHIP_SUBSTRATE.get()) && data.copyTag().getInt("MechanicalChipLaserStep")==1,
                            "Unlit exit passes the substrate with its completed step intact");
                }
                for(var chunk:forced)l.setChunkForced(chunk.x,chunk.z,false);
            });
        });
    }
}
