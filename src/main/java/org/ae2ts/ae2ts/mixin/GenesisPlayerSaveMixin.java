package org.ae2ts.ae2ts.mixin;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.PlayerDataStorage;
import org.ae2ts.ae2ts.genesis.GenesisSession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PlayerDataStorage.class)
public abstract class GenesisPlayerSaveMixin {
    @Inject(method="save",at=@At("HEAD")) private void genesisSave(Player p,CallbackInfo ci){if(p instanceof ServerPlayer server)GenesisSession.save(server);}
}
