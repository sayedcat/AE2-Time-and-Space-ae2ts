package org.ae2ts.ae2ts.lens;

import net.minecraft.core.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.block.Block;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;

public final class LensItem extends BlockItem {
    public LensItem(Block b,Properties p){super(b,p);}
    @Override public InteractionResult useOn(UseOnContext c){
        var d=c.getClickedFace();var l=c.getLevel();var p=c.getClickedPos();
        if(!d.getAxis().isHorizontal()||!l.getBlockState(p).is(ShimmeringSupportRegistration.BLOCK.get())
                ||!l.hasChunkAt(p.relative(d,2))||!l.getBlockState(p.relative(d,2)).is(ShimmeringSupportRegistration.BLOCK.get()))return InteractionResult.FAIL;
        var anchor=p.relative(d);
        if(!l.hasChunkAt(anchor)||!LensBeam.empty(l,anchor))return InteractionResult.FAIL;
        if(c.getPlayer()!=null&&(!c.getPlayer().mayUseItemAt(anchor,d,c.getItemInHand())||!l.mayInteract(c.getPlayer(),anchor)))return InteractionResult.FAIL;
        if(!l.isClientSide){
            var s=getBlock().defaultBlockState().setValue(GravitationalLensBlock.AXIS,d.getAxis()).setValue(GravitationalLensBlock.MOUNTED,false);
            if(getBlock() instanceof ShimmeringLensBlock){
                var facing=c.getHorizontalDirection().getOpposite();
                // The posts are the hinge: choose one of the two directions perpendicular to it.
                if(facing.getAxis()==d.getAxis()){
                    double side=c.getPlayer()==null?0:d.getAxis()==Direction.Axis.X?c.getPlayer().getZ()-anchor.getZ()-.5:c.getPlayer().getX()-anchor.getX()-.5;
                    facing=d.getAxis()==Direction.Axis.X?(side>0?Direction.SOUTH:Direction.NORTH):(side>0?Direction.EAST:Direction.WEST);
                }
                s=s.setValue(GravitationalLensBlock.FACING,facing);
            }
            if(!l.setBlock(anchor,s,3))return InteractionResult.FAIL;
            c.getItemInHand().consume(1,c.getPlayer());
            l.playSound(null,anchor,net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_PLACE,net.minecraft.sounds.SoundSource.BLOCKS,1,1);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public InteractionResult place(BlockPlaceContext c){return InteractionResult.FAIL;}
}
