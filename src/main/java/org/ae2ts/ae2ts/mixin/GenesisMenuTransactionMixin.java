package org.ae2ts.ae2ts.mixin;
import appeng.menu.me.common.MEStorageMenu;
import appeng.helpers.*;
import appeng.api.stacks.AEKey;
import net.minecraft.server.level.ServerPlayer;
import org.ae2ts.ae2ts.genesis.GenesisOffline;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(MEStorageMenu.class)
public abstract class GenesisMenuTransactionMixin {
    @WrapMethod(method="handleNetworkInteraction")
    private void transaction(ServerPlayer p,AEKey key,InventoryAction action,Operation<Void> original){
        var menu=(MEStorageMenu)(Object)this;
        boolean offline=menu.getTarget() instanceof WirelessTerminalMenuHost<?> host&&GenesisOffline.foreign(p,host.getItemStack())&&GenesisOffline.eligible(p,host.getItemStack());
        if(!offline){original.call(p,key,action);return;}
        if(action==InventoryAction.AUTO_CRAFT)return;
        try{GenesisOffline.begin(p);original.call(p,key,action);}
        catch(Throwable e){GenesisOffline.abort(p);p.closeContainer();p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("ae2ts.genesis.failed"));com.mojang.logging.LogUtils.getLogger().error("Genesis transaction rolled back",e);return;}
        try{GenesisOffline.finish(p);}catch(Exception e){com.mojang.logging.LogUtils.getLogger().error("Genesis transaction pending recovery",e);p.connection.disconnect(net.minecraft.network.chat.Component.translatable("ae2ts.genesis.recovery"));}
    }
}
