package org.ae2ts.ae2ts.wormhole;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class SpatialDistorterItem extends Item {
    private static final String PENDING = "ae2ts:open_wormhole";

    public SpatialDistorterItem(Properties properties) { super(properties); }

    @Override public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        return useOn(context);
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) {
            if (p.isShiftKeyDown()) close(p, context.getItemInHand(), context.getClickedPos());
            else place(p, context.getItemInHand(), context.getClickedPos());
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer p) close(p, stack, null);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static WormholeData.Link pending(WormholeData data, ServerPlayer player, ItemStack stack) {
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!tag.hasUUID(PENDING)) return null;
        var link = data.find(tag.getUUID(PENDING));
        return link != null && link.second() == null && player.getUUID().equals(link.owner()) ? link : null;
    }

    private static void place(ServerPlayer player, ItemStack stack, BlockPos ground) {
        var level = player.serverLevel();
        BlockPos center = ground.above(2);
        if (!inBounds(level, ground) || !loaded(level, ground)
                || !player.canInteractWithBlock(ground, 1) || !player.mayBuild() || player.isSpectator()
                || !level.mayInteract(player, ground) || !player.mayUseItemAt(ground.above(), Direction.UP, stack)) {
            info(player,"denied"); return;
        }
        var problem = siteProblem(level, center, player);
        if (problem != null) { info(player,problem); return; }
        var data = WormholeData.get(level.getServer());
        var at = GlobalPos.of(level.dimension(), center);
        if (data.overlaps(at)) {
            info(player,"overlap"); return;
        }
        var first = pending(data, player, stack);
        if (first != null) {
            var original = level.getServer().getLevel(first.first().dimension());
            if (original == null || siteProblem(original, first.first().pos(), null) != null) {
                info(player,"first_unavailable"); return;
            }
        }
        var link = data.place(player.getUUID(), first, at);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (link.second() == null) tag.putUUID(PENDING, link.id());
            else tag.remove(PENDING);
        });
        player.getInventory().setChanged();
        info(player, link.second() == null ? "first" : "paired");
    }

    private static boolean inBounds(ServerLevel level, BlockPos pos) {
        return level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos);
    }

    private static boolean loaded(ServerLevel level, BlockPos pos) {
        // hasChunkAt can be true while a full chunk is still being generated.
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }

    // Recheck the existing end without forcing distant chunks to load or using the
    // player's current dimension for remote placement permissions. Travel rechecks the landing.
    private static String siteProblem(ServerLevel level, BlockPos center, ServerPlayer placing) {
        var ground = center.below(2);
        if (!inBounds(level, ground)) return "denied";
        if (loaded(level, ground) && !level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP))
            return "ground";
        for (BlockPos cell : BlockPos.betweenClosed(center.offset(-1,-1,-1), center.offset(1,1,1))) {
            if (!inBounds(level, cell)) return "denied";
            if (!loaded(level, cell)) {
                if (placing != null) return "denied";
                continue;
            }
            if (placing != null && !level.mayInteract(placing, cell)) return "denied";
            var state = level.getBlockState(cell);
            if (!state.getCollisionShape(level, cell).isEmpty() || !state.getFluidState().isEmpty()
                    || state.is(net.minecraft.tags.BlockTags.FIRE)) return "space";
        }
        return null;
    }

    private static void close(ServerPlayer player, ItemStack stack, BlockPos ground) {
        if (player.isSpectator() || !player.mayBuild()) return;
        var data = WormholeData.get(player.server);
        var waiting = pending(data, player, stack);
        var from = player.getEyePosition();
        var dir = player.getViewVector(1);
        double max = player.blockInteractionRange();
        if (ground != null) max = Math.min(max, from.distanceTo(ground.getCenter()) + .87);
        WormholeData.Link target = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (var m : data.nearby(player.level().dimension(), from, max + WormholeData.RADIUS)) {
            Vec3 v = m.center().subtract(from);
            double along = v.dot(dir);
            double h2 = WormholeData.RADIUS * WormholeData.RADIUS - v.lengthSqr() + along * along;
            if (ground != null && ground.above(2).equals(m.at().pos())) { target = m.link(); break; }
            if (h2 >= 0 && along + Math.sqrt(h2) >= 0 && along - Math.sqrt(h2) <= max && along < nearest) {
                nearest = along;
                target = m.link();
            }
        }
        if (target == null && ground == null) target = waiting;
        if (target == null) {
            if (waiting == null) CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.remove(PENDING));
            info(player,"aim"); return;
        }
        closeLink(data,player,target);
    }

    static boolean closeLink(WormholeData data, ServerPlayer player, WormholeData.Link target) {
        if (player.isSpectator() || !player.mayBuild()
                || (!player.getUUID().equals(target.owner()) && !player.hasPermissions(2))) {
            info(player,"denied");
            return false;
        }
        if (!target.equals(data.find(target.id()))) return false;
        if (target.second()==null) {
            // The creator may have switched slots to throw a singularity.
            var owner=player.server.getPlayerList().getPlayer(target.owner());
            if (owner!=null) {
                var inventory=owner.getInventory();
                for (int i=0;i<inventory.getContainerSize();i++) {
                    var tool=inventory.getItem(i);
                    if (tool.getItem() instanceof SpatialDistorterItem && target.equals(pending(data,owner,tool))) {
                        CustomData.update(DataComponents.CUSTOM_DATA,tool,t -> t.remove(PENDING));
                        inventory.setChanged();
                    }
                }
            }
        }
        data.remove(target);
        info(player,"closed");
        return true;
    }

    static void info(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.ae2ts.wormhole." + key), true);
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        boolean open = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains(PENDING);
        lines.add(Component.translatable("tooltip.ae2ts.spatial_distorter." + (open ? "second" : "first")).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.ae2ts.spatial_distorter.remove").withStyle(ChatFormatting.GRAY));
    }
}
