package org.ae2ts.ae2ts.mixin;

import appeng.menu.me.items.PatternEncodingTermMenu;
import net.minecraft.server.level.ServerPlayer;
import org.ae2ts.ae2ts.spatial.SpatialPatternUpload;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo @Mixin(targets="com.extendedae_plus.util.uploadPattern.ProviderUploadUtil",remap=false)
public abstract class SpatialEaepPatternUploadMixin {
    @Inject(method="uploadFromEncodingMenuByPriority",at=@At("HEAD"),cancellable=true,require=0)
    private static void priority(ServerPlayer player,PatternEncodingTermMenu menu,@Coerce Object preferences,CallbackInfoReturnable<Boolean> cir){
        if(SpatialPatternUpload.fromMenu(player,menu))cir.setReturnValue(true);
    }
    @Inject(method="uploadFromEncodingMenuToAnyProvider(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/Object;)Z",at=@At("HEAD"),cancellable=true,require=0)
    private static void any(ServerPlayer player,Object menu,CallbackInfoReturnable<Boolean> cir){
        if(menu instanceof PatternEncodingTermMenu encoding&&SpatialPatternUpload.fromMenu(player,encoding))cir.setReturnValue(true);
    }
}
