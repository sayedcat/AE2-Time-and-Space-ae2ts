package org.ae2ts.ae2ts;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class BrainInterfaceNetwork {
    private BrainInterfaceNetwork() {}
    public record ImplantState(boolean installed, boolean hidden, boolean openCreative) implements CustomPacketPayload {
        public static final Type<ImplantState> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "implant_state"));
        // Keep the original one-byte payload. 0 and 1 are the original absent/installed states.
        public static final StreamCodec<RegistryFriendlyByteBuf, ImplantState> CODEC = StreamCodec.of(
                (buf, state) -> buf.writeByte((state.installed ? 1 : 0) | (state.hidden ? 2 : 0) | (state.openCreative ? 4 : 0)),
                buf -> {
                    int flags = buf.readUnsignedByte();
                    return new ImplantState((flags & 1) != 0, (flags & 2) != 0, (flags & 4) != 0);
                });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record OpenInventory() implements CustomPacketPayload {
        public static final Type<OpenInventory> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "brain_inventory"));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void sync(ServerPlayer player) {
        sync(player, false);
    }

    static void sync(ServerPlayer player, boolean openCreative) {
        if (player.connection == null || !player.connection.hasChannel(ImplantState.TYPE)) return;
        var stack = BrainInterfaceManager.installedStack(player);
        boolean installed = stack.is(Ae2ts.BRAIN_INTERFACE.get());
        boolean hidden = installed && BrainInventoryHost.terminalHidden(stack);
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                new ImplantState(installed, hidden, hidden && openCreative));
    }

    static void openInventory(ServerPlayer player) {
        if (player.containerMenu != player.inventoryMenu || !player.inventoryMenu.getCarried().isEmpty()) return;
        if (!BrainInventoryHost.open(player)) sync(player);
    }
    public record RemoveImplant(boolean held) implements CustomPacketPayload {
        public static final Type<RemoveImplant> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "remove_implant_hold"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RemoveImplant> CODEC = StreamCodec.composite(net.minecraft.network.codec.ByteBufCodecs.BOOL,RemoveImplant::held,RemoveImplant::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(ImplantState.TYPE, ImplantState.CODEC,
                (payload, context) -> BrainInterfaceClient.update(payload))
                .playToServer(OpenInventory.TYPE, StreamCodec.unit(new OpenInventory()), (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) openInventory(player);
                });
        event.registrar("1").playToServer(RemoveImplant.TYPE, RemoveImplant.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) BrainInterfaceRemoval.input(player,payload.held());
        });
    }
}
