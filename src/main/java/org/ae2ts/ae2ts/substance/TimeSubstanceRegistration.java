package org.ae2ts.ae2ts.substance;

import appeng.api.stacks.AEKeyType;
import net.minecraft.core.Direction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.ae2ts.ae2ts.Ae2ts;

/** Machine-only resource. Its mB/B display units do not make it a NeoForge fluid. */
public final class TimeSubstanceRegistration {
    private static final DeferredRegister<AEKeyType> KEY_TYPES = DeferredRegister.create(AEKeyType.REGISTRY_KEY, Ae2ts.MOD_ID);
    public static final BlockCapability<TimeStorage, Direction> MACHINE_TIME =
            BlockCapability.createSided(TimeKey.ID, TimeStorage.class);
    static { KEY_TYPES.register("time", () -> TimeKeyType.INSTANCE); }
    static { KEY_TYPES.register("forbidden_essence", () -> org.ae2ts.ae2ts.compat.faa.EssenceKeyType.INSTANCE); }
    static { KEY_TYPES.register("forge_upgrade", () -> org.ae2ts.ae2ts.compat.faa.ForgeUpgradeKey.TYPE); }
    private TimeSubstanceRegistration() { }
    public static void register(IEventBus bus) { KEY_TYPES.register(bus);org.ae2ts.ae2ts.compat.faa.ForbiddenEssenceRegistration.register(bus); }
}
