package org.ae2ts.ae2ts.block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public final class RecursiveTimeEntropyArrayStructure {
    private record Placement(BlockPos pos, Block block) {}

    public static boolean tryBuild(ServerPlayer player, AccessPortBlockEntity port) {
        if (!(port.getLevel() instanceof ServerLevel level)
                || !port.getBlockState().is(AccessPortRegistration.TIME_CUBE.block().get())) return false;
        BuildObstructionNetwork.clear(player);
        var front=port.getBlockPos().relative(port.getBlockState().getValue(AccessPortBlock.FACING));
        if(!level.hasChunkAt(front)||!level.getBlockState(front).isAir())return false;
        List<Placement> placements = new ArrayList<>();
        for (Placement candidate : plan(port)) {
            var pos = candidate.pos;
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.ae2ts.array.bounds"), true);
                return false;
            }
            if (!level.hasChunkAt(pos)) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.ae2ts.array.unloaded", pos.toShortString()), true);
                return false;
            }
            var existing = level.getBlockState(pos);
            if (existing.is(candidate.block) || candidate.pos.equals(RecursiveTimeEntropyBlueprint.rear(port)) && TimeCoreAssembly.CORES.stream().anyMatch(e->existing.is(e.block().get()))) continue;
            if (!existing.isAir() || !level.mayInteract(player, pos)
                    || !player.mayUseItemAt(pos, net.minecraft.core.Direction.UP, player.getMainHandItem())) {
                BuildObstructionNetwork.blocked(player, pos, candidate.block);
                return false;
            }
            placements.add(candidate);
        }
        Map<Item, Integer> needs = new HashMap<>();
        for (Placement p : placements) needs.merge(p.block.asItem(), 1, Integer::sum);
        int placed=0;
        try(var materials=SchedulerMaterials.reserve(player,needs,false)){
            if(materials==null)return false;
            for(Placement p:placements){
                if(!level.getBlockState(p.pos).isAir()||!SpatialAccess.mayEdit(player,p.pos)
                        ||!level.setBlock(p.pos,p.block.defaultBlockState(),3)||!level.getBlockState(p.pos).is(p.block))break;
                materials.placed(p.block.asItem());placed++;
            }
        }
        if(placed==placements.size())port.markShellBuilt();
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                placements.isEmpty() ? "message.ae2ts.array.already_built" : "message.ae2ts.array.built", placed), true);
        return placed==placements.size();
    }

    private static List<Placement> plan(AccessPortBlockEntity port) {
        return RecursiveTimeEntropyBlueprint.cells(port.getBlockState()).stream()
                .filter(cell -> !RecursiveTimeEntropyBlueprint.rearOffset(cell.offset(),port.getBlockState()))
                .map(cell -> new Placement(port.getBlockPos().offset(cell.offset()), cell.block())).toList();
    }

    private RecursiveTimeEntropyArrayStructure() {}
}
