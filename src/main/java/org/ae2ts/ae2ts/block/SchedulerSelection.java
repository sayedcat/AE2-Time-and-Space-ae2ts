package org.ae2ts.ae2ts.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid = Ae2ts.MOD_ID)
public final class SchedulerSelection {
    public record Select(int entry, int direction, boolean offhand) implements CustomPacketPayload {
        public static final Type<Select> TYPE = new Type<>(ResourceLocation.parse("ae2ts:scheduler_select"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Select> CODEC = StreamCodec.of((b, v) -> {
            b.writeVarInt(v.entry);
            b.writeVarInt(v.direction);
            b.writeBoolean(v.offhand);
        }, b -> new Select(b.readVarInt(), b.readVarInt(), b.readBoolean()));

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("3").playToServer(Select.TYPE, Select.CODEC, (v, c) -> c.enqueueWork(() -> {
            if (c.player() instanceof ServerPlayer player) select(player, v);
        }));
    }

    public static void select(ServerPlayer player, Select v) {
        var stack = v.offhand ? player.getOffhandItem() : player.getMainHandItem();
        if (!(stack.getItem() instanceof StructureSchedulerItem) || !valid(v.entry, v.direction)) return;
        save(stack, v.entry, Direction.from3DDataValue(v.direction));
        player.displayClientMessage(Component.literal("黄框标记起点，蓝框标记范围。潜行右键搭建"), true);
    }

    private static boolean valid(int id, int direction) {
        return id >= 0 && id < SchedulerCatalog.entries().size() && direction >= 0 && direction < 6
                && SchedulerCatalog.supports(id, Direction.from3DDataValue(direction));
    }

    public record Choice(int id, Direction facing) {}

    public static Choice read(ItemStack stack) {
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int id = tag.getInt("SchedulerEntry");
        int direction = tag.getInt("SchedulerFacing");
        if (!tag.contains("SchedulerEntry") || !tag.contains("SchedulerFacing")) return null;
        // Legacy vertical factories also ran along +X. Keep belt travel, but stand the frame upright.
        if (SchedulerCatalog.laser(id) && (direction == Direction.UP.ordinal() || direction == Direction.DOWN.ordinal()))
            direction = Direction.NORTH.ordinal();
        if (!valid(id, direction)) return null;
        return new Choice(id, SchedulerCatalog.placementFacing(id, Direction.from3DDataValue(direction)));
    }

    public static SchedulerPlacement.Preview preview(ItemStack stack, Player player, BlockPos clicked, Direction face) {
        var choice = read(stack);
        return choice == null ? null : SchedulerPlacement.follow(choice.id, choice.facing, player, clicked, face);
    }

    public static int entry(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt("SchedulerEntry");
    }

    public static Direction facing(ItemStack s) {
        var choice = read(s);
        return choice == null ? Direction.NORTH : choice.facing;
    }

    public static boolean selected(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains("SchedulerEntry");
    }

    public static void save(ItemStack s, int id, Direction facing) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, tag -> {
            tag.putInt("SchedulerEntry", id);
            tag.putInt("SchedulerFacing", SchedulerCatalog.placementFacing(id, facing).ordinal());
            // Discard legacy pins, leaving wireless ME binding data intact.
            tag.remove("SchedulerPreviewOrigin");
            tag.remove("SchedulerPreviewDimension");
        });
    }

    @SubscribeEvent
    public static void click(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getItemStack().getItem() instanceof StructureSchedulerItem)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!event.getEntity().isShiftKeyDown()) {
            if (event.getLevel().isClientSide) org.ae2ts.ae2ts.block.client.SchedulerScreen.open(event.getHand());
        } else if (event.getEntity() instanceof ServerPlayer player) {
            buildAt(player, event.getItemStack(), event.getPos(), event.getFace());
        }
    }

    public static void buildAt(ServerPlayer player, ItemStack stack, BlockPos clicked, Direction face) {
        var choice = read(stack);
        if (choice == null) {
            player.displayClientMessage(Component.literal("请先右键选择结构并显示范围"), true);
            return;
        }
        var preview = SchedulerPlacement.follow(choice.id, choice.facing, player, clicked, face);
        if (preview == null) {
            player.displayClientMessage(Component.literal("起始格未加载，请靠近后再搭建"), true);
            return;
        }
        SchedulerCatalog.buildSelection(player, choice.id, preview);
    }
}
