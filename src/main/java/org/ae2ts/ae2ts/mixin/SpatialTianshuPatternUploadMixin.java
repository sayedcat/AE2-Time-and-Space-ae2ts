package org.ae2ts.ae2ts.mixin;

import appeng.helpers.patternprovider.PatternContainer;
import appeng.menu.me.items.PatternEncodingTermMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.spatial.SpatialPatternUpload;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo @Mixin(targets="com.moakiee.ae2lt.menu.TianshuPatternEncodingTermMenu",remap=false)
public abstract class SpatialTianshuPatternUploadMixin {
    @Shadow protected abstract void uploadToProvider(ServerPlayer player,PatternContainer target,int slot,ItemStack pattern);
    @Inject(method="uploadCraftingPatternToFirstTarget",at=@At("HEAD"),cancellable=true,require=0)
    private void priority(ServerPlayer player,ItemStack stack,boolean matrix,CallbackInfoReturnable<Boolean> cir){
        var menu=(PatternEncodingTermMenu)(Object)this;
        if(player==null||player.containerMenu!=menu||!menu.stillValid(player)||!menu.getHost().getLinkStatus().connected())return;
        var node=menu.getGridNode();if(node==null||!node.isActive())return;
        var target=SpatialPatternUpload.find(player,node.getGrid(),stack);
        if(target!=null){uploadToProvider(player,target.module(),target.slot(),stack);cir.setReturnValue(true);}
    }
}
