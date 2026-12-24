package org.ae2ts.ae2ts.mixin;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A completed save future does not imply a zero generation reference count.
 * Requeuing its callback into the queue currently being drained can starve
 * the generation tasks which would release that reference, especially at shutdown. */
@Mixin(ChunkMap.class)
public abstract class ChunkUnloadRetryMixin {
    @Unique private final Map<Long,ChunkHolder> ae2ts$deferredUnloads=new LinkedHashMap<>();
    @Shadow private void scheduleUnload(long position,ChunkHolder holder){throw new AssertionError();}
    @Inject(method="scheduleUnload",at=@At("HEAD"),cancellable=true)
    private void deferGenerationWait(long position,ChunkHolder holder,CallbackInfo ci){
        if(holder.getSaveSyncFuture().isDone()&&holder.getGenerationRefCount()!=0){ae2ts$deferredUnloads.put(position,holder);ci.cancel();}
    }
    @Inject(method="processUnloads",at=@At("HEAD"))
    private void retryNextPass(BooleanSupplier time,CallbackInfo ci){
        var iterator=ae2ts$deferredUnloads.entrySet().iterator();
        while(iterator.hasNext()){
            var entry=iterator.next();var holder=entry.getValue();
            if(holder.isReadyForSaving()){iterator.remove();scheduleUnload(entry.getKey(),holder);}
        }
    }
}
