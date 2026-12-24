package org.ae2ts.ae2ts.terminal;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class TerminalFlowLocatorNetwork {
    public record Update(ResourceLocation dimension,BlockPos pos,int side,String icon) implements CustomPacketPayload {
        public static final Type<Update> TYPE=new Type<>(ResourceLocation.parse("ae2ts:terminal_flow_locator"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Update> CODEC=StreamCodec.of((buf,value)->{
            buf.writeResourceLocation(value.dimension());buf.writeBlockPos(value.pos());
            buf.writeByte(value.side());buf.writeUtf(value.icon(),256);
        },buf->new Update(buf.readResourceLocation(),buf.readBlockPos(),buf.readByte(),buf.readUtf(256)));
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToClient(Update.TYPE,Update.CODEC,
                (payload,context)->TerminalFlowLocatorHighlight.receive(payload));
    }
    private TerminalFlowLocatorNetwork(){}
}
