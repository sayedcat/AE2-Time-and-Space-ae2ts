package org.ae2ts.ae2ts.mixin;

import appeng.api.stacks.*;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.me.common.MEStorageScreen;
import appeng.integration.modules.itemlists.*;
import net.minecraft.client.renderer.Rect2i;
import org.ae2ts.ae2ts.terminal.TerminalPartitionClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.*;

@Mixin(value=DropTargets.class,remap=false)
public abstract class TerminalPartitionDropTargetsMixin {
    @Inject(method="getTargets",at=@At("HEAD"),cancellable=true)
    private static void ae2ts$partitionTargets(AEBaseScreen<?> screen,CallbackInfoReturnable<List<DropTarget>> cir){
        if(!(screen instanceof MEStorageScreen<?> terminal)||!TerminalPartitionClient.active(screen))return;
        var panel=TerminalPartitionClient.panel(terminal);var targets=new ArrayList<DropTarget>();
        if(panel.inside())targets.add(new DropTarget(){
            public Rect2i area(){return panel.favoriteDrop();}
            public boolean canDrop(GenericStack stack){return stack.what() instanceof AEItemKey;}
            public boolean drop(GenericStack stack){if(stack.what() instanceof AEItemKey item){panel.acceptFavorite(item.toStack());return true;}return false;}
        });
        cir.setReturnValue(targets);
    }
}
