package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.sugar.Local;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Pseudo @Mixin(targets="cn.dancingsnow.neoecoae.blocks.entity.ECOLargeIntegratedWorkingStationBlockEntity",remap=false)
public abstract class EcoLargeWorkMixin {
 // This is after both native AE/FE and coolant payment, before segmented completion can resize the batch.
 @Inject(method="tickPendingBatch()Lappeng/api/networking/ticking/TickRateModulation;",at=@At(value="INVOKE",target="Lcn/dancingsnow/neoecoae/blocks/entity/ECOLargeIntegratedWorkingStationBlockEntity;recordUiEnergy(D)V",shift=At.Shift.AFTER),require=0)
 private void work(CallbackInfoReturnable<appeng.api.networking.ticking.TickRateModulation> ci,@Local(name="work")long work){
  var queue=OptionalWorkAdapters.field(this,"pendingBatches");if(!(queue instanceof java.util.Deque<?> jobs)||jobs.isEmpty())return;var batch=jobs.peekFirst();
  long total=AddonWorkReports.number(batch,"processingTicks",0),base=AddonWorkReports.call(OptionalWorkAdapters.field(batch,"recipe"),"processingTicks",100);
  AddonWorkReports.paidWork((net.minecraft.world.level.block.entity.BlockEntity)(Object)this,batch,work,total,base);
 }
}
