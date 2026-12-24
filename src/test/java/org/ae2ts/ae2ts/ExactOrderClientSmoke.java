package org.ae2ts.ae2ts;

import appeng.client.gui.me.crafting.CraftAmountScreen;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.NumberEntryWidget;
import appeng.menu.me.crafting.CraftAmountMenu;
import appeng.menu.me.crafting.CraftConfirmMenu;
import appeng.menu.me.crafting.CraftingPlanSummaryEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Disposable client check of the actual transformed AE entry and confirmation screens. */
@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class ExactOrderClientSmoke {
    private static boolean started, done;
    private static CraftConfirmScreen capture;
    @SubscribeEvent public static void rendered(net.neoforged.neoforge.client.event.ScreenEvent.Render.Post event) {
        if(capture==null || event.getScreen()!=capture) return;
        try {
            event.getGuiGraphics().flush();
            try(var image=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())) {
                image.writeToFile(Path.of("exact-order-confirmation.png"));
            }
            Files.writeString(Path.of("exact-order-smoke-result.txt"),"PASSED");
            System.out.println("AE2TS_EXACT_ORDER_ENTRY_CONFIRMATION_CLIENT_PASSED");
        }catch(Throwable failure){failure.printStackTrace();}
        finally{capture=null;Minecraft.getInstance().stop();}
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event) {
        if (!Boolean.getBoolean("ae2ts.exactOrderSmoke") || done) return;
        var mc=Minecraft.getInstance();
        if (!started && mc.getOverlay()==null && mc.screen!=null) {
            started=true; mc.createWorldOpenFlows().openWorld("ExactOrderSmoke",mc::stop);
        }
        if (mc.level==null || mc.player==null || mc.getOverlay()!=null || mc.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen) return;
        done=true;
        try {
            var host=(appeng.blockentity.misc.InterfaceBlockEntity)appeng.core.definitions.AEBlocks.INTERFACE.block()
                    .newBlockEntity(net.minecraft.core.BlockPos.ZERO,appeng.core.definitions.AEBlocks.INTERFACE.block().defaultBlockState());
            host.setLevel(mc.level);
            var amountMenu=new CraftAmountMenu(1,mc.player.getInventory(),host);
            var amountScreen=new CraftAmountScreen(amountMenu,mc.player.getInventory(),Component.literal("Order amount"),
                    StyleManager.loadStyleDoc("/screens/craft_amount.json"));
            mc.setScreen(amountScreen);
            var field=CraftAmountScreen.class.getDeclaredField("amountToCraft");field.setAccessible(true);
            var number=(NumberEntryWidget)field.get(amountScreen);
            var widget=(OrderEntryWidget)number;
            var graphics=new GuiGraphics(mc,mc.renderBuffers().bufferSource());
            var buttonField=CraftAmountScreen.class.getDeclaredField("next");buttonField.setAccessible(true);
            var next=(net.minecraft.client.gui.components.Button)buttonField.get(amountScreen);
            for(String text:new String[]{"5k","5K","1.5M","1e65536",OrderAmount.REFERENCE_EXPRESSION,"64*9",
                    "2e((6.02e23)^(6.02e23))","1e((6.02e23)^(6.02e23)+65536)"}) {
                widget.ae2ts$setOrderText(text); amountScreen.render(graphics,0,0,0); graphics.flush();
                if(!next.active)throw new AssertionError("Valid input disabled: "+text);
                if(!widget.ae2ts$orderAmount().equals(OrderAmount.parse(text)))throw new AssertionError("Changed input");
            }
            var textFieldMember=NumberEntryWidget.class.getDeclaredField("textField");textFieldMember.setAccessible(true);
            var textField=(appeng.client.gui.widgets.ConfirmableTextField)textFieldMember.get(number);
            for(var sample:new String[][]{{"9999k","9999000"},{"10000000","10M"},
                    {"9223372036854775807","9.223372036854775807E"},
                    {"9223372036854775808","9.223372036854775808e18"},{"1e33","1e33"},
                    {OrderAmount.REFERENCE_EXPRESSION,"1e((6.02e23)^(6.02e23))"},
                    {"20e((6.02e23)^(6.02e23))","2e((6.02e23)^(6.02e23)+1)"}}) {
                widget.ae2ts$setOrderText(sample[0]);amountScreen.render(graphics,0,0,0);graphics.flush();
                if(!textField.getTooltipMessage().getFirst().getString().equals("= "+sample[1]))
                    throw new AssertionError("Wrong quantity hover: "+sample[0]+" -> "+textField.getTooltipMessage());
                if(!widget.ae2ts$orderText().equals(sample[0])||!next.active)throw new AssertionError("Hover changed order input");
            }
            for(String text:new String[]{"0","-1","1e-3","NaN"}) {
                widget.ae2ts$setOrderText(text); amountScreen.render(graphics,0,0,0);graphics.flush();
                if(next.active)throw new AssertionError("Invalid input accepted: "+text);
            }
            widget.ae2ts$setOrderText("2147483647");
            var add=NumberEntryWidget.class.getDeclaredMethod("addQty",long.class);add.setAccessible(true);add.invoke(number,1L);
            if(widget.ae2ts$orderAmount().asLong().orElseThrow()!=2147483648L)throw new AssertionError("Button capped at int max");
            widget.ae2ts$setOrderText("1e65536"); add.invoke(number,1L);
            if(!widget.ae2ts$orderText().equals("1e65536"))throw new AssertionError("Button replaced huge quantity");
            var summary=new ExactPlanSummary(ExactCount.of(OrderAmount.parse("1e65536")).multiply(3),"1e65536",true,
                    List.of(new ExactPlanSummary.Entry(appeng.api.stacks.AEItemKey.of(Items.DIAMOND),ExactCount.ZERO,
                            ExactCount.ZERO,ExactCount.of(OrderAmount.parse("1e65536"))),
                            new ExactPlanSummary.Entry(appeng.api.stacks.AEItemKey.of(Items.IRON_INGOT),
                                    ExactCount.of(OrderAmount.parse("1e65536")).subtract(123),ExactCount.of(123),ExactCount.ZERO)));
            var confirmMenu=new CraftConfirmMenu(2,mc.player.getInventory(),host);confirmMenu.setPlan(summary);
            var confirm=new CraftConfirmScreen(confirmMenu,mc.player.getInventory(),Component.literal("Plan"),
                    StyleManager.loadStyleDoc("/screens/craft_confirm.json"));
            mc.player.containerMenu=confirmMenu;
            mc.setScreen(confirm);
            mc.getMainRenderTarget().bindWrite(true);
            com.mojang.blaze3d.systems.RenderSystem.clear(256,Minecraft.ON_OSX);
            confirm.render(graphics,0,0,0);graphics.flush();
            var startField=CraftConfirmScreen.class.getDeclaredField("start");startField.setAccessible(true);
            if(((net.minecraft.client.gui.components.Button)startField.get(confirm)).active)throw new AssertionError("Oversized plan start enabled");
            var huge=ExactCount.of(OrderAmount.parse("1e65536"));
            var infiniteRow=new ExactPlanSummary.Entry(appeng.api.stacks.AEItemKey.of(Items.IRON_INGOT),huge.subtract(Long.MAX_VALUE),ExactCount.of(Long.MAX_VALUE),ExactCount.ZERO,true);
            var tableField=CraftConfirmScreen.class.getDeclaredField("table");tableField.setAccessible(true);var table=tableField.get(confirm);
            var tooltip=appeng.client.gui.me.crafting.CraftConfirmTableRenderer.class.getDeclaredMethod("getEntryTooltip",CraftingPlanSummaryEntry.class);tooltip.setAccessible(true);
            var hover=(java.util.List<Component>)tooltip.invoke(table,infiniteRow);
            if(hover.stream().noneMatch(c->c.getString().contains("Infinite replenishment")||c.getString().contains("无限补全")))throw new AssertionError("Infinite missing suffix absent");
            var overlay=appeng.client.gui.me.crafting.CraftConfirmTableRenderer.class.getDeclaredMethod("getEntryOverlayColor",CraftingPlanSummaryEntry.class);overlay.setAccessible(true);
            if(((Integer)overlay.invoke(table,infiniteRow))!=0)throw new AssertionError("Infinite replenishment marked red");
            var available=CraftConfirmMenu.class.getDeclaredField("cpuBytesAvail");available.setAccessible(true);
            var noCpu=CraftConfirmMenu.class.getDeclaredField("noCPU");noCpu.setAccessible(true);noCpu.setBoolean(confirmMenu,false);
            confirmMenu.setPlan(new ExactPlanSummary(huge.multiply(3),"1e65536",false,List.of(infiniteRow)));
            available.setLong(confirmMenu,Long.MAX_VALUE);confirm.render(graphics,0,0,0);graphics.flush();
            if(!((net.minecraft.client.gui.components.Button)startField.get(confirm)).active)throw new AssertionError("Infinite CPU cannot start exact order");
            available.setLong(confirmMenu,Long.MAX_VALUE-1);confirm.render(graphics,0,0,0);graphics.flush();
            if(((net.minecraft.client.gui.components.Button)startField.get(confirm)).active)throw new AssertionError("Max minus one CPU became infinite");
            available.setLong(confirmMenu,Long.MAX_VALUE);
            var monitorMenu=new appeng.menu.me.crafting.CraftingCPUMenu(appeng.menu.me.crafting.CraftingCPUMenu.TYPE,4,mc.player.getInventory(),host);
            var monitor=new appeng.client.gui.me.crafting.CraftingCPUScreen<>(monitorMenu,mc.player.getInventory(),Component.literal("Exact monitor"),StyleManager.loadStyleDoc("/screens/crafting_cpu.json"));
            mc.player.containerMenu=monitorMenu;mc.setScreen(monitor);
            var status=new appeng.menu.me.crafting.CraftingStatus(true,0,Long.MAX_VALUE,Long.MAX_VALUE,List.of(new ExactStatusEntry(1,appeng.api.stacks.AEItemKey.of(Items.DIAMOND),ExactCount.ZERO,ExactCount.ONE,huge)),false);
            monitor.postUpdate(status);monitor.postUpdate(status);
            var entries=((org.ae2ts.ae2ts.mixin.CraftingCPUScreenAccessor)monitor).ae2ts$getVisualEntries();
            if(!(entries.getFirst() instanceof ExactStatusEntry exact)||exact.pending.compareTo(huge)!=0)throw new AssertionError("Client monitor lost exact rows");
            monitor.render(graphics,0,0,0);graphics.flush();
            var statusTableField=appeng.client.gui.me.crafting.CraftingCPUScreen.class.getDeclaredField("table");statusTableField.setAccessible(true);
            var statusTooltip=appeng.client.gui.me.crafting.CraftingStatusTableRenderer.class.getDeclaredMethod("getEntryTooltip",appeng.menu.me.crafting.CraftingStatusEntry.class);statusTooltip.setAccessible(true);
            var statusHover=(java.util.List<Component>)statusTooltip.invoke(statusTableField.get(monitor),entries.getFirst());
            if(statusHover.stream().noneMatch(c->c.getString().contains(huge.display())))throw new AssertionError("Monitor tooltip clipped exact count");
            mc.player.containerMenu=confirmMenu;mc.setScreen(confirm);
            capture=confirm;
        } catch(Throwable failure) {
            failure.printStackTrace();
            try{Files.writeString(Path.of("exact-order-smoke-result.txt"),"FAILED: "+failure);}catch(Exception ignored){}
            mc.stop();
        }
    }
}
