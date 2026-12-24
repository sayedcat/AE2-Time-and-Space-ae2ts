package org.ae2ts.ae2ts.provider;

import appeng.block.crafting.PatternProviderBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

public final class ConjugatePatternProviderBlock extends PatternProviderBlock {
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty SHELL=
            net.minecraft.world.level.block.state.properties.IntegerProperty.create("constraint_shell",0,2);
    public static net.minecraft.world.level.block.Block shell(BlockState state){
        int kind=state.hasProperty(SHELL)?state.getValue(SHELL):0;
        return kind==1?org.ae2ts.ae2ts.block.ConstraintCubeRegistration.TIME.get():kind==2?org.ae2ts.ae2ts.block.ConstraintCubeRegistration.SPACE.get():null;
    }
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        // AE2 exposes only a no-argument constructor. Set the harvest requirement
        // before Block's constructor creates states and snapshots these properties.
        properties.requiresCorrectToolForDrops();
        super.createBlockStateDefinition(builder);
        builder.add(SHELL);
    }
}
