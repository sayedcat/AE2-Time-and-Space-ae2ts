package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.widgets.CPUSelectionList;
import appeng.menu.me.crafting.CraftingStatusMenu;
import appeng.api.stacks.*;
import appeng.core.localization.Tooltips;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.crafting.amount.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value=CPUSelectionList.class,remap=false)
public abstract class ExactCpuListWidgetMixin {
    @Shadow @Final private CraftingStatusMenu menu;
    @Unique private int ae2ts$currentSerial;
    @WrapOperation(method={"getTooltip","drawBackgroundLayer"},at=@At(value="INVOKE",target="Lappeng/menu/me/crafting/CraftingStatusMenu$CraftingCpuListEntry;currentJob()Lappeng/api/stacks/GenericStack;"))
    private GenericStack remember(CraftingStatusMenu.CraftingCpuListEntry cpu,Operation<GenericStack> original){ae2ts$currentSerial=cpu.serial();return original.call(cpu);}
    @WrapOperation(method="drawBackgroundLayer",at=@At(value="INVOKE",target="Lappeng/api/stacks/AEKey;formatAmount(JLappeng/api/stacks/AmountFormat;)Ljava/lang/String;"))
    private String amount(AEKey key,long amount,AmountFormat format,Operation<String> original){
        var e=ExactCpuListClient.get(menu,ae2ts$currentSerial);if(e==null)return original.call(key,amount,format);
        String s=e.remaining().display();return s.length()>12?s.substring(0,11)+"…":s;
    }
    @WrapOperation(method="getTooltip",at=@At(value="INVOKE",target="Lappeng/core/localization/Tooltips;ofAmount(Lappeng/api/stacks/GenericStack;)Lnet/minecraft/network/chat/Component;"))
    private Component tooltip(GenericStack stack,Operation<Component> original){
        var e=ExactCpuListClient.get(menu,ae2ts$currentSerial);return e==null?original.call(stack):Component.literal(e.remaining().display()).withStyle(Tooltips.NUMBER_TEXT);
    }
}
