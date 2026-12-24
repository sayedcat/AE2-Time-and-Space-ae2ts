package org.ae2ts.ae2ts.mixin;
import appeng.api.networking.IGrid;
import appeng.items.tools.powered.WirelessTerminalItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.function.Consumer;
import org.ae2ts.ae2ts.genesis.GenesisOffline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(WirelessTerminalItem.class)
public abstract class GenesisWirelessItemMixin {
    @Inject(method="getLinkedGrid",at=@At("HEAD"),cancellable=true)
    private void foreign(ItemStack stack,Level level,Consumer<Component> error,CallbackInfoReturnable<IGrid> ci){
        if(GenesisOffline.marked(stack)&&level instanceof net.minecraft.server.level.ServerLevel s){
            var owner=s.getServer().getPlayerList().getPlayers().stream().findFirst().orElse(null);
            if(owner==null||GenesisOffline.foreign(owner,stack)){if(error!=null)error.accept(Component.translatable("ae2ts.genesis.offline"));ci.setReturnValue(null);}
        }
    }
}
