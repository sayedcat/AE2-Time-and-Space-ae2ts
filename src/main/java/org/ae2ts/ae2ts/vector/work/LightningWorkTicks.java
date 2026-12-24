package org.ae2ts.ae2ts.vector.work;

import appeng.api.networking.ticking.IGridTickable;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class LightningWorkTicks {
    public static boolean gridOwnsWork(BlockEntity machine) {
        if(!machine.getClass().getName().startsWith("com.moakiee.ae2lt.blockentity."))return false;
        var logic=OptionalWorkAdapters.field(machine,"logic");
        if(!(logic instanceof IGridTickable))return false;
        // The ordinary crystal catalyzer is intentionally capable of independent world ticking.
        try {
            var settings=machine.getClass().getMethod("getCatalyzerSettings").invoke(machine);
            if(Boolean.TRUE.equals(settings.getClass().getMethod("standalone").invoke(settings)))return false;
        }catch(NoSuchMethodException absent) {
            // Other machines have only a grid processing path.
        }catch(ReflectiveOperationException failure){throw new IllegalStateException("Cannot resolve Lightning processing clock",failure);}
        for(Class<?> c=logic.getClass();c!=null;c=c.getSuperclass()) {
            String name=c.getName();
            if(name.equals("com.moakiee.ae2lt.machine.common.AbstractGridRecipeMachineLogic")
                    ||name.equals("com.moakiee.ae2lt.machine.teslacoil.TeslaCoilLogic")
                    ||name.equals("com.moakiee.ae2lt.machine.atmosphericionizer.AtmosphericIonizerLogic"))return true;
        }
        return false;
    }
    private LightningWorkTicks() {}
}
