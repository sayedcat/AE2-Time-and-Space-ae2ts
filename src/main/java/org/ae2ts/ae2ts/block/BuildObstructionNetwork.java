package org.ae2ts.ae2ts.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.ae2ts.ae2ts.block.client.BuildObstructionHighlight;

public final class BuildObstructionNetwork {
    public record Update(ResourceLocation dimension, BlockPos pos, int expectedState) implements CustomPacketPayload {
        public static final Type<Update> TYPE = new Type<>(ResourceLocation.parse("ae2ts:build_obstruction"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Update> CODEC = StreamCodec.of((buf, value) -> {
            buf.writeResourceLocation(value.dimension());
            buf.writeBlockPos(value.pos());
            buf.writeVarInt(value.expectedState());
        }, buf -> new Update(buf.readResourceLocation(), buf.readBlockPos(), buf.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(Update.TYPE, Update.CODEC,
                (payload, context) -> BuildObstructionHighlight.receive(payload));
    }

    public static void clear(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new Update(player.level().dimension().location(), BlockPos.ZERO, -1));
    }

    public static void blocked(ServerPlayer player, BlockPos pos, Block expected) {
        player.displayClientMessage(Component.translatable("message.ae2ts.array.blocked")
                .withStyle(ChatFormatting.RED), false);
        // Permission-only rejection of an empty cell is not a physical obstruction.
        if (!player.serverLevel().getBlockState(pos).isAir()) {
            PacketDistributor.sendToPlayer(player, new Update(player.level().dimension().location(),
                    pos.immutable(), Block.getId(expected.defaultBlockState())));
        }
    }

    private BuildObstructionNetwork() {}
}
