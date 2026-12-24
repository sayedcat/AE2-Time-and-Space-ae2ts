package org.ae2ts.ae2ts.mixin;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.ae2ts.ae2ts.genesis.GenesisSession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(PlayerList.class)
public abstract class GenesisPlayerListMixin {
    @Inject(method="load",at=@At("HEAD"),cancellable=true)
    private void genesisLoad(ServerPlayer p,CallbackInfoReturnable<Optional<CompoundTag>> ci){var tag=GenesisSession.load(p);if(tag!=null)ci.setReturnValue(Optional.of(tag));}
}
