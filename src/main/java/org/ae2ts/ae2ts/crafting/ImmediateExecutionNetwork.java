package org.ae2ts.ae2ts.crafting;

import appeng.menu.me.crafting.CraftingCPUMenu;
import appeng.menu.me.crafting.CraftingStatusMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.ae2ts.ae2ts.Ae2ts;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.api.stacks.AEKey;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class ImmediateExecutionNetwork {
    public static final int MAX_ORDER_KEYS = 4096;
    private static final Map<ServerPlayer, Long> LAST_REQUEST = new WeakHashMap<>();
    private ImmediateExecutionNetwork() {}

    public record ExecuteNow(int containerId, int selectedCpu, List<AEKey> order) implements CustomPacketPayload {
        public ExecuteNow { order = List.copyOf(order); }
        public ExecuteNow(int containerId, int selectedCpu) { this(containerId, selectedCpu, List.of()); }
        public static final Type<ExecuteNow> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "execute_now"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ExecuteNow> CODEC = StreamCodec.of((buffer,payload) -> {
            buffer.writeVarInt(payload.containerId()); buffer.writeVarInt(payload.selectedCpu());
            if (payload.order().size() > MAX_ORDER_KEYS) throw new IllegalArgumentException("Too many immediate execution entries");
            buffer.writeVarInt(payload.order().size());
            for (var key : payload.order()) AEKey.writeKey(buffer,key);
        },buffer -> {
            int container = buffer.readVarInt(), cpu = buffer.readVarInt(), size = buffer.readVarInt();
            if (size < 0 || size > MAX_ORDER_KEYS) throw new IllegalArgumentException("Invalid immediate execution entry count");
            var order = new java.util.ArrayList<AEKey>(size);
            for (int i = 0; i < size; i++) order.add(java.util.Objects.requireNonNull(AEKey.readKey(buffer)));
            return new ExecuteNow(container,cpu,order);
        });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(ExecuteNow.TYPE, ExecuteNow.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                handle(player, payload);
            }
        });
    }

    public static void handle(ServerPlayer player, ExecuteNow payload) {
        long now = player.serverLevel().getGameTime();
        var last = LAST_REQUEST.get(player);
        if (last != null && now >= last && now - last < 2) return;
        LAST_REQUEST.put(player,now);
        if (!(player.containerMenu instanceof CraftingCPUMenu menu)
                || menu.containerId != payload.containerId() || !menu.isValidMenu() || !menu.stillValid(player)) return;
        if (menu instanceof CraftingStatusMenu status && status.getSelectedCpuSerial() != payload.selectedCpu()) return;
        var cpu = ((SelectedCraftingCpu) menu).ae2ts$getSelectedCraftingCpu();
        if (!ImmediateExecutionAccess.allowed(cpu,true)) return;
        if (cpu instanceof CraftingCPUCluster cluster) {
            if (!cluster.isActive() || cluster.getGrid() == null) return;
            var bridge = (ImmediateExecutionBridge)cluster.craftingLogic;
            if (bridge.ae2ts$isImmediateExecutionRequested()) return;
            bridge.ae2ts$requestImmediateExecution();
            ImmediateExecution.start(cluster.craftingLogic,payload.order(),player.getUUID());
            // Hold dispatch before queueing. Subsequent products need no further client requests.
            ImmediateExecution.tick(cluster.craftingLogic);
        } else OptionalImmediateCpus.request(cpu,payload.order(),player.getUUID());
    }
}
