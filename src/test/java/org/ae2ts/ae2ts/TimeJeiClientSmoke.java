package org.ae2ts.ae2ts;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.integration.jei.TimeJeiPlugin;
import org.ae2ts.ae2ts.substance.TimeDisplay;
import org.ae2ts.ae2ts.substance.TimeKey;

/** Launches a separate disposable test world, checks the real JEI runtime, then exits. */
@JeiPlugin
@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class TimeJeiClientSmoke implements IModPlugin {
    private static boolean started;
    private static IJeiRuntime runtime;
    private static boolean done;
    @Override public ResourceLocation getPluginUid() { return ResourceLocation.fromNamespaceAndPath("ae2ts", "time_jei_smoke"); }
    @Override public void onRuntimeAvailable(IJeiRuntime value) { runtime = value; }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event) {
        if (!Boolean.getBoolean("ae2ts.timeJeiSmoke") || done) return;
        var mc = Minecraft.getInstance();
        if (!started && mc.getOverlay() == null && mc.screen != null) {
            started = true;
            mc.createWorldOpenFlows().openWorld("TimeJeiSmoke", mc::stop);
        }
        if (runtime == null || mc.level == null || mc.player == null || mc.getOverlay() != null) return;
        done = true;
        try {
            var manager = runtime.getIngredientManager();
            if (!manager.getRegisteredIngredientTypes().contains(TimeJeiPlugin.TYPE)) throw new AssertionError("Time JEI type unregistered");
            if (!manager.getAllIngredients(TimeJeiPlugin.TYPE).isEmpty()) throw new AssertionError("Time is in browsable JEI ingredients");
            var filter = runtime.getIngredientFilter();
            var oldFilter = filter.getFilterText();
            filter.setFilterText("@ae2ts");
            if (!filter.getFilteredIngredients(TimeJeiPlugin.TYPE).isEmpty()) throw new AssertionError("Time appears in JEI search");
            filter.setFilterText(oldFilter);
            var typed = manager.createTypedIngredient(TimeJeiPlugin.TYPE, TimeKey.INSTANCE).orElseThrow();
            var screen = new ProbeScreen();
            mc.setScreen(screen);
            var hit = runtime.getScreenHelper().getClickableIngredientUnderMouse(screen, 25, 25)
                    .filter(it -> it.getIngredient() == TimeKey.INSTANCE).findFirst().orElseThrow();
            if (hit.getArea().getX() != 20 || hit.getArea().getY() != 20 || hit.getArea().getWidth() != 16 || hit.getArea().getHeight() != 16) throw new AssertionError("Wrong time hover bounds");
            var bookmarks = runtime.getBookmarkManager();
            boolean already = bookmarks.contains(typed);
            if (!already && !bookmarks.add(hit.getTypedIngredient())) throw new AssertionError("Cannot bookmark time");
            if (!bookmarks.contains(typed)) throw new AssertionError("Time bookmark missing");
            var codec = manager.getIngredientCodec(TimeJeiPlugin.TYPE);
            var encoded = codec.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, TimeKey.INSTANCE).getOrThrow();
            if (codec.parse(com.mojang.serialization.JsonOps.INSTANCE, encoded).getOrThrow() != TimeKey.INSTANCE)
                throw new AssertionError("Time bookmark cannot reload");
            if (!already && !bookmarks.remove(typed)) throw new AssertionError("Cannot remove time bookmark");
            if (!TimeJeiPlugin.HELPER.getCheatItemStack(TimeKey.INSTANCE).isEmpty()) throw new AssertionError("Time has a cheat item");
            TimeJeiPlugin.RENDERER.render(new net.minecraft.client.gui.GuiGraphics(mc, mc.renderBuffers().bufferSource()), TimeKey.INSTANCE);
            checkMachineCounts(mc);
            java.nio.file.Files.writeString(java.nio.file.Path.of("time-jei-smoke-result.txt"), "PASSED");
            System.out.println("AE2TS_TIME_JEI_SEARCH_HOVER_BOOKMARK_AND_CODEC_PASSED");
        } catch (Throwable error) {
            error.printStackTrace();
            try { java.nio.file.Files.writeString(java.nio.file.Path.of("time-jei-smoke-result.txt"), "FAILED: " + error); }
            catch (java.io.IOException ignored) { }
        } finally { mc.stop(); }
    }
    private static void checkMachineCounts(Minecraft mc) throws Exception {
        var engraverMenu = new org.ae2ts.ae2ts.engraver.TimeEngraverMenu(1, mc.player.getInventory(),
                (org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity)null);
        var input = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 65536);
        var output = new net.minecraft.world.item.ItemStack(Item.ModItem.TIME_PROCESSOR.get(), 18432);
        engraverMenu.slots.get(0).set(input);
        engraverMenu.slots.get(1).set(output);
        var engraver = new org.ae2ts.ae2ts.engraver.TimeEngraverScreen(engraverMenu, mc.player.getInventory(),
                Component.translatable("block.ae2ts.time_engraver"));
        mc.setScreen(engraver);
        var graphics = new net.minecraft.client.gui.GuiGraphics(mc, mc.renderBuffers().bufferSource());
        mc.getMainRenderTarget().bindWrite(true);
        com.mojang.blaze3d.systems.RenderSystem.clear(256, Minecraft.ON_OSX);
        engraver.render(graphics, -1, -1, 0);
        graphics.flush();
        try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(java.nio.file.Path.of("machine-count-engraver.png"));
        }
        if (input.getCount() != 65536 || output.getCount() != 18432)
            throw new AssertionError("Count rendering modified actual inventory");
        var injectorMenu = new org.ae2ts.ae2ts.injector.TimeInjectorMenu(2, mc.player.getInventory(),
                (org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity)null);
        injectorMenu.slots.get(0).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,256));
        var injector = new org.ae2ts.ae2ts.injector.TimeInjectorScreen(injectorMenu, mc.player.getInventory(),
                Component.translatable("block.ae2ts.time_injector"));
        mc.setScreen(injector);
        injector.render(graphics, -1, -1, 0);
        graphics.flush();
        try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(java.nio.file.Path.of("machine-count-injector.png"));
        }
        long[] amounts = {1,64,256,1000,1001,1500,1599,9999,10000,65536,18432,
                999999,1000000,1999999,65999999,999999999,1000000000,Long.MAX_VALUE};
        String[] expected = {"1","64","256","1000","1K","1.5K","1.5K","9.9K","10K","65K","18K",
                "999K","1M","1.9M","65M","999M","1B","9.2E"};
        var originalLocale = java.util.Locale.getDefault();
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMANY);
            for (int i=0;i<amounts.length;i++)
                if (!org.ae2ts.ae2ts.client.MachineStackCount.format(amounts[i]).equals(expected[i]))
                    throw new AssertionError("Count unit/boundary mismatch: " + amounts[i]);
        } finally { java.util.Locale.setDefault(originalLocale); }
        System.out.println("AE2TS_MACHINE_COUNTS_RENDER_PRECISION_AND_UNITS_PASSED");
    }
    private static final class ProbeScreen extends Screen implements TimeDisplay {
        ProbeScreen() { super(Component.literal("Time resource test")); }
        @Override public Rect2i timeBounds() { return new Rect2i(20, 20, 16, 16); }
    }
}
