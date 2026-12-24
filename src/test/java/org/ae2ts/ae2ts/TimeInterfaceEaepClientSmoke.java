package org.ae2ts.ae2ts;

import appeng.client.gui.implementations.InterfaceScreen;
import appeng.client.gui.style.StyleManager;
import appeng.core.definitions.AEBlocks;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.InterfaceMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.meinterface.*;

import java.nio.file.Files;
import java.nio.file.Path;

/** Actual optional-addon widget injection regression, run only in a disposable save copy. */
@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class TimeInterfaceEaepClientSmoke {
    private static boolean started, done;
    private static int variant, frames;
    private static InterfaceScreen<?> screen;

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static long buttons(InterfaceScreen<?> target) {
        return target.children().stream().filter(child -> child.getClass().getName().equals(
                "com.glodblock.github.extendedae.client.button.ActionEPPButton")).count();
    }

    private static void checkToolbar(InterfaceScreen<?> target) {
        if (!(target instanceof TimeTechInterfaceScreen)) return;
        var controls = target.children().stream().filter(TimeInterfaceToolbarButton.class::isInstance)
                .map(TimeInterfaceToolbarButton.class::cast).toList();
        var timeMenu = (TimeTechInterfaceMenu)target.getMenu();
        check(controls.size() == (timeMenu.supportsInfinityMode() ? 4 : 3), "Surpass forms have infinity switch at toolbar bottom");
        check(timeMenu.supportsInfinityMode() == (variant == 2 || variant == 6), "Infinity button restricted to surpass forms");
        var help = target.children().stream().filter(appeng.client.gui.widgets.OpenGuideButton.class::isInstance)
                .map(net.minecraft.client.gui.components.AbstractWidget.class::cast).toList();
        check(help.size() == 1 && help.getFirst().visible, "One native EAE/AE guide button must be visible");
        var first = target.getMenu().getSlots(SlotSemantics.CONFIG).getFirst();
        int panelX = help.getFirst().getX() + help.getFirst().getWidth();
        int previousY = help.getFirst().getY();
        for (int i = 0; i < controls.size(); i++) {
            var button = controls.get(i);
            check(button.kind() == (i == 3 ? TimeInterfaceToolbarButton.Kind.INFINITY
                    : i == 2 && !timeMenu.supportsVector() ? TimeInterfaceToolbarButton.Kind.ACCELERATION
                    : TimeInterfaceToolbarButton.Kind.values()[i]), "Toolbar order");
            check(button.visible && button.getX() == help.getFirst().getX() && button.getY() > previousY,
                    "Toolbar must be visible, aligned and not overlap");
            check(button.getWidth() == 16 && button.getHeight() == 16, "Native toolbar dimensions");
            check(!button.getTooltipMessage().isEmpty(), "Button must have a name");
            previousY = button.getY();
        }
        check(panelX < (target.width - 176) / 2 + first.x, "Toolbar must be outside panel");
    }

    private static void open(Minecraft mc) {
        var style = StyleManager.loadStyleDoc(variant != 3 ? "/screens/ae2ts_time_interface.json" : "/screens/interface.json");
        if (variant != 3) {
            int tier = variant < 3 ? variant : variant - 4;
            TimeTechInterfaceHost host;
            if (variant >= 4) {
                var items = java.util.List.of(TimeTechInterfaceRegistration.TIME_PART.get(),
                        TimeTechInterfaceRegistration.CATCHUP_PART.get(), TimeTechInterfaceRegistration.SURPASS_PART.get());
                var part = items.get(tier).createPart();
                var cable = appeng.core.definitions.AEBlockEntities.CABLE_BUS.get().create(BlockPos.ZERO, AEBlocks.CABLE_BUS.block().defaultBlockState());
                cable.setLevel(mc.level);
                part.setPartHostInfo(net.minecraft.core.Direction.UP, cable, cable);
                host = part;
                var itemModel = mc.getItemRenderer().getModel(new net.minecraft.world.item.ItemStack(items.get(tier)), mc.level, mc.player, 0);
                check(itemModel != mc.getModelManager().getMissingModel(), "Part inventory model must be loaded");
                String kind = new String[]{"time", "catchup", "surpass"}[tier];
                var rear = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ae2ts", "block/me_" + kind + "_interface_back");
                check(itemModel.getQuads(null, null, net.minecraft.util.RandomSource.create()).stream()
                        .anyMatch(quad -> quad.getSprite().contents().name().equals(rear)), "Inventory rear must use approved tier texture");
                for (var modelId : part.getStaticModels().getModels())
                    check(mc.getModelManager().getModel(net.minecraft.client.resources.model.ModelResourceLocation.standalone(modelId))
                            != mc.getModelManager().getMissingModel(), "Part cable model must be loaded: " + modelId);
                var baseModel = mc.getModelManager().getModel(net.minecraft.client.resources.model.ModelResourceLocation.standalone(
                        part.getStaticModels().getModels().getFirst()));
                check(baseModel.getQuads(null, null, net.minecraft.util.RandomSource.create()).stream()
                        .anyMatch(quad -> quad.getSprite().contents().name().equals(rear)), "Installed part rear must use approved tier texture");
            } else {
            var blocks = new TimeTechInterfaceBlock[]{TimeTechInterfaceRegistration.TIME_BLOCK.get(),
                    TimeTechInterfaceRegistration.CATCHUP_BLOCK.get(), TimeTechInterfaceRegistration.SURPASS_BLOCK.get()};
            var block = new TimeTechInterfaceBlockEntity(BlockPos.ZERO, blocks[tier].defaultBlockState());
            block.setLevel(mc.level); host = block;
            }
            var menu = new TimeTechInterfaceMenu(0, mc.player.getInventory(), host);
            var keys = new appeng.api.stacks.AEKey[]{appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.DIAMOND),
                    appeng.api.stacks.AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),
                    org.ae2ts.ae2ts.substance.TimeKey.INSTANCE};
            for (int i = 0; i < keys.length; i++) {
                host.getConfig().setStack(i, new appeng.api.stacks.GenericStack(keys[i], (2048L << tier) * keys[i].getAmountPerUnit()));
                host.getStorage().setStack(i, new appeng.api.stacks.GenericStack(keys[i], (2048L << tier) * keys[i].getAmountPerUnit()));
            }
            // Emulate the GuiSync field from the server; real transport is exercised by the server menu tests.
            menu.unlimitedBits = tier == 0 ? 0 : 7;
            if(host instanceof TimeTechInterfacePart part) {
                menu.vectorAccelerationMask=part.accelerationMask();
                menu.vectorConfiguredTime=part.configuredTime();
                menu.vectorAccelerationTier=0;
            }
            host.getReturnInventory().setStack(0, new appeng.api.stacks.GenericStack(
                    appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.IRON_INGOT), Integer.MAX_VALUE));
            host.getReturnInventory().setStack(1, new appeng.api.stacks.GenericStack(
                    appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.GOLD_INGOT), 32));
            screen = new TimeTechInterfaceScreen(menu, mc.player.getInventory(), Component.literal("AE2TS interface"), style);
        } else {
            var host = (appeng.blockentity.misc.InterfaceBlockEntity) AEBlocks.INTERFACE.block().newBlockEntity(
                    BlockPos.ZERO, AEBlocks.INTERFACE.block().defaultBlockState());
            host.setLevel(mc.level);
            var menu = new InterfaceMenu(InterfaceMenu.TYPE, 0, mc.player.getInventory(), host);
            screen = new InterfaceScreen<>(menu, mc.player.getInventory(), Component.literal("AE interface control"), style);
        }
        mc.setScreen(screen);
        check(buttons(screen) == (variant == 3 ? 6 : 0), "Wrong buttons after init, variant " + variant);
        check(screen.getMenu().getSlots(SlotSemantics.CONFIG).size() == 9, "Lost config slots");
        check(screen.getMenu().getSlots(SlotSemantics.STORAGE).size() == 9, "Lost storage slots");
        if (variant != 3) {
            int tier = variant < 3 ? variant : variant - 4;
            check(!style.getText().containsKey("interface_return"), "Return row label must be removed");
            var timeMenu = (TimeTechInterfaceMenu) screen.getMenu();
            check(timeMenu.supportsUnlimited() == (tier > 0), "Only catchup and surpass support unlimited");
            check(timeMenu.isUnlimited(0) == (tier > 0), "Time interface must not show unlimited marker");
            check(timeMenu.supportsVector() == (variant < 3), "Part does not expose vector configuration");
            var slots = screen.getMenu().getSlots(TimeTechInterfaceMenu.RETURN);
            check(slots.size() == 9, "Missing return slots");
            for (int i = 0; i < 9; i++) check(slots.get(i).x == 8 + 18*i && slots.get(i).y == 131,
                    "Wrong return slot coordinates");
            check(((appeng.menu.slot.AppEngSlot) slots.get(2)).getCustomTooltip(net.minecraft.world.item.ItemStack.EMPTY) == null,
                    "Return buffer description must be removed");
            var background = style.getBackground();
            var reference = StyleManager.loadStyleDoc("/screens/ex_interface.json").getBackground();
            check(background.getSrcWidth() == reference.getSrcWidth()
                    && background.getSrcHeight() == reference.getSrcHeight(), "Size must match ExtendedAE interface");
            check(appeng.api.stacks.GenericStack.unwrapItemStack(slots.getFirst().getItem()).amount()
                    == Integer.MAX_VALUE, "Large return amount not represented exactly");
        }
        check(screen.children().size() > 9, "Native controls missing");
    }

    @SubscribeEvent
    public static void frame(RenderFrameEvent.Post event) throws Exception {
        if (done || !Boolean.getBoolean("ae2ts.interfaceEaepSmoke")) return;
        var mc = Minecraft.getInstance();
        mc.options.pauseOnLostFocus = false;
        try {
            if (!started && mc.getOverlay() == null) {
                started = true;
                mc.createWorldOpenFlows().openWorld("ArraySubmissionSmoke", mc::stop);
            }
            if (mc.player == null || mc.level == null || mc.getOverlay() != null) return;
            if (screen == null) { if (mc.screen == null) open(mc); return; }
            check(buttons(screen) == (variant == 3 ? 6 : 0), "Buttons returned, variant " + variant);
            if (++frames == 30) {
                checkToolbar(screen);
                try (var im = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                    im.writeToFile(Path.of("interface-return-" + variant + ".png"));
                }
                // Tick directly too: setScreen above intentionally does not replace the player's server menu.
                for (int i = 0; i < 20; i++) screen.containerTick();
                check(buttons(screen) == (variant == 3 ? 6 : 0), "Wrong buttons after tick");
                screen.resize(mc, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
                check(buttons(screen) == (variant == 3 ? 6 : 0), "Wrong buttons after resize");
                if(variant>=4) {
                    var watch=screen.children().stream().filter(TimeInterfaceToolbarButton.class::isInstance)
                            .map(TimeInterfaceToolbarButton.class::cast).filter(b->b.kind()==TimeInterfaceToolbarButton.Kind.ACCELERATION).findFirst().orElseThrow();
                    screen.mouseClicked(watch.getX()+8,watch.getY()+8,0);
                    check(((TimeTechInterfaceScreen)screen).accelerationPanelOpen(),"Pocket watch opens acceleration choices");
                    var m=(TimeTechInterfaceMenu)screen.getMenu();
                    check(m.vectorAccelerationMask==new int[]{1,7,15}[variant-4],"Only supported multipliers shown");
                    m.vectorConfiguredTime=50_000; // Higher tiers must render disabled.
                }
            }
            if(variant>=4&&frames==35)try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                im.writeToFile(Path.of("part-acceleration-"+variant+".png"));
            }
            if(variant>=4&&frames==40) {
                var target=(TimeTechInterfaceScreen)screen;var m=(TimeTechInterfaceMenu)target.getMenu();
                int before=m.vectorInputMode;var carried=m.getCarried().copy();
                target.mouseScrolled(0,0,0,1);
                target.mouseClicked(0,0,0);
                check(m.vectorInputMode==before&&net.minecraft.world.item.ItemStack.matches(carried,m.getCarried()),"Modal blocks underlying interactions and scrolling");
                target.resize(mc,210,150);
                check(target.accelerationPanelOpen(),"Modal survives small-window layout");
                float scale=Math.min(1F,Math.min(202F/230,142F/177));
                int left=(int)((210-230*scale)/2),top=(int)((150-177*scale)/2);
                check(target.getExclusionZones().stream().anyMatch(r->r.getX()==left&&r.getY()==top&&r.getWidth()==(int)Math.ceil(230*scale)),"JEI exclusion uses scaled modal bounds");
                target.mouseClicked(left+190*scale,top+159*scale,1);
                check(!target.accelerationPanelOpen(),"Scaled return rectangle accepts native right click");
                target.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
                var watch=target.children().stream().filter(TimeInterfaceToolbarButton.class::isInstance)
                        .map(TimeInterfaceToolbarButton.class::cast).filter(b->b.kind()==TimeInterfaceToolbarButton.Kind.ACCELERATION).findFirst().orElseThrow();
                target.mouseClicked(watch.getX()+8,watch.getY()+8,1);
                check(target.accelerationPanelOpen(),"Pocket watch accepts native right click");
                target.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE,0,0);
                check(!target.accelerationPanelOpen(),"Escape returns to interface");
            }
            if ((variant == 2 || variant == 6) && frames == 45) {
                var m = (TimeTechInterfaceMenu)screen.getMenu();
                var infinity = screen.children().stream().filter(TimeInterfaceToolbarButton.class::isInstance)
                        .map(TimeInterfaceToolbarButton.class::cast)
                        .filter(b -> b.kind() == TimeInterfaceToolbarButton.Kind.INFINITY).findFirst().orElseThrow();
                var off = infinity.getTooltipMessage().get(1).getString();
                m.infinityMode = true; // Emulate the independently tested server synchronization.
                check(!off.equals(infinity.getTooltipMessage().get(1).getString()),"Infinity tooltip follows synchronized state");
            }
            if (variant == 6 && frames == 50) try (var im = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                im.writeToFile(Path.of("surpass-part-infinity-on.png"));
            }
            if (variant == 2 && frames == 50) try (var im = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                im.writeToFile(Path.of("surpass-block-infinity-on.png"));
            }
            if (frames < 60) return;
            checkToolbar(screen);
            System.out.println("AE2TS_EAEP_INTERFACE_VARIANT_PASSED " + variant);
            variant++; frames = 0;
            if (variant < 7) { open(mc); return; }
            Files.writeString(Path.of("interface-eaep-result.txt"),
                    "PASSED: three blocks and three parts preserve stock/return slots, tier limits and EAEP filtering through init, 20 ticks and resize; both surpass forms have infinity switch at toolbar bottom with state tooltip; parts have loaded models, IO and pocket watch, supported/disabled multiplier rows, modal interaction blocking, scaled return and JEI exclusion, Escape, without vector management; vanilla interface retains all six scale buttons.");
            done = true; mc.stop();
        } catch (Throwable failure) {
            failure.printStackTrace();
            Files.writeString(Path.of("interface-eaep-result.txt"), "FAILED variant=" + variant + " " + failure);
            done = true; mc.stop();
        }
    }
}
