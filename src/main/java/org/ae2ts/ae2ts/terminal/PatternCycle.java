package org.ae2ts.ae2ts.terminal;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.helpers.IPatternTerminalMenuHost;
import appeng.menu.me.items.PatternEncodingTermMenu;
import appeng.parts.encoding.EncodingMode;
import java.util.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Only the open menu and its mode travel over the wire. The server resolves the recipe and ME keys. */
@EventBusSubscriber(modid="ae2ts")
public final class PatternCycle {
    public record Request(int container, EncodingMode mode) implements CustomPacketPayload {
        static final Type<Request> TYPE = new Type<>(ResourceLocation.parse("ae2ts:pattern_cycle"));
        static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC = StreamCodec.of((buf, value) -> {
            buf.writeVarInt(value.container);
            buf.writeEnum(value.mode);
        }, buf -> new Request(buf.readVarInt(), buf.readEnum(EncodingMode.class)));

        @Override public Type<Request> type() { return TYPE; }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Request.TYPE, Request.CODEC, (request, ctx) -> {
            if (ctx.player() instanceof ServerPlayer p) apply(p, request);
        });
    }

    // Tianshu maps its extra closed-loop and omniversal tabs onto an AE2 mode.
    // Don't edit the underlying AE2 draft from either of those tabs.
    private static final ClassValue<Optional<java.lang.reflect.Field>> EXTRA_MODE = new ClassValue<>() {
        @Override protected Optional<java.lang.reflect.Field> computeValue(Class<?> type) {
            try { return Optional.of(type.getField("tianshuMode")); }
            catch (NoSuchFieldException ignored) { return Optional.empty(); }
        }
    };

    public static boolean supports(PatternEncodingTermMenu menu) {
        var extra = EXTRA_MODE.get(menu.getClass());
        if (extra.isEmpty()) return true;
        try {
            return extra.get().get(menu) instanceof Enum<?> mode && mode.name().equals(menu.getMode().name());
        } catch (IllegalAccessException ignored) { return false; }
    }

    public static void apply(ServerPlayer player, Request request) {
        if (!(player.containerMenu instanceof PatternEncodingTermMenu menu)
                || menu.containerId != request.container() || menu.getMode() != request.mode()
                || !menu.stillValid(player) || player.isSpectator() || !supports(menu)
                || !(menu.getHost() instanceof IPatternTerminalMenuHost host)) return;
        var node = menu.getGridNode();
        if (node == null || !node.isActive() || !host.getLinkStatus().connected()) {
            message(player, "offline");
            return;
        }
        var logic = host.getLogic();
        if (logic.getMode() != request.mode()) return;
        var inv = logic.getEncodedInputInv();
        var original = new AEItemKey[inv.size()];
        long[] amounts = new long[inv.size()];
        int activeSlots = switch (logic.getMode()) {
            case CRAFTING -> 9;
            case PROCESSING -> inv.size();
            case STONECUTTING -> 1;
            case SMITHING_TABLE -> 3;
        };
        for (int i=0; i<activeSlots; i++) {
            var entry = inv.getStack(i);
            if (entry == null) continue;
            if (!(entry.what() instanceof AEItemKey key) || entry.amount() <= 0) {
                message(player,"unknown");
                return;
            }
            original[i] = key;
            amounts[i] = entry.amount();
        }

        var grid = node.getGrid();
        var stored = grid.getStorageService().getCachedInventory();
        var crafting = grid.getCraftingService();
        AEItemKey[] rotated;
        try {
            var recipe = CycleRecipe.resolve(player.level(), logic, original, amounts);
            if (recipe == null) {
                message(player,"unknown");
                return;
            }
            rotated = rotate(original, recipe, key -> {
                if (!menu.isKeyVisible(key)) return null;
                long count = stored.get(key);
                boolean pattern = crafting.isCraftable(key);
                return pattern || count > 0 ? new Choice(key, pattern, count) : null;
            });
        } catch (RuntimeException e) {
            // Addon recipes may require a custom container. Never commit a partial replacement.
            com.mojang.logging.LogUtils.getLogger().debug("Could not verify pattern alternatives",e);
            message(player,"unknown");
            return;
        }
        if (Arrays.equals(original, rotated)) {
            message(player,"none");
            return;
        }
        inv.beginBatch();
        try {
            for (int i=0; i<rotated.length; i++) {
                if (!Objects.equals(original[i], rotated[i])) {
                    inv.setStack(i, new GenericStack(rotated[i], amounts[i]));
                }
            }
        } finally {
            inv.endBatch();
        }
        menu.broadcastChanges();
    }

    private static void message(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("gui.ae2ts.pattern_cycle." + key),true);
    }

    record Choice(AEItemKey key, boolean pattern, long count) {
        int tier() { return pattern ? (count > 0 ? 0 : 1) : 2; }
    }

    private static final Comparator<Choice> ORDER = Comparator.comparingInt(Choice::tier)
            .thenComparing(Comparator.comparingLong(Choice::count).reversed())
            .thenComparing(c -> c.key().getId());

    static AEItemKey[] rotate(AEItemKey[] original, CycleRecipe recipe,
            java.util.function.Function<AEItemKey,Choice> lookup) {
        var result = original.clone();
        // Group by the original key, not the partially updated grid. Both planks of
        // a sword advance together, even when a replacement is also used elsewhere.
        var groups = new LinkedHashMap<AEItemKey,List<Integer>>();
        for (int i=0; i<original.length; i++) {
            if (original[i] != null) groups.computeIfAbsent(original[i], ignored -> new ArrayList<>()).add(i);
        }
        for (var group : groups.entrySet()) {
            var current = group.getKey();
            var choices = new ArrayList<Choice>();
            int start = 0;
            for (var key : recipe.alternatives(current)) {
                var choice = lookup.apply(key);
                if (choice != null) choices.add(choice);
            }
            choices.sort(ORDER);
            for (int i=0; i<choices.size(); i++) {
                if (current.equals(choices.get(i).key())) start = i+1;
            }
            for (int i=0; i<choices.size(); i++) {
                var next = choices.get((start+i)%choices.size()).key();
                if (next.equals(current)) continue;
                for (int slot : group.getValue()) result[slot] = next;
                if (recipe.accepts(result)) break;
                for (int slot : group.getValue()) result[slot] = current;
            }
        }
        return result;
    }

    private PatternCycle() {}
}
