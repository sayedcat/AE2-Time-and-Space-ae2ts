package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="com.glodblock.github.extendedae.util.RecipeExecutor",remap=false)
public abstract class ExtendedRecipeWorkTimeMixin {
    @Shadow @Final private int maxTime;
    @WrapOperation(method={"execute","lambda$execute$0"},at=@At(value="INVOKE",target="Lcom/glodblock/github/extendedae/api/IRecipeMachine;addProgress(I)V"),require=0)
    private void work(@Coerce Object owner,int ticks,Operation<Void> original) {
        int before=OptionalWorkAdapters.number(owner,"progress",0);
        original.call(owner,ticks);
        if(owner instanceof BlockEntity machine)
            WorkTimeCollection.progressed(machine,Math.max(0,Math.min((long)ticks,(long)maxTime-before)));
    }
}
