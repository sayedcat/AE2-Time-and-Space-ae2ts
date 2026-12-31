package org.ae2ts.ae2ts.machine;

import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/** Common per-task actions for the two work lists and the ripper's single intake. */
final class ProcessingTaskButton extends Button {
    static final int WIDTH = 48, GAP = 4, PAIR = 2 * WIDTH + GAP;
    private final boolean stop;
    private ProcessingTask task;

    ProcessingTaskButton(int x, int y, boolean stop, ResourceLocation dimension, BlockPos pos, IntSupplier offset) {
        super(x, y, WIDTH, 18, Component.empty(), b -> {
            var button = (ProcessingTaskButton)b;
            var task = button.task;
            if (task == null || task.refunding()) return;
            var action = button.stop ? ProcessingTask.Action.STOP
                    : task.paused() ? ProcessingTask.Action.RESUME : ProcessingTask.Action.PAUSE;
            PacketDistributor.sendToServer(new MegastructureStatusNetwork.TaskCommand(
                    dimension, pos, task.id(), action, offset.getAsInt()));
        }, DEFAULT_NARRATION);
        this.stop = stop;
        bind(null);
    }

    void bind(ProcessingTask task) {
        this.task = task;
        active = task != null && !task.refunding();
        String key = stop ? "stop" : task != null && task.paused() ? "resume" : "pause";
        setMessage(Component.translatable("gui.ae2ts.mega." + key));
        setTooltip(active ? Tooltip.create(Component.translatable("gui.ae2ts.mega." + key + "_hint")) : null);
    }

    @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
        int x = getX(), y = getY();
        boolean hover = active && isHoveredOrFocused();
        int accent = stop ? 0xff983e36 : 0xff155d73;
        int fill = stop ? 0xfff7e4e0 : 0xffe1f2f5;
        g.fill(x, y, x+width, y+height, !active ? 0xffccd6de : hover ? accent : fill);
        if (active) g.fill(x, y, x+2, y+height, accent);
        var font = Minecraft.getInstance().font;
        g.drawString(font, getMessage(), x+(width-font.width(getMessage()))/2+1, y+5,
                !active ? 0xff6b7d88 : hover ? 0xffffffff : accent, false);
    }
}
