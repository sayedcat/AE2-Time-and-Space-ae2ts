package org.ae2ts.ae2ts.mixin;
import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo @Mixin(targets="io.github.lounode.ae2cs.common.block.entity.CrystalGrowthChamberBlockEntity",remap=false)
public abstract class HyperCrystalGrowthMixin {
    @Shadow private int workTickCountDown;
    @Inject(method="serverTick",at=@At("HEAD"),require=1)
    private void ae2ts$interval(CallbackInfo ci){if(HyperspacetimeCard.installed(this))workTickCountDown=0;}
    @ModifyArgs(method="serverTick",at=@At(value="INVOKE",target="Lio/github/lounode/ae2cs/common/item/CrystalSeedItem;grow(Lnet/minecraft/world/item/ItemStack;I)Lnet/minecraft/world/item/ItemStack;"),require=1)
    private void ae2ts$grow(Args args){if(HyperspacetimeCard.installed(this)){net.minecraft.world.item.ItemStack stack=args.get(0);args.set(1,Math.max(1,((Number)MachineReflection.call(stack.getItem(),"getOvergrowTick")).intValue()));}}
}
