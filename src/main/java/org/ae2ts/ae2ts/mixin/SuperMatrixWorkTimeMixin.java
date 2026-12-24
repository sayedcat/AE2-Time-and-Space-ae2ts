package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** Batch and virtual threads share the matrix's base 20-tick recipe duration. */
@Pseudo
@Mixin(targets="com.extendedae_plus.content.matrix.supermatrix.SuperAssemblerMatrixCluster",remap=false)
public abstract class SuperMatrixWorkTimeMixin {
    @WrapOperation(method="tickBatch",at=@At(value="FIELD",target="Lcom/extendedae_plus/content/matrix/supermatrix/SuperAssemblerMatrixCluster$BatchPlan;progress:I",opcode=181),require=0)
    private void batch(@Coerce Object plan,int value,Operation<Void> original) {
        int previous=OptionalWorkAdapters.number(plan,"progress",value);
        original.call(plan,value);
        work(plan,previous,value,OptionalWorkAdapters.longNumber(plan,"batchSize",0));
    }
    @WrapOperation(method="tickFallbackThreads",at=@At(value="FIELD",target="Lcom/extendedae_plus/content/matrix/supermatrix/SuperAssemblerMatrixCluster$VirtualThreadTask;progress:I",opcode=181),require=0)
    private void thread(@Coerce Object task,int value,Operation<Void> original) {
        int previous=OptionalWorkAdapters.number(task,"progress",value);
        original.call(task,value);
        work(task,previous,value,OptionalWorkAdapters.longNumber(task,"amount",0));
    }
    @Unique private void work(Object task,int previous,int value,long count) {
        if(!(OptionalWorkAdapters.field(this,"core") instanceof BlockEntity core)||!WorkTimeCollection.watched(core)||count<=0)return;
        try {
            Object stats=getClass().getMethod("getStats").invoke(this);
            int duration=((Number)stats.getClass().getMethod("singleCraftTicks").invoke(stats)).intValue();
            if(duration<=0)return;
            var scale=java.math.BigInteger.valueOf(10_000).multiply(java.math.BigInteger.valueOf(count));
            var divisor=java.math.BigInteger.valueOf(duration);
            var end=scale.multiply(java.math.BigInteger.valueOf(Math.min(value,duration))).divide(divisor);
            var start=scale.multiply(java.math.BigInteger.valueOf(Math.min(previous,duration))).divide(divisor);
            WorkTimeCollection.progressedMilliBuckets(core,end.subtract(start).max(java.math.BigInteger.ZERO)
                    .min(java.math.BigInteger.valueOf(Long.MAX_VALUE)).longValue());
        } catch(ReflectiveOperationException|RuntimeException|LinkageError ignored) { }
    }
}
