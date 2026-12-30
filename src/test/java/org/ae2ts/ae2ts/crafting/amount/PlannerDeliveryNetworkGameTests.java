package org.ae2ts.ae2ts.crafting.amount;

import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.Ae2ts;

import java.util.ArrayList;
import java.util.UUID;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlannerDeliveryNetworkGameTests {
    @GameTest(template = "empty", batch = "planner_delivery_network")
    public static void orderedChunks(GameTestHelper h) {
        String report = "物".repeat(PlannerDebugNetwork.CHUNK - 1) + "🕰" + "供应器\n".repeat(70000);
        var chunks = new ArrayList<PlannerDebugNetwork.Response>();
        PlannerDebugNetwork.chunks(UUID.randomUUID(), report, chunks::add);
        h.assertTrue(chunks.size() > 3 && chunks.getFirst().text().length() == PlannerDebugNetwork.CHUNK - 1, "Unicode boundary");
        var assembly = new PlannerDebugNetwork.Assembly();
        String result = null;
        for (var chunk : chunks) {
            var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), h.getLevel().registryAccess());
            try {
                h.assertTrue(result == null, "No premature write");
                PlannerDebugNetwork.Response.CODEC.encode(buf, chunk);
                result = assembly.add(PlannerDebugNetwork.Response.CODEC.decode(buf));
            } finally { buf.release(); }
        }
        h.assertTrue(report.equals(result), "Long UTF-8 log survives network round trip");
        try {
            new PlannerDebugNetwork.Assembly().add(chunks.get(1));
            h.fail("Out-of-order chunk accepted");
        } catch (IllegalArgumentException expected) {}
        try {
            var duplicate = new PlannerDebugNetwork.Assembly();
            duplicate.add(chunks.getFirst());
            duplicate.add(chunks.getFirst());
            h.fail("Duplicate chunk accepted");
        } catch (IllegalArgumentException expected) {}
        h.succeed();
    }
}
