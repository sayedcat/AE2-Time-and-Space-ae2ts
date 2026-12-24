package org.ae2ts.ae2ts;

import guideme.Guides;
import guideme.GuidesCommon;
import guideme.PageAnchor;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

import java.nio.file.Files;
import java.nio.file.Path;

@EventBusSubscriber(modid = "ae2ts", value = Dist.CLIENT)
public final class MmGuideClientSmoke {
    private static boolean started, done;
    private static int stage, frames;
    private static long deadline;

    @SubscribeEvent
    public static void frame(RenderFrameEvent.Post event) throws Exception {
        if (done || !Boolean.getBoolean("ae2ts.mmGuideSmoke")) return;
        var mc = Minecraft.getInstance();
        try {
            if (!started && mc.screen != null && mc.getOverlay() == null) {
                started = true;
                deadline = System.nanoTime() + 180_000_000_000L;
                mc.options.pauseOnLostFocus = false;
                mc.createWorldOpenFlows().openWorld("VectorSmoke", mc::stop);
            }
            if (started && System.nanoTime() > deadline) throw new AssertionError("Guide deadline");
            if (mc.player == null || mc.level == null || mc.getOverlay() != null || ++frames < 35) return;
            frames = 0;
            if (stage == 1 || stage == 3) {
                if (!(mc.screen instanceof guideme.internal.screen.GuideScreen))
                    throw new AssertionError("Guide screen did not open");
                var method = guideme.internal.screen.GuideScreen.class.getDeclaredMethod("getDocument");
                method.setAccessible(true);
                var document = (guideme.document.block.LytNode) method.invoke(mc.screen);
                String text = document.getTextContent();
                if (text.contains("Unknown item") || text.contains("Couldn't") || text.contains("No page found"))
                    throw new AssertionError(text);
                try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                    image.writeToFile(Path.of(stage == 1 ? "sieve-guide.png" : "hammer-guide.png"));
                }
            }
            if (stage == 0 || stage == 2) {
                var guide = Guides.getById(ResourceLocation.parse("ae2:guide"));
                var page = ResourceLocation.parse(stage == 0 ? "ae2mm:ae_sieve.md" : "ae2mm:ae_hammer.md");
                if (guide.getPage(page) == null) throw new AssertionError("Missing guide page " + page);
                GuidesCommon.openGuide(mc.player, guide.getId(), new PageAnchor(page, null));
            }
            if (++stage == 4) {
                Files.writeString(Path.of("result.txt"), "PASS actual MM 1.3 sieve and hammer GuideScreen block previews rendered\n");
                done = true;
                mc.stop();
            }
        } catch (Throwable failure) {
            failure.printStackTrace();
            Files.writeString(Path.of("result.txt"), "FAIL stage=" + stage + " " + failure);
            done = true;
            mc.stop();
        }
    }
}
