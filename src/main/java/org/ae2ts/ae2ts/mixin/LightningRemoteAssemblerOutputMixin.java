package org.ae2ts.ae2ts.mixin;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.KeyCounter;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.provider.RemoteAssemblerOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.moakiee.ae2lt.blockentity.PigmeeMolecularAssemblerBlockEntity", remap = false)
public abstract class LightningRemoteAssemblerOutputMixin {
    @Unique private boolean ae2ts$remoteOutput;

    @Inject(method = "pushPattern", at = @At("RETURN"))
    private void rememberRoute(IPatternDetails pattern, KeyCounter[] inputs, Direction face,
            CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) ae2ts$remoteOutput = RemoteAssemblerOutput.isRemoteDispatch();
    }

    @Inject(method = "pushTo", at = @At("HEAD"), cancellable = true)
    private void retainRemoteProduct(ItemStack output, Direction face, CallbackInfoReturnable<ItemStack> cir) {
        if (ae2ts$remoteOutput) cir.setReturnValue(output);
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void saveRoute(CompoundTag data, HolderLookup.Provider registries, CallbackInfo ci) {
        data.putBoolean("Ae2tsRemoteOutput", ae2ts$remoteOutput);
    }

    @Inject(method = "loadTag", at = @At("TAIL"))
    private void loadRoute(CompoundTag data, HolderLookup.Provider registries, CallbackInfo ci) {
        ae2ts$remoteOutput = data.getBoolean("Ae2tsRemoteOutput");
    }
}
