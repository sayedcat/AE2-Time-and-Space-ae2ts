package org.ae2ts.ae2ts.mixin;

import net.minecraft.client.gui.screens.Screen;
import org.ae2ts.ae2ts.terminal.TerminalPartitionClient;
import org.ae2ts.ae2ts.integration.jei.TerminalPartitionsJeiPlugin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;

/** An editor is modal: addon handlers must not also target the covered encoding slots. */
@Pseudo
@Mixin(targets="mezz.jei.library.gui.helpers.ScreenHelper",remap=false)
public abstract class TerminalPartitionJeiTargetsMixin {
    @Inject(method="getGhostIngredientHandlers",at=@At("HEAD"),cancellable=true,require=0)
    private void ae2ts$editorTargets(Screen screen,CallbackInfoReturnable<List<?>> cir){
        if(TerminalPartitionClient.active(screen))cir.setReturnValue(List.of(TerminalPartitionsJeiPlugin.PARTITION_GHOST));
    }
}
