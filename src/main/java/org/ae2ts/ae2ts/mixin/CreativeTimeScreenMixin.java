package org.ae2ts.ae2ts.mixin;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AmountFormat;
import appeng.client.gui.me.common.MEStorageScreen;
import appeng.core.localization.ButtonToolTips;
import appeng.core.localization.Tooltips;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.storage.CreativeTimeCellTooltip;
import org.ae2ts.ae2ts.storage.CreativeTimeDisplay;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MEStorageScreen.class, remap = false)
public abstract class CreativeTimeScreenMixin {
    @Unique private boolean ae2ts$showCreativeTime(AEKey key, long amount) {
        var menu = ((MEStorageScreen<?>) (Object) this).getMenu();
        return key == TimeKey.INSTANCE && amount == Long.MAX_VALUE
                && menu instanceof CreativeTimeDisplay display && display.ae2ts$hasCreativeTime();
    }

    @WrapOperation(method = "renderSlot", at = @At(value = "INVOKE",
            target = "Lappeng/api/stacks/AEKey;formatAmount(JLappeng/api/stacks/AmountFormat;)Ljava/lang/String;"))
    private String ae2ts$amount(AEKey key, long amount, AmountFormat format, Operation<String> original) {
        if(key instanceof appeng.api.stacks.AEFluidKey)return org.ae2ts.ae2ts.terminal.FluidBucketDisplay.format(amount,format);
        return ae2ts$showCreativeTime(key, amount)
                ? new CreativeTimeCellTooltip(Long.MAX_VALUE).formatAmount(format) : original.call(key, amount, format);
    }

    @WrapOperation(method = "renderGridInventoryEntryTooltip", at = @At(value = "INVOKE",
            target = "Lappeng/core/localization/Tooltips;getAmountTooltip(Lappeng/core/localization/ButtonToolTips;Lappeng/api/stacks/AEKey;J)Lnet/minecraft/network/chat/Component;"))
    private Component ae2ts$fullAmount(ButtonToolTips label, AEKey key, long amount, Operation<Component> original) {
        if(key instanceof appeng.api.stacks.AEFluidKey)return label.text(org.ae2ts.ae2ts.terminal.FluidBucketDisplay.format(amount,AmountFormat.FULL)).withStyle(Tooltips.MUTED_COLOR);
        return ae2ts$showCreativeTime(key, amount)
                ? label.text(new CreativeTimeCellTooltip(Long.MAX_VALUE).formatAmount(AmountFormat.FULL))
                        .withStyle(Tooltips.MUTED_COLOR)
                : original.call(label, key, amount);
    }
}
