package org.ae2ts.ae2ts.mixin;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.ae2ts.ae2ts.compat.create.VectorKineticNetwork;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A saved remote source must be revalidated after loaded interfaces rebuild the graph. */
@Pseudo
@Mixin(targets="com.simibubi.create.content.kinetics.base.KineticBlockEntity",remap=false)
public abstract class CreateVectorSourceMixin {
    @Unique private boolean ae2ts$remoteSaved;
    @Inject(method="write",at=@At("TAIL"))
    private void save(CompoundTag tag,HolderLookup.Provider registry,boolean packet,CallbackInfo ci){
        var be=(KineticBlockEntity)(Object)this;
        if(!packet && (ae2ts$remoteSaved || be.hasSource() && be.getLevel()!=null && be.getLevel().hasChunkAt(be.source)
                && be.getLevel().getBlockEntity(be.source) instanceof KineticBlockEntity source
                && VectorKineticNetwork.modifier(be,source)!=0))tag.putBoolean("Ae2tsVectorSource",true);
    }
    @Inject(method="read",at=@At("TAIL"))
    private void load(CompoundTag tag,HolderLookup.Provider registry,boolean packet,CallbackInfo ci){
        if(!packet)ae2ts$remoteSaved=tag.getBoolean("Ae2tsVectorSource");
    }
    @Inject(method="tick",at=@At("HEAD"))
    private void validate(CallbackInfo ci){
        var be=(KineticBlockEntity)(Object)this;
        if(!ae2ts$remoteSaved || be.getLevel()==null || be.getLevel().isClientSide || !VectorKineticNetwork.initialized(be.getLevel()))return;
        ae2ts$remoteSaved=false;
        if(!be.hasSource())return;
        var source=be.getLevel().hasChunkAt(be.source)?be.getLevel().getBlockEntity(be.source):null;
        if(!(source instanceof KineticBlockEntity kinetic) || VectorKineticNetwork.modifier(be,kinetic)==0){
            be.detachKinetics();be.removeSource();be.attachKinetics();be.sendData();
        }
    }
}
