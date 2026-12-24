package org.ae2ts.ae2ts.crafting;

import java.util.ArrayList;
import java.util.List;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.helpers.patternprovider.PatternProviderLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.mixin.PatternProviderLogicAccessor;

final class ImmediateRoutes {
    record Target(Level level, BlockPos pos, Direction face) {
        BlockEntity block() { return level.getBlockEntity(pos); }
    }
    private ImmediateRoutes() {}

    static List<Target> targets(ICraftingProvider provider) {
        if (!(provider instanceof PatternProviderLogic)) return List.of();
        var accessor = (PatternProviderLogicAccessor) provider;
        var host = accessor.ae2ts$getHost().getBlockEntity();
        if (!(host.getLevel() instanceof ServerLevel level)) return List.of();
        String id = BuiltInRegistries.BLOCK.getKey(host.getBlockState().getBlock()).toString();
        var result = new ArrayList<Target>();
        if (provider instanceof org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic conjugate
                && conjugate.usesRemoteRoutes()) {
            for (var target : conjugate.remoteTargets())
                result.add(new Target(target.block().getLevel(), target.block().getBlockPos(), target.face()));
            if (conjugate.isNetworkBridge()) return result;
        }
        if ((id.equals("ae2lt:overloaded_pattern_provider") || id.equals("ae2lt:extended_overloaded_pattern_provider"))
                && MachineReflection.call(host, "getProviderMode").toString().equals("WIRELESS")) {
            // Use the provider's validated list so disconnected/unloaded targets are treated exactly as during dispatch.
            for (Object connection : (List<?>) MachineReflection.call(provider, "getValidConnections", level, level.getGameTime())) {
                @SuppressWarnings("unchecked") var dimension = (ResourceKey<Level>) MachineReflection.call(connection, "dimension");
                var targetLevel = level.getServer().getLevel(dimension);
                var pos = (BlockPos) MachineReflection.call(connection, "pos");
                if (targetLevel != null && targetLevel.hasChunkAt(pos))
                    result.add(new Target(targetLevel, pos, (Direction) MachineReflection.call(connection, "boundFace")));
            }
        } else {
            for (var side : accessor.ae2ts$getActiveSides()) {
                var pos = host.getBlockPos().relative(side);
                if (level.hasChunkAt(pos)) result.add(new Target(level, pos, side.getOpposite()));
            }
        }
        return result;
    }
}
