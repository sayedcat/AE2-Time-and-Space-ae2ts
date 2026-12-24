package org.ae2ts.ae2ts.vector.work;

/** Optional machine API: monotonically count real, unaccelerated work ticks, never idle ticks.
 * Reset the counter only with a different work identity. No inventory or energy is modified. */
public interface WorkTimeSource {
    /** Optional capability for integrations that cannot alter the machine's Java class. */
    net.neoforged.neoforge.capabilities.BlockCapability<WorkTimeSource,Void> CAPABILITY =
            net.neoforged.neoforge.capabilities.BlockCapability.createVoid(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ae2ts","work_time_source"),WorkTimeSource.class);
    long completedBaseWorkTicks();
    default Object workIdentity() { return this; }
}
