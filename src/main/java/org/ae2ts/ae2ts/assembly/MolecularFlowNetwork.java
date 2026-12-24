package org.ae2ts.ae2ts.assembly;

import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.List;

public final class MolecularFlowNetwork {
    public record Update(int menu, List<MolecularDisassemblyBlockEntity.Flow> flows) implements CustomPacketPayload {
        public static final Type<Update> TYPE = new Type<>(ResourceLocation.parse("ae2ts:molecular_flow"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Update> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.menu());
            b.writeVarInt(p.flows().size());
            for (var flow : p.flows()) {
                ItemStack.STREAM_CODEC.encode(b, flow.icon());
                b.writeVarInt(flow.x());b.writeVarInt(flow.y());b.writeEnum(flow.direction());
                b.writeVarInt(flow.oldX());b.writeVarInt(flow.oldY());
                b.writeLong(flow.moved());
            }
        }, b -> {
            int menu = b.readVarInt(), size = b.readVarInt();
            if (size < 0 || size > 256) throw new IllegalArgumentException("Invalid molecular flow count");
            var flows = new java.util.ArrayList<MolecularDisassemblyBlockEntity.Flow>(size);
            for (int i = 0; i < size; i++)
                flows.add(new MolecularDisassemblyBlockEntity.Flow(ItemStack.STREAM_CODEC.decode(b),
                        b.readVarInt(),b.readVarInt(),b.readEnum(Direction.class),b.readVarInt(),b.readVarInt(),b.readLong()));
            return new Update(menu, List.copyOf(flows));
        });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(Update.TYPE, Update.CODEC, (packet, context) -> {
            if (context.player().containerMenu instanceof MolecularDisassemblyMenu menu
                    && menu.containerId == packet.menu()) menu.receiveFlows(packet.flows());
        });
    }
    private MolecularFlowNetwork() {}
}
