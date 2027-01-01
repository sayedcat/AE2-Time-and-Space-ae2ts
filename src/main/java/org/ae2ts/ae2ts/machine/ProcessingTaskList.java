package org.ae2ts.ae2ts.machine;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.ae2ts.ae2ts.machine.MegastructureStatusNetwork.View;

/** Shared work rows, controls and scrolling for the three megastructure monitors. */
final class ProcessingTaskList {
    static final int MAX_WIDTH = 520, MAX_HEIGHT = 326;
    private static final int STEP = 50, HEIGHT = 46;
    private final int left, top, width, bottom;
    private final int visibleRows;
    private final IntConsumer request;
    private final List<ProcessingTaskButton> controls = new ArrayList<>();
    private final Button previous, next;
    private View view;
    private int offset;

    ProcessingTaskList(int x, int firstRow, int panelWidth, int panelBottom, ResourceLocation dimension,
                       BlockPos pos, View view, Consumer<Button> add, IntConsumer request) {
        this.left = x+12;
        this.top = firstRow;
        this.width = panelWidth-24;
        this.bottom = panelBottom;
        this.request = request;
        int limit = view.reverse() == null ? MegastructureStatusNetwork.PAGE_SIZE : MegastructureStatusNetwork.RIPPER_ROWS;
        int footer = view.reverse() == null ? 26 : 24;
        visibleRows = Math.clamp((bottom-top-footer)/STEP, 1, limit);
        previous = new FlatButton(left+width-50, bottom-25, 24, 18, Component.literal("↑"), b -> move(-visibleRows), false);
        next = new FlatButton(left+width-24, bottom-25, 24, 18, Component.literal("↓"), b -> move(visibleRows), false);
        add.accept(previous);
        add.accept(next);
        for (int i=0; i<visibleRows; i++) {
            int xButton = controlsX();
            for (boolean stop : new boolean[]{false, true}) {
                var button = new ProcessingTaskButton(xButton,rowY(i)+17,stop,dimension,pos,() -> this.view.offset());
                controls.add(button);
                add.accept(button);
                xButton += ProcessingTaskButton.WIDTH + ProcessingTaskButton.GAP;
            }
        }
        bind(view);
    }

    int controlsX() { return left+width-13-ProcessingTaskButton.PAIR; }
    int rowY(int i) { return top+i*STEP; }
    int offset() { return offset; }
    int size() {
        int count = view.reverse() == null ? view.rows().size() : view.reverse().rows().size();
        return Math.min(visibleRows, count);
    }

    void bind(View view) {
        this.view = view;
        offset = view.offset();
        for (int i=0; i<controls.size(); i++) {
            var button = controls.get(i);
            int index = i/2;
            button.visible = index < size();
            button.bind(!button.visible ? null : view.reverse() == null
                    ? view.rows().get(index).control() : view.reverse().rows().get(index).control());
        }
        previous.active = offset > 0;
        next.active = (long)offset+visibleRows < view.totalTasks();
    }

    private void move(int delta) {
        int target = Math.clamp((long)offset+delta, 0, Math.max(0, view.totalTasks()-visibleRows));
        if (target != offset) {
            offset = target;
            request.accept(target);
        }
    }

    boolean scroll(double x, double y, double delta) {
        if (delta == 0 || x<left-12 || x>=left+width+12 || y<top-12 || y>=bottom-28) return false;
        move(delta>0 ? -1 : 1);
        return true;
    }

    boolean overControl(double x, double y) {
        for (var button : controls) if (button.visible && button.isMouseOver(x,y)) return true;
        return false;
    }

    boolean overRow(int i, double x, double y) {
        return x>=left && x<left+width-7 && y>=rowY(i) && y<rowY(i)+HEIGHT;
    }

    void render(GuiGraphics g, int headingY) {
        var font = Minecraft.getInstance().font;
        var numbers = NumberFormat.getIntegerInstance(Locale.ROOT);
        String total = numbers.format(view.totalTasks());
        g.drawString(font, Component.translatable("gui.ae2ts.mega.recipes", total), left, headingY, 0xff243a4a, false);
        if (size()==0) {
            g.drawString(font, Component.translatable("gui.ae2ts.mega.empty"), left+6, top+10, 0xff677b89, false);
            return;
        }
        for (int i=0; i<size(); i++) g.fill(left, rowY(i), left+width-7, rowY(i)+HEIGHT, 0xffbecdd8);
        int last = Math.min(view.totalTasks(), view.offset()+size());
        g.drawString(font, Component.translatable("gui.ae2ts.mega.range", numbers.format(view.offset()+1L),
                numbers.format(last), total), left, bottom-20, 0xff677b89, false);
    }

    static final class FlatButton extends Button {
        private final boolean close;
        FlatButton(int x,int y,int w,int h,Component text,OnPress action,boolean close){super(x,y,w,h,text,action,DEFAULT_NARRATION);this.close=close;}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            if(!close||isHoveredOrFocused())g.fill(getX(),getY(),getX()+width,getY()+height,close?0xff344d5d:isHoveredOrFocused()?0xffcbdce7:0xffbecdd8);
            g.drawCenteredString(Minecraft.getInstance().font,getMessage(),getX()+width/2,getY()+(height-8)/2,close?0xffe7f0f7:active?0xff286b86:0xff8295a0);
        }
    }
}
