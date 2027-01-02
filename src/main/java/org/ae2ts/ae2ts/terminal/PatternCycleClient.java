package org.ae2ts.ae2ts.terminal;

import appeng.menu.SlotSemantics;
import appeng.menu.me.items.PatternEncodingTermMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class PatternCycleClient {
    @SubscribeEvent
    public static void init(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)
                || !(screen.getMenu() instanceof PatternEncodingTermMenu menu)) return;
        var blanks = menu.getSlots(SlotSemantics.BLANK_PATTERN);
        if (!blanks.isEmpty()) event.addListener(new CycleButton(screen,menu,blanks.getFirst()));
    }

    @SubscribeEvent
    public static void position(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen
                && screen.getMenu() instanceof PatternEncodingTermMenu) {
            for (var widget : screen.children()) if (widget instanceof CycleButton button) button.align();
        }
    }

    private static final class CycleButton extends Button {
        private final AbstractContainerScreen<?> screen;
        private final PatternEncodingTermMenu menu;
        private final Slot blank;

        CycleButton(AbstractContainerScreen<?> screen, PatternEncodingTermMenu menu, Slot blank) {
            super(0,0,12,12,Component.translatable("gui.ae2ts.pattern_cycle"),
                    button -> PacketDistributor.sendToServer(new PatternCycle.Request(menu.containerId,menu.getMode())),
                    DEFAULT_NARRATION);
            this.screen = screen;
            this.menu = menu;
            this.blank = blank;
            setTooltip(Tooltip.create(getMessage().copy().append("\n")
                    .append(Component.translatable("gui.ae2ts.pattern_cycle.hint").withColor(0xbcc5dc))));
        }

        void align() {
            // Anchor to the actual slot, including WTLib's in-place terminal size changes.
            setPosition(screen.getGuiLeft()+blank.x-14,screen.getGuiTop()+blank.y+2);
            visible = blank.x >= 0 && blank.y >= 0 && PatternCycle.supports(menu)
                    && !TerminalPartitionClient.active(screen);
        }

        @Override public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            int x=getX(), y=getY();
            boolean hover=isHoveredOrFocused();
            g.fill(x,y,x+12,y+12,hover?0xfff4f5ff:0xff454358);
            g.fill(x+1,y+1,x+11,y+11,hover?0xff7b86b7:0xff9ca1b8);
            g.fill(x+1,y+1,x+11,y+2,0xffbcc1d5);
            g.fill(x+1,y+10,x+11,y+11,0xff777c94);
            int top=0xfff8f8ff, bottom=hover?0xffc2ffff:0xff363b63;
            g.fill(x+2,y+4,x+10,y+5,top);
            g.fill(x+7,y+2,x+8,y+3,top);
            g.fill(x+8,y+3,x+9,y+6,top);
            g.fill(x+7,y+6,x+8,y+7,top);
            g.fill(x+2,y+7,x+10,y+8,bottom);
            g.fill(x+4,y+5,x+5,y+6,bottom);
            g.fill(x+3,y+6,x+4,y+9,bottom);
            g.fill(x+4,y+9,x+5,y+10,bottom);
        }
    }

    private PatternCycleClient() {}
}
