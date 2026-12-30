package org.ae2ts.ae2ts.crafting.amount;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class PlannerDebugClient {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("AE2TS/TimePlanner");
    private static UUID pending;
    private static PlannerDebugNetwork.Assembly assembly;
    private static long requested;
    private static boolean writing;
    private PlannerDebugClient() {}

    @SubscribeEvent public static void commands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("chronon").then(Commands.literal("planner")
                .then(Commands.literal("output").then(Commands.literal("debug").executes(ctx -> request())))));
    }

    private static int request() {
        if (pending != null || writing || Util.getMillis() - requested < 1000 && requested != 0) {
            message("busy");
            return 0;
        }
        pending = UUID.randomUUID();
        assembly = new PlannerDebugNetwork.Assembly();
        requested = Util.getMillis();
        PacketDistributor.sendToServer(new PlannerDebugNetwork.Request(pending));
        return 1;
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        pending = null;
        assembly = null;
        requested = 0;
    }

    @SubscribeEvent public static void timeout(ClientTickEvent.Post event) {
        if (pending != null && Util.getMillis() - requested >= 30000) {
            pending = null;
            assembly = null;
            message("timeout");
        }
    }

    static void receive(PlannerDebugNetwork.Response packet) {
        // A server cannot initiate a file write or clipboard change without this client's command.
        if (pending == null || !pending.equals(packet.nonce())) return;
        final String report;
        try {
            report = packet.busy() ? "" : assembly.add(packet);
            if (report == null) return;
        } catch (IllegalArgumentException invalid) {
            assembly = null;
            pending = null;
            message("error");
            return;
        }
        assembly = null;
        pending = null;
        if (packet.busy()) { message("busy"); return; }
        if (report.isEmpty()) { message("empty"); return; }
        var mc = Minecraft.getInstance();
        var connection = mc.getConnection();
        if (connection == null) return;
        var directory = mc.gameDirectory.toPath().toAbsolutePath().normalize();
        writing = true;
        CompletableFuture.supplyAsync(() -> {
            try { return write(directory, report); }
            catch (IOException error) { throw new CompletionException(error); }
        }, Util.ioPool()).whenCompleteAsync((path, failure) -> {
            writing = false;
            if (mc.getConnection() != connection) return;
            if (failure != null) {
                LOGGER.warn("Could not write logs/TimePlanner.log", failure);
                message("error");
                return;
            }
            var label = Component.literal("logs/TimePlanner.log").withStyle(style -> style.withUnderlined(true)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, path.toString())));
            message(PlannerClipboard.copy(mc, path, report), label);
        }, mc);
    }

    static Path write(Path directory, String text) throws IOException {
        var logs = Files.createDirectories(directory.resolve("logs"));
        var target = logs.resolve("TimePlanner.log");
        var temp = Files.createTempFile(logs, "TimePlanner-", ".tmp");
        try {
            Files.writeString(temp, text, StandardCharsets.UTF_8);
            try { Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return target;
        } finally { Files.deleteIfExists(temp); }
    }

    private static void message(String key, Object... args) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(Component.translatable("command.ae2ts.planner." + key, args), false);
    }
}
