package org.ae2ts.ae2ts.port;

import appeng.api.stacks.GenericStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** JEI ghost drop. Never grants a physical stack. */
record PortSampleEdit(int menu, int index, GenericStack sample) implements CustomPacketPayload {
    static final Type<PortSampleEdit> TYPE = new Type<>(ResourceLocation.parse("ae2ts:port_sample"));
    static final StreamCodec<RegistryFriendlyByteBuf, PortSampleEdit> CODEC = StreamCodec.of((b, p) -> {
        b.writeVarInt(p.menu);
        b.writeVarInt(p.index);
        GenericStack.STREAM_CODEC.encode(b, p.sample);
    }, b -> new PortSampleEdit(b.readVarInt(), b.readVarInt(), GenericStack.STREAM_CODEC.decode(b)));

    @Override public Type<PortSampleEdit> type() { return TYPE; }
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (p, ctx) -> {
            if (ctx.player().containerMenu instanceof PortMenu m && p.menu == m.containerId)
                m.editSample(ctx.player(), p.index, p.sample);
        });
    }
}
