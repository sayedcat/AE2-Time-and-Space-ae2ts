package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import de.ellpeck.naturesaura.blocks.tiles.BlockEntityImpl;
import org.ae2ts.ae2ts.compat.magic.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo @Mixin(targets="de.ellpeck.naturesaura.blocks.tiles.BlockEntityNatureAltar",remap=false)
public abstract class NatureTimeAltarMixin extends BlockEntityImpl implements TimeMagicHost {
    protected NatureTimeAltarMixin(BlockEntityType<?> t,BlockPos p,BlockState s){super(t,p,s);}
    @Unique private TimeMagicState ae2ts$magic;
    public TimeMagicState ae2ts$timeMagic(){if(ae2ts$magic==null)ae2ts$magic=new TimeMagicState(this);return ae2ts$magic;}
    @Inject(method="writeNBT",at=@At("TAIL")) private void magicSave(CompoundTag tag,SaveType type,HolderLookup.Provider r,CallbackInfo ci){
        if(type==SaveType.BLOCK)return;
        var state=ae2ts$timeMagic();state.write(tag,r,type==SaveType.SYNC);
        // Native loadStatic has no level yet and leaves its holder unbound. Keep
        // the native timer serializable even if another save happens offline.
        if(type==SaveType.TILE&&state.task&&!state.completed){tag.putString("recipe",state.recipe);tag.putInt("timer",((NatureTimeAltarMixinAccess)this).ae2ts$timer());}
    }
    @Inject(method="readNBT",at=@At("TAIL")) private void magicLoad(CompoundTag tag,SaveType type,HolderLookup.Provider r,CallbackInfo ci){if(type!=SaveType.BLOCK)ae2ts$timeMagic().read(tag,r,type==SaveType.SYNC);}
    @Override public void setRemoved(){ae2ts$timeMagic().destroy();super.setRemoved();}
    @Override public void onChunkUnloaded(){ae2ts$timeMagic().destroy();super.onChunkUnloaded();}
    @Inject(method="tick",at=@At("HEAD"),cancellable=true) private void before(CallbackInfo ci){if(!TimeMagicNative.beforeTick(this))ci.cancel();}
    @Inject(method="tick",at=@At("TAIL")) private void after(CallbackInfo ci){if(level!=null&&!level.isClientSide)NatureTimeAdapter.afterTick(this);}
}
