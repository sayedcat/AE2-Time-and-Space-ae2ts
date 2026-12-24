package org.ae2ts.ae2ts.mixin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.draconic.TimeFusionHost;
import org.spongepowered.asm.mixin.*;
@Pseudo @Mixin(targets="com.brandon3055.draconicevolution.blocks.machines.FusionCraftingCore",remap=false)
public abstract class DraconicTimeFusionBlockMixin extends Block {
    protected DraconicTimeFusionBlockMixin(Properties p){super(p);}
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!state.is(next.getBlock())&&level.getBlockEntity(pos) instanceof TimeFusionHost h)h.ae2ts$timeFusion().drops();
        super.onRemove(state,level,pos,next,moving);
    }
}
