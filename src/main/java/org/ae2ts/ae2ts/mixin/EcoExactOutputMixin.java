package org.ae2ts.ae2ts.mixin;

import appeng.api.config.Actionable;
import appeng.api.stacks.AEKey;
import java.util.UUID;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** ECO workers may return directly to a job; preserve that ownership contract. */
@Pseudo
@Mixin(targets={"cn.dancingsnow.neoecoae.crafting.execution.ECOCraftingCPULogic",
        "cn.dancingsnow.neoecoae.grid.crafting.execution.cpu.ECOCraftingCPULogic"},remap=false)
public abstract class EcoExactOutputMixin {
    @Inject(method="insertForJob(Ljava/util/UUID;Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;)J",at=@At("HEAD"),cancellable=true,require=0)
    private void receive(UUID id,AEKey key,long amount,Actionable mode,CallbackInfoReturnable<Long> cir){
        var job=ExactCpuJob.get(this);if(job==null)return;
        var link=(appeng.api.networking.crafting.ICraftingLink)MachineReflection.call(this,"getLastLink");
        cir.setReturnValue(link!=null&&!link.isCanceled()&&link.getCraftingID().equals(id)
                ?job.insertOwned(this,key,amount,mode):0L);
    }
    @Inject(method="insertExactForJob(Ljava/util/UUID;Lappeng/api/stacks/AEKey;Ljava/math/BigInteger;Lappeng/api/config/Actionable;)Ljava/math/BigInteger;",at=@At("HEAD"),cancellable=true,require=0)
    private void receiveExact(UUID id,AEKey key,java.math.BigInteger amount,Actionable mode,CallbackInfoReturnable<java.math.BigInteger> cir){
        if(ExactCpuJob.get(this)!=null)cir.setReturnValue(java.math.BigInteger.valueOf(((Number)MachineReflection.call(this,
                "insertForJob",id,key,amount.max(java.math.BigInteger.ZERO).min(java.math.BigInteger.valueOf(Long.MAX_VALUE)).longValue(),mode)).longValue()));
    }
    @Inject(method="tryCompleteVirtualCrafting",at=@At("HEAD"),cancellable=true,require=0)
    private void preventNativeTaskCompletion(CallbackInfoReturnable<Boolean> cir){if(ExactCpuJob.get(this)!=null)cir.setReturnValue(false);}
    @Inject(method="claimCraftingOutput",at=@At("HEAD"),cancellable=true,require=0)
    private void claim(@Coerce Object request,CallbackInfoReturnable<Object> cir){
        var job=ExactCpuJob.get(this);if(job==null)return;
        long amount=request==null?0:Math.max(0,((Number)MachineReflection.call(request,"amount")).longValue());
        long accepted=0;String status="INVALID_REQUEST";
        if(request!=null){
            var id=(UUID)MachineReflection.call(request,"craftingJobId");
            var expected=(AEKey)MachineReflection.call(request,"expectedKey");
            var actual=(AEKey)MachineReflection.call(request,"actualKey");
            var mode=(Actionable)MachineReflection.call(request,"mode");
            var link=(appeng.api.networking.crafting.ICraftingLink)MachineReflection.call(this,"getLastLink");
            if(id!=null&&expected!=null&&actual!=null&&mode!=null&&amount>0){
                status=link!=null&&!link.isCanceled()&&id.equals(link.getCraftingID())?"NO_MATCH":"TERMINAL";
                if(status.equals("NO_MATCH")){
                    accepted=job.claimOwned(this,expected,actual,amount,mode);
                    if(accepted>0)status="ACCEPTED";
                }
            }
        }
        try{
            var type=Class.forName("cn.dancingsnow.neoecoae.api.me.output.ECOCraftingOutputClaimResult");
            var statusType=Class.forName(type.getName()+"$Status");
            Object value=null;for(var option:statusType.getEnumConstants())if(option.toString().equals(status))value=option;
            cir.setReturnValue(type.getConstructors()[0].newInstance(value,amount,accepted,0L,0L,accepted,
                    ExactCpuJob.display(job.remaining),false));
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
}
