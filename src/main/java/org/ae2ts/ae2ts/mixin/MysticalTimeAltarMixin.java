package org.ae2ts.ae2ts.mixin;
import com.blakebr0.cucumber.tileentity.BaseInventoryTileEntity;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.mystical.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo @Mixin(targets={"com.blakebr0.mysticalagriculture.tileentity.InfusionAltarTileEntity","com.blakebr0.mysticalagriculture.tileentity.AwakeningAltarTileEntity"},remap=false)
public abstract class MysticalTimeAltarMixin extends BaseInventoryTileEntity implements TimeAltarHost {
    protected MysticalTimeAltarMixin(BlockEntityType<?> type,BlockPos pos,BlockState state){super(type,pos,state);}
    @Shadow(remap=false) private int progress;
    @Unique private TimeAltarState ae2ts$altar;
    public TimeAltarState ae2ts$timeAltar(){if(ae2ts$altar==null)ae2ts$altar=new TimeAltarState(this);return ae2ts$altar;}
    public void ae2ts$progress(int n){progress=n;}
    @Inject(method="saveAdditional",at=@At("TAIL")) private void save(CompoundTag tag,HolderLookup.Provider registries,CallbackInfo ci){ae2ts$timeAltar().write(tag,registries,level!=null&&level.isClientSide);}
    @Inject(method="loadAdditional",at=@At("TAIL")) private void load(CompoundTag tag,HolderLookup.Provider registries,CallbackInfo ci){ae2ts$timeAltar().read(tag,registries,level!=null&&level.isClientSide);}
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){var tag=super.getUpdateTag(registries);ae2ts$timeAltar().write(tag,registries,true);return tag;}
    @Override public void setRemoved(){ae2ts$timeAltar().destroy();super.setRemoved();}
    @Override public void onChunkUnloaded(){ae2ts$timeAltar().destroy();super.onChunkUnloaded();}
}
