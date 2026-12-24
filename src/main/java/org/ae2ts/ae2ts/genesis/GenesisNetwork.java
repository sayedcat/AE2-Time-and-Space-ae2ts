package org.ae2ts.ae2ts.genesis;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class GenesisNetwork {
    public record Cross() implements CustomPacketPayload {
        public static final Type<Cross> TYPE=new Type<>(ResourceLocation.parse("ae2ts:genesis_cross"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Cross> CODEC=StreamCodec.unit(new Cross());
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Progress(int ticks) implements CustomPacketPayload {
        public static final Type<Progress> TYPE=new Type<>(ResourceLocation.parse("ae2ts:genesis_progress"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Progress> CODEC=StreamCodec.of((b,p)->b.writeVarInt(p.ticks),b->new Progress(b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToClient(Cross.TYPE,Cross.CODEC,(p,c)->GenesisClient.request());
        event.registrar("1").playToClient(Progress.TYPE,Progress.CODEC,(p,c)->org.ae2ts.ae2ts.equipment.travel.TravelFtlClient.progress(p.ticks()));
    }
    private GenesisNetwork(){}
}
