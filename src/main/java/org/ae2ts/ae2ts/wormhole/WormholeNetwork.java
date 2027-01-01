package org.ae2ts.ae2ts.wormhole;

import java.util.*;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.ae2ts.ae2ts.wormhole.client.WormholeClient;

public final class WormholeNetwork {
    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String path) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("ae2ts", "wormhole_" + path));
    }

    public record Opening(GlobalPos at, GlobalPos to) {}
    /** These positions are assertions about what the client saw, never authority to act there. */
    public record Act(BlockPos mouth, BlockPos expected, int stateId, boolean attack) implements CustomPacketPayload {
        static final Type<Act> TYPE = WormholeNetwork.type("act");
        static final StreamCodec<RegistryFriendlyByteBuf,Act> CODEC = StreamCodec.of((b,p) -> {
            b.writeBlockPos(p.mouth);
            b.writeBlockPos(p.expected);
            b.writeVarInt(p.stateId);
            b.writeBoolean(p.attack);
        },b -> new Act(b.readBlockPos(),b.readBlockPos(),b.readVarInt(),b.readBoolean()));
        @Override public Type<Act> type() { return TYPE; }
    }
    public record Visible(List<Opening> openings) implements CustomPacketPayload {
        static final Type<Visible> TYPE = WormholeNetwork.type("visible");
        static final StreamCodec<RegistryFriendlyByteBuf,Visible> CODEC = StreamCodec.of((b,p) -> {
            b.writeVarInt(p.openings.size());
            for (var opening : p.openings) {
                GlobalPos.STREAM_CODEC.encode(b,opening.at);
                b.writeBoolean(opening.to != null);
                if (opening.to != null) GlobalPos.STREAM_CODEC.encode(b,opening.to);
            }
        },b -> {
            int n = b.readVarInt();
            if (n < 0 || n > 64) throw new IllegalArgumentException("Opening count");
            var openings = new ArrayList<Opening>(n);
            for (int i=0;i<n;i++) openings.add(new Opening(GlobalPos.STREAM_CODEC.decode(b),
                    b.readBoolean() ? GlobalPos.STREAM_CODEC.decode(b) : null));
            return new Visible(List.copyOf(openings));
        });
        @Override public Type<Visible> type() { return TYPE; }
    }

    /** Ordered around just the server's teleport and dimension packets. */
    public record Transfer(GlobalPos from, GlobalPos to, boolean begin) implements CustomPacketPayload {
        static final Type<Transfer> TYPE = WormholeNetwork.type("transfer");
        static final StreamCodec<RegistryFriendlyByteBuf,Transfer> CODEC = StreamCodec.of((b,p) -> {
            GlobalPos.STREAM_CODEC.encode(b,p.from);
            GlobalPos.STREAM_CODEC.encode(b,p.to);
            b.writeBoolean(p.begin);
        },b -> new Transfer(GlobalPos.STREAM_CODEC.decode(b),GlobalPos.STREAM_CODEC.decode(b),b.readBoolean()));
        @Override public Type<Transfer> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(Visible.TYPE,Visible.CODEC,(p,c) -> WormholeClient.visible(p));
        registrar.playToClient(WormholeView.TYPE,WormholeView.CODEC,(p,c) -> WormholeClient.receive(p));
        registrar.playToClient(Transfer.TYPE,Transfer.CODEC,(p,c) -> WormholeClient.transfer(p));
        registrar.playToServer(Act.TYPE,Act.CODEC,(p,c) -> {
            if (c.player() instanceof ServerPlayer player) WormholeInteraction.handle(player,p);
        });
    }

    static void send(ServerPlayer player, CustomPacketPayload packet) {
        if (player.connection.hasChannel(packet.type())) PacketDistributor.sendToPlayer(player, packet);
    }

    private WormholeNetwork() {}
}
