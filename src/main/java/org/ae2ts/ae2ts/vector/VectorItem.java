package org.ae2ts.ae2ts.vector;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity;

@EventBusSubscriber(modid = Ae2ts.MOD_ID)
public final class VectorItem extends Item {
    private static final String PENDING = "Ae2tsVectorPending";
    public VectorItem(Properties properties) { super(properties); }
    // Only sneak clicks belong to the tool; ordinary block interactions remain available.
    @SubscribeEvent public static void interact(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getItemStack().getItem() instanceof VectorItem) || !event.getEntity().isShiftKeyDown()
                || event.getUseItem() == TriState.FALSE || event.getUseBlock() == TriState.FALSE) return;
        event.setCanceled(true);
        event.setCancellationResult(use(event.getEntity(), event.getItemStack(), event.getPos(), event.getFace()));
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        return context.getPlayer() == null ? InteractionResult.PASS
                : use(context.getPlayer(), context.getItemInHand(), context.getClickedPos(), context.getClickedFace());
    }
    public static InteractionResult use(Player player, ItemStack tool, BlockPos pos, Direction face) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;
        var level = (ServerLevel) player.level();
        if (face == null || !player.mayBuild() || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, face, tool)) return message(player, "denied");
        var custom = tool.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        var pending = custom.getCompound(PENDING);
        boolean interfaceTarget=level.getBlockEntity(pos) instanceof TimeTechInterfaceBlockEntity
                ||org.ae2ts.ae2ts.meinterface.TimeTechInterfacePart.blocksVector(level,pos,face)
                ||level.getBlockEntity(pos) instanceof appeng.blockentity.misc.InterfaceBlockEntity
                ||level.getBlockEntity(pos) instanceof appeng.api.parts.IPartHost cable
                    &&cable.getPart(face) instanceof appeng.parts.misc.InterfacePart;
        if(pending.hasUUID("Identity")&&interfaceTarget
                &&(!pending.getString("Dimension").equals(level.dimension().location().toString())
                    ||!pos.equals(BlockPos.of(pending.getLong("Interface")))))return cancel(player,tool);
        if (org.ae2ts.ae2ts.meinterface.TimeTechInterfacePart.blocksVector(level, pos, face)) return message(player, "part_unsupported");
        if (!pending.hasUUID("Identity") && level.getBlockEntity(pos) instanceof TimeTechInterfaceBlockEntity host) {
            int number = host.vectorConnections().reserve(face);
            if(number==0)return message(player,"face_occupied");
            pending = new CompoundTag();
            pending.putString("Dimension", level.dimension().location().toString());
            pending.putLong("Interface", pos.asLong());
            pending.putUUID("Identity", host.vectorConnections().identity());
            pending.putInt("Port", number);
            var selection = pending;
            CustomData.update(DataComponents.CUSTOM_DATA, tool, tag -> tag.put(PENDING, selection));
            player.displayClientMessage(Component.translatable("message.ae2ts.vector.created", number), true);
            return InteractionResult.CONSUME;
        }
        if (!pending.hasUUID("Identity")) return message(player, "select");
        if (!pending.getString("Dimension").equals(level.dimension().location().toString())) return message(player, "dimension");
        var origin = BlockPos.of(pending.getLong("Interface"));
        if (!level.hasChunkAt(origin)) return message(player, "unloaded");
        if (!(level.getBlockEntity(origin) instanceof TimeTechInterfaceBlockEntity host)
                || !host.vectorConnections().identity().equals(pending.getUUID("Identity"))) return message(player, "missing");
        if (!level.mayInteract(player, origin) || !player.mayUseItemAt(origin, face, tool)) return message(player, "denied");
        if (pos.equals(origin)) return message(player, "self");
        int number = pending.getInt("Port");
        if (!host.vectorConnections().connect(number, pos, face)) return message(player, "duplicate");
        // Keep the same source face selected, with a fresh stable endpoint for the next target.
        int next=host.vectorConnections().reserve(host.vectorConnections().get(number).face());
        pending.putInt("Port",next);
        var selection=pending;
        CustomData.update(DataComponents.CUSTOM_DATA, tool, tag -> tag.put(PENDING,selection));
        player.displayClientMessage(Component.translatable("message.ae2ts.vector.connected", number), true);
        return InteractionResult.CONSUME;
    }
    @Override public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, Player player, net.minecraft.world.InteractionHand hand) {
        var tool = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return net.minecraft.world.InteractionResultHolder.pass(tool);
        var result = cancel(player, tool);
        return new net.minecraft.world.InteractionResultHolder<>(result, tool);
    }
    public static InteractionResult cancel(Player player, ItemStack tool) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;
        var pending = tool.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(PENDING);
        if (!pending.hasUUID("Identity")) return message(player, "no_pending");
        var level = (ServerLevel) player.level();
        if (!pending.getString("Dimension").equals(level.dimension().location().toString())) return message(player, "dimension");
        var origin = BlockPos.of(pending.getLong("Interface"));
        if (!level.hasChunkAt(origin)) return message(player, "unloaded");
        if (level.getBlockEntity(origin) instanceof TimeTechInterfaceBlockEntity host
                && host.vectorConnections().identity().equals(pending.getUUID("Identity"))) {
            if (!player.mayBuild() || !level.mayInteract(player, origin) || !player.mayUseItemAt(origin, Direction.UP, tool)) return message(player, "denied");
            host.vectorConnections().cancelPending(pending.getInt("Port"));
        }
        CustomData.update(DataComponents.CUSTOM_DATA, tool, tag -> tag.remove(PENDING));
        player.displayClientMessage(Component.translatable("message.ae2ts.vector.cancelled"), true);
        return InteractionResult.CONSUME;
    }
    private static InteractionResult message(Player player, String key) {
        player.displayClientMessage(Component.translatable("message.ae2ts.vector." + key), true);
        return InteractionResult.FAIL;
    }
}
