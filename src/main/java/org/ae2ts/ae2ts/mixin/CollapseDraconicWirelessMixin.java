package org.ae2ts.ae2ts.mixin;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo @Mixin(targets="com.brandon3055.draconicevolution.blocks.energynet.tileentity.TileCrystalWirelessIO",remap=false)
public abstract class CollapseDraconicWirelessMixin {
 @Inject(method="updateEnergyFlow",at=@At("HEAD"),cancellable=true)
 private void stop(CallbackInfo ci){if(CollapseRules.inside(((BlockEntity)(Object)this).getLevel()))ci.cancel();}
}
