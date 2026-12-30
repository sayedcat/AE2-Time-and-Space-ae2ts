package org.ae2ts.ae2ts.mixin;

import appeng.api.client.AEKeyRendering;
import appeng.client.gui.me.crafting.CraftConfirmTableRenderer;
import appeng.core.localization.GuiText;
import appeng.menu.me.crafting.CraftingPlanSummaryEntry;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.crafting.amount.ExactPlanSummary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.ArrayList;
import java.util.List;

@Mixin(value = CraftConfirmTableRenderer.class, remap = false)
public abstract class ExactConfirmTableMixin {
    @Inject(method = "getEntryDescription(Lappeng/menu/me/crafting/CraftingPlanSummaryEntry;)Ljava/util/List;", at = @At("HEAD"), cancellable = true)
    private void exactDescription(CraftingPlanSummaryEntry entry, CallbackInfoReturnable<List<Component>> cir) {
        if (entry instanceof ExactPlanSummary.Entry exact) cir.setReturnValue(lines(exact).stream().map(line -> {
            var font = net.minecraft.client.Minecraft.getInstance().font;
            String value = line.getString();
            return font.width(value) <= 90 ? line : Component.literal(font.plainSubstrByWidth(value,80) + "…");
        }).toList());
    }
    @Inject(method = "getEntryTooltip(Lappeng/menu/me/crafting/CraftingPlanSummaryEntry;)Ljava/util/List;", at = @At("HEAD"), cancellable = true)
    private void exactTooltip(CraftingPlanSummaryEntry entry, CallbackInfoReturnable<List<Component>> cir) {
        if (entry instanceof ExactPlanSummary.Entry exact) {
            var text = new ArrayList<>(AEKeyRendering.getTooltip(entry.getWhat()));
            text.addAll(lines(exact));
            if (exact.infiniteCompletion && exact.missing.signum() > 0) {
                for (int i=0;i<text.size();i++) if (text.get(i).equals(GuiText.Missing.text(exact.missing.display())))
                    text.set(i,text.get(i).copy().append(Component.translatable("gui.ae2ts.order.infinite_completion")));
            }
            cir.setReturnValue(text);
        }
    }
    @Inject(method = "getEntryOverlayColor(Lappeng/menu/me/crafting/CraftingPlanSummaryEntry;)I", at = @At("HEAD"), cancellable = true)
    private void exactOverlay(CraftingPlanSummaryEntry entry, CallbackInfoReturnable<Integer> cir) {
        if (entry instanceof ExactPlanSummary.Entry exact) cir.setReturnValue(exact.missing.signum() > 0 && !exact.infiniteCompletion ? 0x1AFF0000 : 0);
    }
    private static List<Component> lines(ExactPlanSummary.Entry row) {
        var text = new ArrayList<Component>();
        if(row.memoryCrafting)text.add(Component.translatable("gui.ae2ts.chronology.memory_crafting"));
        if (row.stored.signum()>0) text.add(GuiText.FromStorage.text(row.stored.display()));
        if (row.missing.signum()>0) text.add(GuiText.Missing.text(row.missing.display()));
        if (row.crafting.signum()>0) text.add(GuiText.ToCraft.text(row.crafting.display()));
        return text;
    }
}
