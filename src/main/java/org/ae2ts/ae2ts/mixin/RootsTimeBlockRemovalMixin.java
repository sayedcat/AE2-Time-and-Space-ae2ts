package org.ae2ts.ae2ts.mixin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.magic.*;
import org.spongepowered.asm.mixin.*;
@Pseudo @Mixin(targets="mysticmods.roots.block.UseDelegatedBlock",remap=false)
public abstract class RootsTimeBlockRemovalMixin extends Block {
    protected RootsTimeBlockRemovalMixin(Properties p){super(p);}
    @Override public void onRemove(BlockState old,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!level.isClientSide&&!old.is(next.getBlock())&&level.getBlockEntity(pos) instanceof TimeMagicHost h&&h.ae2ts$timeMagic().task&&h instanceof RootsGroveTimeAccess access){
            // Grove materials were already consumed into the native animation's
            // real stored output. Preserve that output when the altar is broken.
            for(var stack:access.ae2ts$stored())TimeMagicNative.capture(h,stack);access.ae2ts$stored().clear();
        }
        super.onRemove(old,level,pos,next,moving);
    }
}
