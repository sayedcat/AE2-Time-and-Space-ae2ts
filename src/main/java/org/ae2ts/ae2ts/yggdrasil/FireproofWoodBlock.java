package org.ae2ts.ae2ts.yggdrasil;
import net.minecraft.core.*;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
public final class FireproofWoodBlock extends RotatedPillarBlock {
    public FireproofWoodBlock(Properties properties){super(properties);}
    @Override public int getFlammability(BlockState s,BlockGetter l,BlockPos p,Direction d){return 0;}
    @Override public int getFireSpreadSpeed(BlockState s,BlockGetter l,BlockPos p,Direction d){return 0;}
    @Override public boolean ignitedByLava(net.minecraft.world.level.block.state.BlockState s,net.minecraft.world.level.BlockGetter l,net.minecraft.core.BlockPos p,net.minecraft.core.Direction d){return false;}
}
