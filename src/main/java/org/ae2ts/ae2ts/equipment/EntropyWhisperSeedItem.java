package org.ae2ts.ae2ts.equipment;

import appeng.core.definitions.AEBlocks;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.motherrock.TimeCrystalMotherRockRegistration;

public final class EntropyWhisperSeedItem extends Item {
    public EntropyWhisperSeedItem(Properties properties){super(properties);}
    public static Block converted(BlockState state){
        if(state.is(AEBlocks.FLAWLESS_BUDDING_QUARTZ.block()))return TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_FLAWED.get();
        if(state.is(AEBlocks.FLAWED_BUDDING_QUARTZ.block()))return TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_CRACKED.get();
        if(state.is(AEBlocks.CHIPPED_BUDDING_QUARTZ.block()))return TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_DAMAGED.get();
        if(state.is(AEBlocks.DAMAGED_BUDDING_QUARTZ.block()))return AEBlocks.FLUIX_BLOCK.block();
        return null;
    }
    @Override public InteractionResult useOn(UseOnContext context){
        var level=context.getLevel();var pos=context.getClickedPos();var player=context.getPlayer();var stack=context.getItemInHand();
        if(player==null||!player.isAlive()||player.isSpectator()||stack.isEmpty())return InteractionResult.PASS;
        if(!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,context.getClickedFace(),stack))return InteractionResult.FAIL;
        var before=level.getBlockState(pos);var target=converted(before);
        if(target==null)return InteractionResult.PASS;
        if(level.isClientSide())return InteractionResult.SUCCESS;
        if(!level.setBlockAndUpdate(pos,target.defaultBlockState()))return InteractionResult.FAIL;
        if(!player.getAbilities().instabuild)stack.shrink(1);
        level.playSound(null,pos,net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,net.minecraft.sounds.SoundSource.BLOCKS,.7f,1.15f);
        return InteractionResult.CONSUME;
    }
}
