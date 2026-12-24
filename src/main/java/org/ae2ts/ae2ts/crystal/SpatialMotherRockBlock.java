package org.ae2ts.ae2ts.crystal;

import appeng.decorative.solid.BuddingCertusQuartzBlock;
import net.minecraft.Util;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.ae2ts.ae2ts.dimension.TimeCollapseDimension;

public final class SpatialMotherRockBlock extends Block {
    private record Selection(ServerLevel level,BlockPos pos) {}
    private static final ThreadLocal<Selection> NATURAL = new ThreadLocal<>();
    public SpatialMotherRockBlock(Properties properties){super(properties);}

    /** The server chunk random-tick call site supplies this scope, never an accelerator ticker. */
    public static void naturalTick(ServerLevel level,BlockPos pos,Runnable tick){
        var previous=NATURAL.get();NATURAL.set(new Selection(level,pos.immutable()));
        try{tick.run();}finally{if(previous==null)NATURAL.remove();else NATURAL.set(previous);}
    }
    @Override public void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
        var selection=NATURAL.get();
        if(selection==null||selection.level()!=level||!selection.pos().equals(pos)
                ||!level.dimension().equals(TimeCollapseDimension.KEY)||!level.getBlockState(pos).is(this))return;
        // Consume the selected natural call before any world callbacks can re-enter it.
        NATURAL.remove();
        if(random.nextInt(BuddingCertusQuartzBlock.GROWTH_CHANCE)!=0)return;
        var direction=Util.getRandom(Direction.values(),random);var targetPos=pos.relative(direction);
        if(!level.hasChunkAt(targetPos))return;
        var target=level.getBlockState(targetPos);Block next=null;
        if(BuddingCertusQuartzBlock.canClusterGrowAtState(target))next=SpatialCrystalRegistration.BUD.get();
        else if(target.hasProperty(AmethystClusterBlock.FACING)&&target.getValue(AmethystClusterBlock.FACING)==direction){
            if(target.is(SpatialCrystalRegistration.BUD.get()))next=SpatialCrystalRegistration.SEEDLING.get();
            else if(target.is(SpatialCrystalRegistration.SEEDLING.get()))next=SpatialCrystalRegistration.PLANT.get();
            else if(target.is(SpatialCrystalRegistration.PLANT.get()))next=SpatialCrystalRegistration.CLUSTER.get();
        }
        if(next!=null)level.setBlockAndUpdate(targetPos,next.defaultBlockState().setValue(AmethystClusterBlock.FACING,direction)
                .setValue(AmethystClusterBlock.WATERLOGGED,target.getFluidState().getType()==Fluids.WATER));
    }
}
