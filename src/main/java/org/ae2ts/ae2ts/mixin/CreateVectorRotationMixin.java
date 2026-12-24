package org.ae2ts.ae2ts.mixin;

import java.util.List;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import org.ae2ts.ae2ts.compat.create.VectorKineticNetwork;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="com.simibubi.create.content.kinetics.RotationPropagator",remap=false)
public abstract class CreateVectorRotationMixin {
    @Inject(method="getPotentialNeighbourLocations",at=@At("RETURN"))
    private static void neighbours(KineticBlockEntity be,CallbackInfoReturnable<List<BlockPos>> cir){
        VectorKineticNetwork.neighbours(be,cir.getReturnValue());
    }
    @Inject(method="getRotationSpeedModifier",at=@At("HEAD"),cancellable=true)
    private static void modifier(KineticBlockEntity from,KineticBlockEntity to,CallbackInfoReturnable<Float> cir){
        float ratio=VectorKineticNetwork.modifier(from,to);if(ratio!=0)cir.setReturnValue(ratio);
    }
    @Inject(method="getConveyedSpeed",at=@At("HEAD"),cancellable=true)
    private static void speed(KineticBlockEntity from,KineticBlockEntity to,CallbackInfoReturnable<Float> cir){
        float ratio=VectorKineticNetwork.modifier(from,to);if(ratio!=0)cir.setReturnValue(from.getTheoreticalSpeed()*ratio);
    }
}
