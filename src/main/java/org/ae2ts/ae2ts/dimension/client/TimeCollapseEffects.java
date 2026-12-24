package org.ae2ts.ae2ts.dimension.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.dimension.TimeCollapseDimension;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class TimeCollapseEffects extends DimensionSpecialEffects {
    public TimeCollapseEffects() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    @Override public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) { return Vec3.ZERO; }
    @Override public boolean isFoggyAt(int x, int z) { return false; }
    @Override public float[] getSunriseColor(float time, float partialTick) { return null; }

    @SubscribeEvent
    public static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(TimeCollapseDimension.ID, new TimeCollapseEffects());
    }
}
