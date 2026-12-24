package org.ae2ts.ae2ts.mixin;
import net.minecraft.client.server.IntegratedServer;
import org.ae2ts.ae2ts.genesis.GenesisSession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(IntegratedServer.class)
public abstract class GenesisIntegratedServerMixin {
    @Inject(method="initServer",at=@At("HEAD")) private void genesisStart(CallbackInfoReturnable<Boolean> ci){GenesisSession.beforeStart((IntegratedServer)(Object)this);}
    @Inject(method="publishServer",at=@At("HEAD"),cancellable=true)
    private void noLan(net.minecraft.world.level.GameType mode,boolean commands,int port,CallbackInfoReturnable<Boolean> ci){if(org.ae2ts.ae2ts.genesis.GenesisLedger.get((IntegratedServer)(Object)this)!=null)ci.setReturnValue(false);}
}
