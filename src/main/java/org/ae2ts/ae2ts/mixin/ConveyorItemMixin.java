package org.ae2ts.ae2ts.mixin;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ItemEntity.class)
public abstract class ConveyorItemMixin {
    @Inject(method="tick",at=@At("HEAD"))
    private void conveyor(CallbackInfo ci) {
        org.ae2ts.ae2ts.block.ConveyorTransport.move((ItemEntity)(Object)this);
    }
    @Inject(method="tick",at=@At("TAIL"))
    private void queuePosition(CallbackInfo ci){org.ae2ts.ae2ts.block.ConveyorTransport.holdQueue((ItemEntity)(Object)this);}
}
