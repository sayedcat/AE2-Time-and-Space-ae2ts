package org.ae2ts.ae2ts.mixin;

import appeng.api.util.KeyTypeSelection;
import appeng.parts.reporting.AbstractTerminalPart;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.ae2ts.ae2ts.compat.faa.EssenceKeyType;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AbstractTerminalPart.class, remap = false)
public abstract class ForbiddenEssenceTerminalMigrationMixin {
    @Unique private static final String AE2TS_ESSENCE_KNOWN = "Ae2tsEssenceTypeKnown";
    @Shadow @Final private KeyTypeSelection keyTypeSelection;

    @Inject(method = "readFromNBT", at = @At("RETURN"))
    private void revealNewType(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (!tag.getBoolean(AE2TS_ESSENCE_KNOWN))
            keyTypeSelection.setEnabled(EssenceKeyType.INSTANCE, true);
        if(!tag.getBoolean("Ae2tsForgeUpgradeKnown"))keyTypeSelection.setEnabled(org.ae2ts.ae2ts.compat.faa.ForgeUpgradeKey.TYPE,true);
    }

    @Inject(method = "writeToNBT", at = @At("RETURN"))
    private void rememberType(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        tag.putBoolean(AE2TS_ESSENCE_KNOWN, true);tag.putBoolean("Ae2tsForgeUpgradeKnown",true);
    }
}
