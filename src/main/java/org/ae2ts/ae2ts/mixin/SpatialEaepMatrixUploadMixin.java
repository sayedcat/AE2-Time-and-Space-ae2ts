package org.ae2ts.ae2ts.mixin;

import appeng.api.networking.IGrid;
import appeng.menu.me.items.PatternEncodingTermMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.spatial.SpatialPatternUpload;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo @Mixin(targets="com.extendedae_plus.util.uploadPattern.MatrixUploadUtil",remap=false)
public abstract class SpatialEaepMatrixUploadMixin {
    @Inject(method="uploadFromEncodingMenuToMatrix",at=@At("HEAD"),cancellable=true,require=0)
    private static void menu(ServerPlayer player,PatternEncodingTermMenu menu,CallbackInfoReturnable<Boolean> cir){
        if(SpatialPatternUpload.fromMenu(player,menu))cir.setReturnValue(true);
    }
    @Inject(method="uploadPatternToMatrix",at=@At("HEAD"),cancellable=true,require=0)
    private static void direct(ServerPlayer player,ItemStack pattern,IGrid grid,CallbackInfoReturnable<Boolean> cir){
        var target=SpatialPatternUpload.find(player,grid,pattern);
        if(target!=null&&target.module().patterns.insertItem(target.slot(),pattern.copyWithCount(1),false).isEmpty())cir.setReturnValue(true);
    }
}
