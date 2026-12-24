package org.ae2ts.ae2ts;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class BrainInterfaceNetwork {
    private BrainInterfaceNetwork() {}
    public record RemoveImplant(boolean held) implements CustomPacketPayload {
        public static final Type<RemoveImplant> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "remove_implant_hold"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RemoveImplant> CODEC = StreamCodec.composite(net.minecraft.network.codec.ByteBufCodecs.BOOL,RemoveImplant::held,RemoveImplant::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(RemoveImplant.TYPE, RemoveImplant.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) BrainInterfaceRemoval.input(player,payload.held());
        });
    }
}
