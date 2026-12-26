package org.ae2ts.ae2ts.hollow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import org.ae2ts.ae2ts.block.GeometricDeconstructionCubeRegistration;
import org.ae2ts.ae2ts.block.SpatialAccess;

public final class HollowDismantler {
    public static boolean dismantle(ServerPlayer player,HollowBlockEntity host){
        var level=host.getLevel();
        if(level==null||level.isClientSide||player.level()!=level||host.isRemoved()
                ||level.getBlockEntity(host.getBlockPos())!=host||!SpatialAccess.mayEdit(player,host.getBlockPos()))return false;
        var plan=host.buildPlan();
        if(!plan.loaded(level,host.getBlockPos(),host.facing()))return false;
        var targets=new ArrayList<BlockPos>();
        for(var cell:plan.cells()){
            var pos=cell.at(host.getBlockPos(),host.facing());var state=level.getBlockState(pos);
            // Keep the one front-bottom controller; the central crystal drops normally.
            if(state.isAir()||state.is(GeometricDeconstructionCubeRegistration.BLOCK.get()))continue;
            if(!HollowStructure.matchesCell(level,host.getBlockPos(),host.facing(),cell))continue;
            if(!SpatialAccess.mayEdit(player,pos))return false;
            targets.add(pos);
        }
        if(targets.isEmpty())return false;
        host.dropPacked();
        if (plan == HollowBlueprint.open()) {
            try (var drops = new MemberDrops(player)) {
                for (var pos : targets) {
                    drops.current = pos;
                    level.destroyBlock(pos, true, player);
                }
            }
        } else {
            for (var pos : targets) level.destroyBlock(pos, true, player);
        }
        host.invalidate();host.formed();host.refreshProviders();
        return true;
    }
    /**
     * Keep normal destroyBlock loot and provider inventory handling. Without stacking, one
     * button press would spawn over 36,000 item entities. Only fold plain self-drops into
     * an already spawned stack from this operation in the same 16-block section.
     */
    private static final class MemberDrops implements Consumer<BlockDropsEvent>, AutoCloseable {
        private final ServerPlayer player;
        private final Map<Long, Map<Item, ItemEntity>> stacks = new HashMap<>();
        private BlockPos current;

        MemberDrops(ServerPlayer player) {
            this.player = player;
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, BlockDropsEvent.class, this);
        }

        @Override public void accept(BlockDropsEvent event) {
            if (event.getBreaker() != player || event.getLevel() != player.serverLevel()
                    || !event.getPos().equals(current) || event.getBlockEntity() != null
                    || event.getDrops().size() != 1) return;
            var drop = event.getDrops().getFirst();
            var stack = drop.getItem();
            if (stack.getCount() != 1 || !stack.isStackable() || !stack.getComponentsPatch().isEmpty()
                    || !stack.is(event.getState().getBlock().asItem())) return;
            var nearby = stacks.computeIfAbsent(SectionPos.asLong(current), ignored -> new HashMap<>());
            var first = nearby.get(stack.getItem());
            if (first == null || !first.isAlive() || !first.isAddedToLevel()
                    || first.getItem().getCount() >= first.getItem().getMaxStackSize()
                    || !ItemStack.isSameItemSameComponents(first.getItem(), stack)) {
                nearby.put(stack.getItem(), drop);
                return;
            }
            first.setItem(stack.copyWithCount(first.getItem().getCount() + 1));
            event.getDrops().clear();
        }

        @Override public void close() {
            NeoForge.EVENT_BUS.unregister(this);
        }
    }

    private HollowDismantler(){}
}
