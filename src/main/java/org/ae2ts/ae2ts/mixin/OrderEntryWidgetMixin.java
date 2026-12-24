package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.widgets.ConfirmableTextField;
import appeng.client.gui.widgets.NumberEntryWidget;
import appeng.client.gui.NumberEntryType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.crafting.amount.OrderAmount;
import org.ae2ts.ae2ts.crafting.amount.OrderEntryWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = NumberEntryWidget.class, remap = false)
public abstract class OrderEntryWidgetMixin implements OrderEntryWidget {
    @Shadow @Final private ConfirmableTextField textField;
    @Shadow @Final private int normalTextColor;
    @Shadow @Final private int errorTextColor;
    @Shadow private NumberEntryType type;
    @Shadow private Runnable onConfirm;
    @Unique private boolean ae2ts$orderEntry;

    @Override public void ae2ts$enableOrderEntry() {
        ae2ts$orderEntry = true;
        textField.setMaxLength(OrderAmount.MAX_INPUT_LENGTH);
        textField.setOnConfirm(() -> {
            if (type.amountPerUnit() != 1) {
                if (onConfirm != null && ((NumberEntryWidget)(Object)this).getLongValue().isPresent()) onConfirm.run();
                return;
            }
            try { ae2ts$orderAmount(); if (onConfirm != null) onConfirm.run(); }
            catch (IllegalArgumentException invalid) { /* Keep invalid input editable. */ }
        });
    }
    @Override public String ae2ts$orderText() { return textField.getValue(); }
    @Override public void ae2ts$setOrderText(String text) { textField.setValue(text); }

    @Inject(method = "getLongValue", at = @At("HEAD"), cancellable = true)
    private void parseOrder(CallbackInfoReturnable<OptionalLong> cir) {
        if (!ae2ts$orderEntry || type.amountPerUnit() != 1) return;
        try { cir.setReturnValue(ae2ts$orderAmount().asLong()); }
        catch (IllegalArgumentException invalid) { cir.setReturnValue(OptionalLong.empty()); }
    }

    @Inject(method = "getValueInternal", at = @At("HEAD"), cancellable = true)
    private void arithmeticValue(CallbackInfoReturnable<Optional<BigDecimal>> cir) {
        if (!ae2ts$orderEntry || type.amountPerUnit() != 1) return;
        try {
            var value = ae2ts$orderAmount().asLong();
            cir.setReturnValue(value.isPresent() ? Optional.of(BigDecimal.valueOf(value.getAsLong())) : Optional.empty());
        } catch (IllegalArgumentException invalid) { cir.setReturnValue(Optional.empty()); }
    }

    @Inject(method = "validate", at = @At("HEAD"), cancellable = true)
    private void validateOrder(CallbackInfo ci) {
        if (!ae2ts$orderEntry || type.amountPerUnit() != 1) return;
        try {
            var value = ae2ts$orderAmount();
            textField.setTextColor(normalTextColor);
            textField.setTooltipMessage(List.of(Component.literal("= " + value.tooltipDisplay())));
        } catch (IllegalArgumentException invalid) {
            textField.setTextColor(errorTextColor);
            textField.setTooltipMessage(List.of(Component.translatable("gui.ae2ts.order.invalid")));
        }
        ci.cancel();
    }

    @Inject(method = "addQty", at = @At("HEAD"), cancellable = true)
    private void avoidTruncatingLargeOrder(long delta, CallbackInfo ci) {
        if (!ae2ts$orderEntry || type.amountPerUnit() != 1) return;
        ci.cancel();
        try {
            var current = ae2ts$orderAmount();
            // Bounded expansion covers normal button edits without applying AE's old int cap.
            var value = current.toBigInteger(128);
            var next = value.add(java.math.BigInteger.valueOf(delta));
            if (value.equals(java.math.BigInteger.ONE) && delta > 1) next = next.subtract(java.math.BigInteger.ONE);
            if (next.signum() <= 0) next = java.math.BigInteger.ONE;
            String replacement = next.toString();
            OrderAmount.parse(replacement);
            textField.setValue(replacement);
        } catch (IllegalArgumentException invalid) { /* An unexpanded power remains intact. */ }
    }
}
