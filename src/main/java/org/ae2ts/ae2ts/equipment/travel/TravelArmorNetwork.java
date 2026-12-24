package org.ae2ts.ae2ts.equipment.travel;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class TravelArmorNetwork {
    public record FlightState(ResourceLocation dimension,java.math.BigInteger speed) implements CustomPacketPayload {
        public static final Type<FlightState> TYPE=new Type<>(ResourceLocation.parse("ae2ts:travel_ftl_speed"));
        public static final StreamCodec<RegistryFriendlyByteBuf,FlightState> CODEC=StreamCodec.of((b,p)->{
            b.writeResourceLocation(p.dimension());b.writeByteArray(p.speed().toByteArray());
        },b->new FlightState(b.readResourceLocation(),new java.math.BigInteger(b.readByteArray())));
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Install(int action,ItemStack expected) implements CustomPacketPayload {
        public static final Type<Install> TYPE=new Type<>(ResourceLocation.parse("ae2ts:travel_armor_install"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Install> CODEC=StreamCodec.of((b,p)->{
            b.writeVarInt(p.action());ItemStack.OPTIONAL_STREAM_CODEC.encode(b,p.expected());
        },b->new Install(b.readVarInt(),ItemStack.OPTIONAL_STREAM_CODEC.decode(b)));
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToServer(Install.TYPE,Install.CODEC,(packet,context)->{
            if(context.player() instanceof ServerPlayer player)TravelArmorModules.handle(player,packet.action(),packet.expected());
        });
        event.registrar("1").playToClient(FlightState.TYPE,FlightState.CODEC,(packet,context)->TravelFtlClient.receive(packet));
    }
    private TravelArmorNetwork(){}
}
