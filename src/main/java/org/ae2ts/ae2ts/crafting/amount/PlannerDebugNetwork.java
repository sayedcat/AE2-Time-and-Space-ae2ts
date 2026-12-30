package org.ae2ts.ae2ts.crafting.amount;

import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.ae2ts.ae2ts.Ae2ts;

/** Ordered chunks of one immutable export. No player or path argument. */
public final class PlannerDebugNetwork {
    private static final WeakHashMap<ServerPlayer, Integer> LAST_REQUEST = new WeakHashMap<>();
    static final int MAX_CHARS = 3 * 1024 * 1024;
    static final int CHUNK = 60000;
    private PlannerDebugNetwork() {}

    public record Request(UUID nonce) implements CustomPacketPayload {
        static final Type<Request> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "planner_debug_request"));
        static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC =
                StreamCodec.of((buf, p) -> buf.writeUUID(p.nonce), buf -> new Request(buf.readUUID()));
        @Override public Type<Request> type() { return TYPE; }
    }

    public record Response(UUID nonce, String text, boolean busy, int offset, int length) implements CustomPacketPayload {
        Response(UUID nonce, String text) { this(nonce, text, false, 0, text.length()); }
        static final Type<Response> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "planner_debug_response"));
        static final StreamCodec<RegistryFriendlyByteBuf, Response> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUUID(p.nonce);
            buf.writeUtf(p.text, CHUNK);
            buf.writeBoolean(p.busy);
            buf.writeVarInt(p.offset);
            buf.writeVarInt(p.length);
        }, buf -> new Response(buf.readUUID(), buf.readUtf(CHUNK), buf.readBoolean(), buf.readVarInt(), buf.readVarInt()));
        @Override public Type<Response> type() { return TYPE; }
    }

    static void chunks(UUID nonce, String text, java.util.function.Consumer<Response> send) {
        if (text.length() > MAX_CHARS) throw new IllegalArgumentException("Planner report exceeds limit");
        int start = 0;
        do {
            int end = Math.min(start + CHUNK, text.length());
            if (end < text.length() && Character.isHighSurrogate(text.charAt(end - 1))) end--;
            send.accept(new Response(nonce, text.substring(start, end), false, start, text.length()));
            start = end;
        } while (start < text.length());
    }

    static final class Assembly {
        private final StringBuilder text = new StringBuilder();
        private int length = -1;
        String add(Response part) {
            int size = part.text.length();
            if (part.offset != text.length() || part.length < 0 || part.length > MAX_CHARS
                    || length != -1 && part.length != length || size > CHUNK || size > part.length - part.offset
                    || size < CHUNK - 1 && size != part.length - part.offset)
                throw new IllegalArgumentException("Invalid planner log chunk");
            length = part.length;
            text.append(part.text);
            return text.length() == length ? text.toString() : null;
        }
    }

    static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("2");
        registrar.playToServer(Request.TYPE, Request.CODEC, (request, context) -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            int now = player.serverLevel().getServer().getTickCount();
            var last = LAST_REQUEST.get(player);
            if (last != null && now - last < 20) {
                PacketDistributor.sendToPlayer(player, new Response(request.nonce(), "", true, 0, 0));
                return;
            }
            LAST_REQUEST.put(player, now);
            chunks(request.nonce(), PlannerDebug.report(player), packet -> PacketDistributor.sendToPlayer(player, packet));
        });
        registrar.playToClient(Response.TYPE, Response.CODEC, (packet, context) -> PlannerDebugClient.receive(packet));
    }
}
