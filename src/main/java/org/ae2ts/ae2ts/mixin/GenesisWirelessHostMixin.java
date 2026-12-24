package org.ae2ts.ae2ts.mixin;
import appeng.api.config.Actionable;
import appeng.api.storage.*;
import appeng.helpers.WirelessTerminalMenuHost;
import appeng.items.tools.powered.WirelessTerminalItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.genesis.GenesisOffline;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(WirelessTerminalMenuHost.class)
public abstract class GenesisWirelessHostMixin {
    @Shadow private ILinkStatus linkStatus;
    private WirelessTerminalMenuHost<?> self(){return (WirelessTerminalMenuHost<?>)(Object)this;}
    private boolean offline(){return GenesisOffline.foreign(self().getPlayer(),self().getItemStack())&&GenesisOffline.eligible(self().getPlayer(),self().getItemStack());}
    @Inject(method="getStorageFromStack",at=@At("HEAD"),cancellable=true)
    private void storage(ItemStack stack,CallbackInfoReturnable<MEStorage> ci){if(offline())ci.setReturnValue(GenesisOffline.storage(self().getPlayer(),stack));}
    @Inject(method="updateLinkStatus",at=@At("HEAD"),cancellable=true)
    private void status(CallbackInfo ci){if(offline()){linkStatus=self().consumeIdlePower(Actionable.SIMULATE)?ILinkStatus.ofConnected():ILinkStatus.ofDisconnected();ci.cancel();}}
    @Inject(method="getPowerDrainPerTick",at=@At("HEAD"),cancellable=true)
    private void power(CallbackInfoReturnable<Double> ci){if(offline())ci.setReturnValue(1.0);}
}
