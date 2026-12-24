package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.me.crafting.CraftAmountScreen;
import appeng.client.gui.widgets.NumberEntryWidget;
import net.minecraft.client.gui.components.Button;
import org.ae2ts.ae2ts.crafting.amount.OrderEntryWidget;
import org.ae2ts.ae2ts.crafting.amount.OrderAmountNetwork;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CraftAmountScreen.class, remap = false, priority = 1100)
public abstract class CraftAmountOrderScreenMixin implements org.ae2ts.ae2ts.crafting.amount.OrderAmountRestoration {
    @Shadow @Final private NumberEntryWidget amountToCraft;
    @Shadow @Final private Button next;
    @Shadow private boolean amountInitialized;
    @org.spongepowered.asm.mixin.Unique private String ae2ts$restored;
    @Override public void ae2ts$restoreOrder(String expression) { ae2ts$restored = expression; }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void enableOrderEntry(CallbackInfo ci) {
        ((OrderEntryWidget) amountToCraft).ae2ts$enableOrderEntry();
    }

    @org.spongepowered.asm.mixin.Unique
    private void ae2ts$scaledInitialization(){
        var stack=((CraftAmountScreen)(Object)this).getMenu().getWhatToCraft();
        if(stack==null||stack.what().getAmountPerUnit()==1)return;
        // Data Energistics' unbounded integer entry mode must use its stock-unit parser here.
        try{var registry=Class.forName("com.fish_dan_.data_energistics.client.crafting.NumberEntryWidgetValidationRegistry");
            registry.getMethod("enableStockAmount",NumberEntryWidget.class).invoke(null,amountToCraft);
        }catch(ClassNotFoundException|NoSuchMethodException ignored){}catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot initialize scaled order units",e);}
        if(!amountInitialized){amountToCraft.setType(appeng.client.gui.NumberEntryType.of(stack.what()));amountToCraft.setLongValue(stack.amount());amountInitialized=true;}
    }
    @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method="updateBeforeRender")
    private void ae2ts$scaledValidation(com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original){
        ae2ts$scaledInitialization();original.call();ae2ts$scaledInitialization();
        if(amountToCraft.getType().amountPerUnit()!=1)next.active=amountToCraft.getLongValue().orElse(0)>0;
    }
    @Inject(method = "updateBeforeRender", at = @At("TAIL"))
    private void validateLargeAmount(CallbackInfo ci) {
        if (ae2ts$restored != null && amountInitialized) {
            ((OrderEntryWidget)amountToCraft).ae2ts$setOrderText(ae2ts$restored);
            ae2ts$restored = null;
        }
        if (amountToCraft.getType().amountPerUnit() != 1) return;
        try {
            ((OrderEntryWidget) amountToCraft).ae2ts$orderAmount();
            next.active = true;
        } catch (IllegalArgumentException invalid) { next.active = false; }
    }

    @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method="confirm")
    private void confirmOrder(com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        if (amountToCraft.getType().amountPerUnit() != 1) {
            var value=amountToCraft.getLongValue();if(value.isEmpty()||value.getAsLong()<=0){next.active=false;return;}
            var menu=((CraftAmountScreen)(Object)this).getMenu();
            if(value.getAsLong()<=Integer.MAX_VALUE)menu.confirm((int)value.getAsLong(),amountToCraft.startsWithEquals(),net.minecraft.client.gui.screens.Screen.hasShiftDown());
            else try{menu.getClass().getMethod("data_energistics$confirm",String.class,boolean.class,boolean.class).invoke(menu,Long.toString(value.getAsLong()),amountToCraft.startsWithEquals(),net.minecraft.client.gui.screens.Screen.hasShiftDown());}
            catch(ReflectiveOperationException unavailable){next.active=false;}
            return;
        }
        var screen = (CraftAmountScreen) (Object) this;
        try {
            var widget = (OrderEntryWidget) amountToCraft;
            widget.ae2ts$orderAmount();
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new OrderAmountNetwork.Request(
                    screen.getMenu().containerId, widget.ae2ts$orderText(),
                    amountToCraft.startsWithEquals(), net.minecraft.client.gui.screens.Screen.hasShiftDown()));
        } catch (IllegalArgumentException invalid) {
            next.active = false;
        }
    }
}
