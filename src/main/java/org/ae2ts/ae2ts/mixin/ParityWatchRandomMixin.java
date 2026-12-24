package org.ae2ts.ae2ts.mixin;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ServerLevel.class)
public abstract class ParityWatchRandomMixin {
    @Inject(method="tickChunk",at=@At("TAIL"))
    private void extraRandom(LevelChunk chunk,int speed,CallbackInfo ci){org.ae2ts.ae2ts.equipment.parity.ParityWatchRandomTicks.tick((ServerLevel)(Object)this,chunk,speed);}
}
