package org.ae2ts.ae2ts.mixin;
import java.util.UUID;
import org.ae2ts.ae2ts.crafting.ImmediateOrderContext;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingPatternBusBlockEntity",remap=false)
public abstract class PaidImmediateEcoOwnerMixin {
    @ModifyVariable(method="pushPattern(Lappeng/api/crafting/IPatternDetails;[Lappeng/api/stacks/KeyCounter;Ljava/util/UUID;)Z",at=@At("HEAD"),argsOnly=true,ordinal=0,require=0)
    private UUID owner(UUID original){return original==null?ImmediateOrderContext.owner():original;}
}
