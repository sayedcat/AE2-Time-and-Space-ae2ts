package org.ae2ts.ae2ts;

import appeng.blockentity.crafting.PatternProviderBlockEntity;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.factory.*;
import org.ae2ts.ae2ts.hollow.*;
import org.ae2ts.ae2ts.provider.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class MegastructureInletGameTests {
    @GameTest(template="empty",batch="providerSeams")
    public static void formedProviderConnectionsAreMutualAndTypeSpecific(GameTestHelper h){
        for(int kind:new int[]{1,2})for(var face:Direction.values()){
            var base=(kind==1?ConstraintCubeRegistration.TIME.get():ConstraintCubeRegistration.SPACE.get()).defaultBlockState();
            var provider=ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get().defaultBlockState().setValue(ConjugatePatternProviderBlock.SHELL,kind);
            var map=new java.util.HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();var right=ConstraintCubeConnections.right(face);
            var view=new net.minecraft.world.level.BlockGetter(){
                public net.minecraft.world.level.block.state.BlockState getBlockState(BlockPos p){return map.getOrDefault(p,Blocks.AIR.defaultBlockState());}
                public net.minecraft.world.level.material.FluidState getFluidState(BlockPos p){return getBlockState(p).getFluidState();}
                public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos p){return null;}
                public int getMinBuildHeight(){return -64;}public int getHeight(){return 384;}
            };
            map.put(BlockPos.ZERO,base);map.put(BlockPos.ZERO.relative(right),provider);
            h.assertTrue((ConstraintCubeConnections.mask(view,BlockPos.ZERO,base,face)&2)!=0,"Constraint rim joins formed provider on six faces");
            h.assertTrue((ConstraintCubeConnections.mask(view,BlockPos.ZERO.relative(right),base,face)&1)!=0,"Provider rim joins constraint reciprocally");
            map.put(BlockPos.ZERO.relative(right),provider.setValue(ConjugatePatternProviderBlock.SHELL,0));
            h.assertTrue(ConstraintCubeConnections.mask(view,BlockPos.ZERO,base,face)==0,"Unformed provider retains seam");
            map.put(BlockPos.ZERO.relative(right),provider.setValue(ConjugatePatternProviderBlock.SHELL,3-kind));
            h.assertTrue(ConstraintCubeConnections.mask(view,BlockPos.ZERO,base,face)==0,"Different shell types retain seam");
        }
        h.succeed();
    }
    @GameTest(template="hollow_empty",batch="inletTime",timeoutTicks=120)
    public static void extendedInletCanPayNetworkTime(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(56,3,56));var facing=Direction.NORTH;
        for(var c:FactoryStructure.cells())level.setBlock(c.at(origin,facing),c.block().defaultBlockState(),3);
        level.setBlock(origin,SpacetimeFactoryNucleusRegistration.BLOCK.get().defaultBlockState(),3);
        var inlet=origin.relative(facing.getCounterClockWise());
        level.setBlock(inlet,ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get().defaultBlockState(),3);
        level.setBlock(inlet.north(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        h.runAtTickTime(40,()->{
            var provider=(PatternProviderBlockEntity)level.getBlockEntity(inlet);
            h.assertTrue(provider.getMainNode().isActive(),"Extended inlet has powered network");
            h.assertTrue(org.ae2ts.ae2ts.storage.TimeNetworkAccess.interfaceSource(new appeng.me.helpers.MachineSource(provider)),"Extended formed inlet can pay time-cell recipe fees");
            level.setBlock(origin.above(6),Blocks.AIR.defaultBlockState(),3);
            h.assertFalse(org.ae2ts.ae2ts.storage.TimeNetworkAccess.interfaceSource(new appeng.me.helpers.MachineSource(provider)),"Unformed provider cannot access restricted time cells");h.succeed();
        });
    }
    @GameTest(template="hollow_empty",batch="inletCombinations",timeoutTicks=240)
    public static void allOrientationsVariantsAndIndependentMenus(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(72,3,72));var player=GameTestPlayers.create(h);
        Block[] variants={null,ConjugatePatternProviderRegistration.BLOCK.get(),ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get()};
        try{for(boolean large:new boolean[]{false,true})for(var facing:Direction.Plane.HORIZONTAL){
            if(large){for(var c:HollowStructure.cells())level.setBlock(c.at(origin,facing),c.block().defaultBlockState(),3);level.setBlock(origin,GeometricDeconstructionCubeRegistration.BLOCK.get().defaultBlockState().setValue(HollowBlock.FACING,facing),3);}
            else{for(var c:FactoryStructure.cells())level.setBlock(c.at(origin,facing),c.block().defaultBlockState(),3);level.setBlock(origin,SpacetimeFactoryNucleusRegistration.BLOCK.get().defaultBlockState().setValue(SpacetimeFactoryNucleusBlock.FACING,facing),3);}
            for(Block left:variants)for(Block right:variants){
                Block filler=large?ConstraintCubeRegistration.SPACE.get():ConstraintCubeRegistration.TIME.get();
                level.setBlock(origin.relative(facing.getCounterClockWise(),-1),(left==null?filler:left).defaultBlockState(),3);
                level.setBlock(origin.relative(facing.getCounterClockWise(),1),(right==null?filler:right).defaultBlockState(),3);
                boolean expected=left!=null||right!=null;
                boolean formed=large?((HollowBlockEntity)level.getBlockEntity(origin)).formed():((FactoryBlockEntity)level.getBlockEntity(origin)).formed();
                h.assertTrue(formed==expected,"Formation with "+left+" / "+right+" facing "+facing+" cube="+large);
                for(int side:new int[]{-1,1}){
                    var pos=origin.relative(facing.getCounterClockWise(),side);
                    if(!(level.getBlockEntity(pos) instanceof PatternProviderBlockEntity provider))continue;
                    h.assertTrue(((ConjugatePatternProviderLogic)provider.getLogic()).refreshFactoryMode(),"Both inlet types belong to formed structure");
                    h.assertTrue(provider.getBlockState().getValue(ConjugatePatternProviderBlock.SHELL)==(large?2:1),"Correct formed shell type");
                    player.setPos(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5);
                    level.getBlockState(pos).useWithoutItem(level,player,new net.minecraft.world.phys.BlockHitResult(pos.getCenter(),facing,pos,false));
                    h.assertTrue(player.containerMenu.getType()==(provider instanceof ExtendedConjugatePatternProviderBlockEntity?ConjugatePatternProviderRegistration.EXTENDED_MENU.get():ConjugatePatternProviderRegistration.MENU.get()),"Each inlet opens its own real menu");
                    var menu=(ConjugatePatternProviderMenu)player.containerMenu;
                    h.assertTrue(menu.isStructureInlet()&&!menu.getSlots(ConjugatePatternProviderMenu.MACHINE_MARKER).getFirst().isActive(),"Formed provider hides marker control");
                    boolean mode=menu.isNetworkBridge();menu.toggleProviderMode();h.assertTrue(menu.isNetworkBridge()==mode,"Hidden mode action rejected on server");
                    player.closeContainer();
                }
                if(expected){
                    // The scheduler must retain both variant and exact entity/inventory identity.
                    if(large){var be=(HollowBlockEntity)level.getBlockEntity(origin);for(var c:HollowStructure.buildCells(be.blueprint(),level,origin,facing))if(HollowStructure.inlet(c))h.assertTrue(level.getBlockState(c.at(origin,facing)).is(c.block()),"Hollow scheduler retains inlet variant");}
                    else{for(var c:FactoryStructure.buildCells(level,origin,facing))if(FactoryStructure.inlet(c))h.assertTrue(level.getBlockState(c.at(origin,facing)).is(c.block()),"Nucleus scheduler retains inlet variant");}
                }
            }
            // A third provider in a non-inlet blueprint cell invalidates the structure.
            for(int side:new int[]{-1,1})level.setBlock(origin.relative(facing.getCounterClockWise(),side),ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get().defaultBlockState(),3);
            var third=origin.relative(facing.getCounterClockWise(),2);var old=level.getBlockState(third);level.setBlock(third,ConjugatePatternProviderRegistration.BLOCK.get().defaultBlockState(),3);
            h.assertFalse(large?((HollowBlockEntity)level.getBlockEntity(origin)).formed():((FactoryBlockEntity)level.getBlockEntity(origin)).formed(),"Third structural provider rejected");level.setBlock(third,old,3);
            if(large)for(var c:HollowStructure.cells())level.setBlock(c.at(origin,facing),Blocks.AIR.defaultBlockState(),3);
            else for(var c:FactoryStructure.cells())level.setBlock(c.at(origin,facing),Blocks.AIR.defaultBlockState(),3);
        }h.succeed();}finally{level.getServer().getPlayerList().remove(player);}
    }
}
