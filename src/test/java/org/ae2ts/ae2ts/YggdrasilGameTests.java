package org.ae2ts.ae2ts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.yggdrasil.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class YggdrasilGameTests {
    @GameTest(template="empty",timeoutTicks=100)
    public static void yggdrasilFiveRealBlockItemsAndDrops(GameTestHelper h){
        int i=0;
        for(var item:YggdrasilRegistration.ITEMS){
            var stack=item.toStack();var block=((BlockItem)stack.getItem()).getBlock();var p=new BlockPos(1+i++,1,1);
            h.setBlock(p.below(),Blocks.DIRT);h.setBlock(p,block);
            h.assertTrue(stack.getMaxStackSize()==64,"Default stack size");
            var drops=Block.getDrops(block.defaultBlockState(),h.getLevel(),h.absolutePos(p),h.getLevel().getBlockEntity(h.absolutePos(p)));
            h.assertTrue(drops.size()==1&&drops.getFirst().is(item.get())&&drops.getFirst().getCount()==1,"Exact self drop "+item.getId());
            var restored=ItemStack.parseOptional(h.getLevel().registryAccess(),(net.minecraft.nbt.CompoundTag)stack.save(h.getLevel().registryAccess()));
            h.assertTrue(ItemStack.matches(stack,restored),"Item save/load "+item.getId());
        }h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void yggdrasilSaplingSoilAndNoGrowth(GameTestHelper h){
        var pos=new BlockPos(2,1,2);h.setBlock(pos.below(),Blocks.DIRT);h.setBlock(pos,YggdrasilRegistration.SAPLING.get());
        var state=h.getBlockState(pos);h.assertTrue(state.canSurvive(h.getLevel(),h.absolutePos(pos)),"Dirt supports sapling");
        h.assertTrue(!(state.getBlock() instanceof BonemealableBlock),"No undefined bone-meal giant-tree generation");
        h.assertTrue(state.getCollisionShape(h.getLevel(),h.absolutePos(pos)).isEmpty(),"Plant has no collision");
        for(int i=0;i<100;i++)state.randomTick(h.getLevel(),h.absolutePos(pos),h.getLevel().random);
        h.assertTrue(h.getBlockState(pos).is(YggdrasilRegistration.SAPLING.get()),"No random tree generation");
        h.setBlock(pos.below(),Blocks.STONE);h.assertTrue(!state.canSurvive(h.getLevel(),h.absolutePos(pos)),"Stone rejects sapling");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void yggdrasilWoodAxesAndTags(GameTestHelper h){
        var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        for(var block:java.util.List.of(YggdrasilRegistration.LOG.get(),YggdrasilRegistration.ROOT.get())){
            for(var direction:Direction.values()){
                var pos=h.absolutePos(new BlockPos(3,1,3));
                var context=new BlockPlaceContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(block),new BlockHitResult(Vec3.atCenterOf(pos),direction,pos,false));
                h.assertTrue(block.getStateForPlacement(context).getValue(RotatedPillarBlock.AXIS)==direction.getAxis(),"Pillar follows placement axis");
            }
            h.assertTrue(block.defaultBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE),"Axe material tag");
        }
        h.assertTrue(YggdrasilRegistration.LOG.get().defaultBlockState().is(net.minecraft.tags.BlockTags.LOGS),"Leaf support log tag");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void yggdrasilLeavesPersistentAndWaterlogged(GameTestHelper h){
        var leaves=YggdrasilRegistration.LEAVES.get();var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var pos=new BlockPos(3,1,3);h.setBlock(pos,Blocks.WATER);
        var absolute=h.absolutePos(pos);
        var context=new BlockPlaceContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(leaves),new BlockHitResult(Vec3.atCenterOf(absolute),Direction.UP,absolute,false));
        var state=leaves.getStateForPlacement(context);
        h.assertTrue(state.getValue(LeavesBlock.PERSISTENT)&&state.getValue(LeavesBlock.WATERLOGGED),"Player placed leaves persistent and waterlogged");
        h.setBlock(pos,state);for(int i=0;i<100;i++)state.randomTick(h.getLevel(),absolute,h.getLevel().random);
        h.assertTrue(h.getBlockState(pos).is(leaves),"Decorative player leaves do not decay");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void yggdrasilHeartcoreStatelessSaveAndCollision(GameTestHelper h){
        var p=new BlockPos(3,1,3);var block=YggdrasilRegistration.HEARTCORE.get();h.setBlock(p,block);
        var be=(YggdrasilHeartcoreBlockEntity)h.getBlockEntity(p);var state=be.getBlockState();
        h.assertTrue(state.getCollisionShape(h.getLevel(),be.getBlockPos()).bounds().equals(new AABB(0,0,0,1,1,1)),"Full cube collision stable");
        h.assertTrue(state.getRenderShape()==RenderShape.ENTITYBLOCK_ANIMATED,"Only custom moving shell rendered");
        h.assertTrue(block.getTicker(h.getLevel(),state,YggdrasilRegistration.HEART_ENTITY.get())==null,"No server animation ticker");
        var saved=be.saveWithFullMetadata(h.getLevel().registryAccess());
        var loaded=net.minecraft.world.level.block.entity.BlockEntity.loadStatic(be.getBlockPos(),state,saved,h.getLevel().registryAccess());
        h.assertTrue(loaded instanceof YggdrasilHeartcoreBlockEntity,"Native BE save/load");
        h.assertTrue(HeartcorePulse.pulse(.2)>HeartcorePulse.pulse(.36)&&HeartcorePulse.pulse(.36)>.5&&HeartcorePulse.pulse(.8)<.001,"Strong weak rest rhythm");
        for(int i=0;i<400;i++){double t=i/400.0;h.assertTrue(Math.abs(HeartcorePulse.horizontal(t)-1)<.04&&Math.abs(HeartcorePulse.vertical(t)-1)<.03,"Bounded visual deformation");}
        h.succeed();
    }
}
