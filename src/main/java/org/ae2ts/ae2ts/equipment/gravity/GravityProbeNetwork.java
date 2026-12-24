package org.ae2ts.ae2ts.equipment.gravity;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class GravityProbeNetwork {
    public record Increase(InteractionHand hand) implements CustomPacketPayload {
        public static final Type<Increase> TYPE=new Type<>(ResourceLocation.parse("ae2ts:gravity_probe_increase"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Increase> CODEC=StreamCodec.of((b,p)->b.writeEnum(p.hand),b->new Increase(b.readEnum(InteractionHand.class)));
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToServer(Increase.TYPE,Increase.CODEC,(packet,context)->{
            if(context.player() instanceof ServerPlayer p)GravityProbeItem.adjust(p,packet.hand(),1);
        });
    }
    private GravityProbeNetwork(){}
}
