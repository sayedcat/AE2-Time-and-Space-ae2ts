package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.magic.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import owmii.powah.lib.block.AbstractTickableTile;

@Pseudo @Mixin(targets="owmii.powah.block.energizing.EnergizingOrbTile",remap=false)
public abstract class PowahOrbMixin extends AbstractTickableTile implements TimeMagicHost {
    protected PowahOrbMixin(BlockEntityType<?> type,BlockPos pos,BlockState state){super(type,pos,state);}
    @Unique private TimeMagicState ae2ts$magic;
    public TimeMagicState ae2ts$timeMagic(){
        if(ae2ts$magic==null)ae2ts$magic=new TimeMagicState(this);
        return ae2ts$magic;
    }
    @Inject(method="writeSync",at=@At("RETURN"))
    private void ae2ts$save(CompoundTag tag,HolderLookup.Provider r,CallbackInfoReturnable<CompoundTag> ci){
        if(ae2ts$magic!=null && ae2ts$magic.infiltrated)ae2ts$magic.write(ci.getReturnValue(),r,level!=null&&level.isClientSide);
    }
    @Inject(method="readSync",at=@At("TAIL"))
    private void ae2ts$load(CompoundTag tag,HolderLookup.Provider r,CallbackInfo ci){
        if(tag.contains("Ae2tsTimeMagic"))ae2ts$timeMagic().read(tag,r,tag.getBoolean("#c")||level!=null&&level.isClientSide);
    }
    @Override public void tick(){
        super.tick();
        if(ae2ts$magic!=null && ae2ts$magic.installed() && level!=null && !level.isClientSide)
            PowahTimeAdapter.tick(this);
    }
    @Override public void setRemoved(){if(ae2ts$magic!=null)ae2ts$magic.destroy();super.setRemoved();}
    @Override public void onChunkUnloaded(){if(ae2ts$magic!=null)ae2ts$magic.destroy();super.onChunkUnloaded();}
    @Override public void onRemoved(net.minecraft.world.level.Level l,BlockState old,BlockState next,boolean moving){
        if(!old.is(next.getBlock())&&ae2ts$magic!=null)ae2ts$magic.drops();
        super.onRemoved(l,old,next,moving);
    }
}
