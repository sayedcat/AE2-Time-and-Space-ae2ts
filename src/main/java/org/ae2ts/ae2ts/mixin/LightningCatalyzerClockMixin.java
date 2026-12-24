package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** Advance only the machine-local duplicate-tick clock, never the world's clock. */
@Pseudo
@Mixin(targets="com.moakiee.ae2lt.machine.crystalcatalyzer.CrystalCatalyzerLogic",remap=false)
public abstract class LightningCatalyzerClockMixin {
    @Redirect(method="tickMachine",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;getGameTime()J"),require=0)
    private long localTime(Level level) {
        var host=OptionalWorkAdapters.field(this,"host");
        return host instanceof BlockEntity machine?WorkTimeAcceleration.machineTime(machine,level.getGameTime()):level.getGameTime();
    }
}
