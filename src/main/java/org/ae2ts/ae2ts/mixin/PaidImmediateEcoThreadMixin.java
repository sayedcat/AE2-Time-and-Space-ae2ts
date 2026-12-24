package org.ae2ts.ae2ts.mixin;
import java.util.UUID;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
@Pseudo @Mixin(targets="cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingWorkerBlockEntity",remap=false)
public abstract class PaidImmediateEcoThreadMixin {
    @WrapOperation(method="tickingRequest",at=@At(value="INVOKE",target="Lcn/dancingsnow/neoecoae/grid/crafting/execution/worker/ECOCraftingThread;tick(Lcn/dancingsnow/neoecoae/blocks/entity/crafting/ECOCraftingSystemBlockEntity;III)Lappeng/api/networking/ticking/TickRateModulation;"),require=0)
    private appeng.api.networking.ticking.TickRateModulation tick(@Coerce Object thread,@Coerce Object controller,int overclock,int power,int elapsed,Operation<appeng.api.networking.ticking.TickRateModulation> original){
        var result=original.call(thread,controller,overclock,power,elapsed);
        var owner=OptionalWorkAdapters.field(thread,"craftingJobId");
        if(owner instanceof UUID id)PaidImmediateWork.threadStep((BlockEntity)(Object)this,id,
                ()->original.call(thread,controller,overclock,power,1),
                ()->id.equals(OptionalWorkAdapters.field(thread,"craftingJobId"))&&!Boolean.TRUE.equals(MachineReflection.call(thread,"isFree")),
                ()->java.util.Arrays.asList(OptionalWorkAdapters.field(thread,"progress"),OptionalWorkAdapters.field(thread,"outputsReady"),
                        OptionalWorkAdapters.field(thread,"progressRemainder"),OptionalWorkAdapters.field(thread,"isBusy")));
        return result;
    }
}
