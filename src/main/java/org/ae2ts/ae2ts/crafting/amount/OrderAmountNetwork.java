package org.ae2ts.ae2ts.crafting.amount;

import appeng.menu.me.crafting.CraftAmountMenu;
import appeng.menu.me.crafting.CraftConfirmMenu;
import appeng.menu.MenuOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.ae2ts.ae2ts.Ae2ts;

public final class OrderAmountNetwork {
    private static final java.util.Map<ServerPlayer, Long> LAST_REQUEST = new java.util.WeakHashMap<>();
    private OrderAmountNetwork() {}
    public record PlanningState(int containerId,int state) implements CustomPacketPayload {
        public static final Type<PlanningState> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID,"time_planning_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf,PlanningState> CODEC=StreamCodec.of((b,p)->{
            b.writeVarInt(p.containerId());b.writeVarInt(p.state());
        },b->new PlanningState(b.readVarInt(),b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Request(int containerId, String expression, boolean missingOnly, boolean autoStart)
            implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "order_amount"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.of((buf, value) -> {
            buf.writeVarInt(value.containerId()); buf.writeUtf(value.expression(), OrderAmount.MAX_INPUT_LENGTH);
            buf.writeBoolean(value.missingOnly()); buf.writeBoolean(value.autoStart());
        }, buf -> new Request(buf.readVarInt(), buf.readUtf(OrderAmount.MAX_INPUT_LENGTH), buf.readBoolean(), buf.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    public record Restore(int containerId, String expression) implements CustomPacketPayload {
        public static final Type<Restore> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID,"order_restore"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Restore> CODEC = StreamCodec.of((b,p) -> {
            b.writeVarInt(p.containerId()); b.writeUtf(p.expression(),OrderAmount.MAX_INPUT_LENGTH);
        }, b -> new Restore(b.readVarInt(),b.readUtf(OrderAmount.MAX_INPUT_LENGTH)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    public static void register(RegisterPayloadHandlersEvent event) {
        PlannerDebugNetwork.register(event);
        org.ae2ts.ae2ts.crafting.memory.MemoryNetwork.register(event);
        PlanningPatternNetwork.register(event);
        ExactCpuListNetwork.register(event);
        event.registrar("1").playToClient(PlanningState.TYPE,PlanningState.CODEC,
                (payload,context)->org.ae2ts.ae2ts.crafting.amount.OrderAmountClient.planningState(payload));
        event.registrar("1").playToServer(Request.TYPE, Request.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) handle(player, payload);
        });
        event.registrar("1").playToClient(Restore.TYPE, Restore.CODEC,
                (payload,context) -> org.ae2ts.ae2ts.crafting.amount.OrderAmountClient.restore(payload));
    }
    public static void handle(ServerPlayer player, Request request) {
        PlannerDebug.next(player,request,()->process(player,request));
    }
    private static void process(ServerPlayer player, Request request) {
        if (!(player.containerMenu instanceof CraftAmountMenu menu) || menu.containerId != request.containerId()
                || !menu.isValidMenu() || !menu.stillValid(player)) return;
        long tick = player.serverLevel().getGameTime();
        var previous = LAST_REQUEST.put(player,tick);
        if (previous != null && tick >= previous && tick - previous < 5) return;
        final OrderAmount parsed;
        try { parsed = OrderAmount.parse(request.expression()); }
        catch (IllegalArgumentException invalid) { player.sendSystemMessage(Component.translatable("gui.ae2ts.order.invalid")); return; }
        var stack = menu.getWhatToCraft();
        if (stack == null || stack.what().getAmountPerUnit() != 1) return;
        var value = ExactCount.of(parsed);
        if (request.missingOnly()) {
            var host = menu.getTarget() instanceof appeng.api.networking.security.IActionHost actionHost ? actionHost : null;
            var node = host == null ? null : host.getActionableNode();
            if (node == null) return;
            long existing = Math.max(0, node.getGrid().getStorageService().getInventory().extract(stack.what(),Long.MAX_VALUE,
                    appeng.api.config.Actionable.SIMULATE,new appeng.me.helpers.PlayerSource(player,host)));
            if(org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching.injector(stack.what())) {
                existing=0;
                for(var stored:node.getGrid().getStorageService().getInventory().getAvailableStacks())
                    if(org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching.same(stack.what(),stored.getKey())&&stored.getLongValue()>0) {
                        existing+=Math.min(Long.MAX_VALUE-existing,stored.getLongValue());
                    }
            }
            value = value.subtract(existing).max(ExactCount.ZERO);
        }
        if (value.isZero()) { menu.getHost().returnToMainMenu(player, menu); return; }
        var small = value.asLong();
        if(small.isPresent()&&org.ae2ts.ae2ts.crafting.memory.MemoryCrafting.start(player,menu,small.getAsLong()))return;
        if (small.isPresent() && small.getAsLong() <= Integer.MAX_VALUE) {
            menu.confirm((int)small.getAsLong(),false,request.autoStart());
            return;
        }
        if (small.isEmpty()) {
            var node = menu.getTarget() instanceof appeng.api.networking.security.IActionHost host
                    ? host.getActionableNode() : null;
            if (node == null || !node.isActive() || !TimePlanning.available(node.getGrid())) {
                player.sendSystemMessage(Component.translatable("gui.ae2ts.order.requires_cpu"));
                return;
            }
        }
        if(org.ae2ts.ae2ts.spatial.EquivalentMatter.amount(menu,value,false,request.expression()))return;
        var locator = menu.getLocator();
        if (locator == null) return;
        MenuOpener.open(CraftConfirmMenu.TYPE,player,locator);
        if (player.containerMenu instanceof CraftConfirmMenu confirmation) {
            confirmation.setAutoStart(request.autoStart());
            ((ExactOrderConfirmation)confirmation).ae2ts$planExact(stack.what(),value,request.expression());
            confirmation.broadcastChanges();
        }
    }
}
