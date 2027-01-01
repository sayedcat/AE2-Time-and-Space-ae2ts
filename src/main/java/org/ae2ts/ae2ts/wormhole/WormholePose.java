package org.ae2ts.ae2ts.wormhole;

import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public interface WormholePose {
    <T> T ae2ts$atExit(ServerLevel level, Vec3 eye, Vec3 direction, Supplier<T> action);
}
