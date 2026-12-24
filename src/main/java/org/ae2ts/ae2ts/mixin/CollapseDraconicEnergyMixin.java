package org.ae2ts.ae2ts.mixin;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Pseudo @Mixin(targets="com.brandon3055.draconicevolution.blocks.energynet.tileentity.TileCrystalBase",remap=false)
public abstract class CollapseDraconicEnergyMixin {
 @Inject(method="balanceLinkedDevices",at=@At("HEAD"),cancellable=true)
 private void balance(CallbackInfo ci){if(CollapseRules.inside(((BlockEntity)(Object)this).getLevel()))ci.cancel();}
 @Inject(method="modifyEnergyStored",at=@At("HEAD"),cancellable=true)
 private void modify(long amount,CallbackInfo ci){if(CollapseRules.inside(((BlockEntity)(Object)this).getLevel()))ci.cancel();}
}
