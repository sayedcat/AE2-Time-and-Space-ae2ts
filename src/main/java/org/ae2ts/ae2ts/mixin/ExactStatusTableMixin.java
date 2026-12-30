package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.me.crafting.CraftingStatusTableRenderer;
import appeng.menu.me.crafting.CraftingStatusEntry;
import appeng.core.localization.GuiText;
import appeng.api.util.AEColor;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.crafting.amount.ExactStatusEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.*;

@Mixin(value=CraftingStatusTableRenderer.class,remap=false)
public abstract class ExactStatusTableMixin {
    private static List<Component> lines(ExactStatusEntry e,appeng.api.stacks.AmountFormat format){
        var r=new ArrayList<Component>();
        if(e.completed){r.add(Component.translatable("gui.ae2ts.instant.completed"));return r;}
        if(!e.stored.isZero())r.add(GuiText.FromStorage.text(e.format(e.stored,format)));
        if(!e.active.isZero())r.add(GuiText.Crafting.text(e.format(e.active,format)));
        if(!e.pending.isZero())r.add(GuiText.Scheduled.text(e.format(e.pending,format)));return r;
    }
    @Inject(method="getEntryDescription(Lappeng/menu/me/crafting/CraftingStatusEntry;)Ljava/util/List;",at=@At("HEAD"),cancellable=true)
    private void description(CraftingStatusEntry entry,CallbackInfoReturnable<List<Component>> cir){
        if(entry instanceof ExactStatusEntry e)cir.setReturnValue(lines(e,appeng.api.stacks.AmountFormat.SLOT).stream().map(c->{
            var f=net.minecraft.client.Minecraft.getInstance().font;String s=c.getString();
            return f.width(s)<=90?c:Component.literal(f.plainSubstrByWidth(s,80)+"…");}).toList());
    }
    @Inject(method="getEntryBackgroundColor(Lappeng/menu/me/crafting/CraftingStatusEntry;)I", at=@At("HEAD"), cancellable=true)
    private void ae2ts$activeRowsGreen(CraftingStatusEntry entry, CallbackInfoReturnable<Integer> cir) {
        if (entry instanceof ExactStatusEntry e && e.fixedOrder) {
            cir.setReturnValue(e.completed?AEColor.GREEN.blackVariant|0x5A000000
                    :!e.pending.isZero()?AEColor.YELLOW.blackVariant|0x5A000000:0);
        }
    }

    @Inject(method="getEntryTooltip(Lappeng/menu/me/crafting/CraftingStatusEntry;)Ljava/util/List;",at=@At("HEAD"),cancellable=true)
    private void tooltip(CraftingStatusEntry entry,CallbackInfoReturnable<List<Component>> cir){
        if(entry instanceof ExactStatusEntry e){var r=new ArrayList<>(appeng.api.client.AEKeyRendering.getTooltip(e.getWhat()));r.addAll(lines(e,appeng.api.stacks.AmountFormat.FULL));cir.setReturnValue(r);}
    }
}
