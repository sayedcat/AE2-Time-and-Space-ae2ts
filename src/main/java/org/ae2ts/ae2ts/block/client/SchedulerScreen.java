package org.ae2ts.ae2ts.block.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;
import org.ae2ts.ae2ts.block.LaserProcessingCenterStructure;
import org.ae2ts.ae2ts.block.SchedulerCatalog;
import org.ae2ts.ae2ts.block.SchedulerPlacement;
import org.ae2ts.ae2ts.block.SchedulerSelection;

public final class SchedulerScreen extends Screen {
    private static final int PER_PAGE = 8;
    private static final int ACCENT = 0xFF82EFCE;
    private static final int LIGHT = 0xFFB6DFFF;
    private final InteractionHand hand;
    private final Direction towardPlayer;
    private final List<Integer> choices = new ArrayList<>();
    private final List<Card> cards = new ArrayList<>();
    private final Map<Model, Thumbnail> thumbnails = new HashMap<>();
    private int selected, page, left, top, span, footer;
    private int length = 4;
    private Direction direction;

    public static void open(InteractionHand hand) {
        Minecraft.getInstance().setScreen(new SchedulerScreen(hand));
    }

    private SchedulerScreen(InteractionHand hand) {
        super(Component.literal("多方块结构调度器"));
        this.hand = hand;
        var player = Minecraft.getInstance().player;
        var stack = player == null ? ItemStack.EMPTY : player.getItemInHand(hand);
        towardPlayer = player == null ? Direction.NORTH : player.getDirection().getOpposite();
        int count = SchedulerCatalog.entries().size();
        var choice = SchedulerSelection.read(stack);
        selected = choice == null ? 0 : choice.id();
        if (SchedulerCatalog.laser(selected)) length = SchedulerCatalog.laserLength(selected);
        direction = towardPlayer;
        if (choice != null && SchedulerCatalog.hasFacing(selected))
            direction = SchedulerCatalog.indicatedDirection(selected, choice.facing());

        // Group length variants in the picker only. Saved selections keep their exact blueprint ID.
        for (int id = 0; id < count; id++) {
            if (SchedulerCatalog.laser(id) && id != SchedulerCatalog.laserId(length)) continue;
            if (id == selected) page = choices.size() / PER_PAGE;
            choices.add(id);
        }
    }

    private Direction facing() {
        return SchedulerCatalog.fromIndicatedDirection(selected, direction);
    }

    private void choose(int id) {
        selected = id;
        if (SchedulerCatalog.hasFacing(id) && !SchedulerCatalog.supports(id, direction)) direction = towardPlayer;
        init();
    }

    private Button button(String text, int x, int y, int w, boolean activeChoice, Runnable onClick) {
        var label = Component.literal(text);
        if (activeChoice) label.withColor(ACCENT & 0xFFFFFF);
        return addRenderableWidget(Button.builder(label, b -> onClick.run()).bounds(x, y, w, 18).build());
    }

    @Override protected void init() {
        clearWidgets();
        cards.clear();
        span = Math.min(width - 24, 468);
        left = (width - span) / 2;
        top = Math.max(8, (height - 312) / 2);
        int row = (height - 2 * top - 24 - 90) / 2;
        footer = top + 24 + 2 * row;
        button("上一页", left + span - 130, top, 46, false, () -> { page--; init(); }).active = page > 0;
        button("下一页", left + span - 46, top, 46, false, () -> { page++; init(); }).active = (page + 1) * PER_PAGE < choices.size();

        int count = Math.min(PER_PAGE, choices.size() - page * PER_PAGE);
        int columns = (count + 1) / 2;
        int stride = (span + 4) / columns;
        for (int i = 0; i < count; i++) {
            int choice = choices.get(page * PER_PAGE + i);
            int id = SchedulerCatalog.laser(choice) ? SchedulerCatalog.laserId(length) : choice;
            int offset = i < columns ? 0 : (2 * columns - count) * stride / 2;
            int x = left + offset + i % columns * stride, y = top + 24 + i / columns * row;
            var model = new Model(id, id == selected ? facing() : Direction.NORTH);
            cards.add(new Card(x, y, stride - 4, row - 23, id,
                    thumbnails.computeIfAbsent(model, SchedulerScreen::sample)));
            button(SchedulerLabels.name(id), x, y + row - 22, stride - 4, id == selected, () -> choose(id));
        }
        if (SchedulerCatalog.hasFacing(selected)) {
            var dirs = new Direction[]{towardPlayer, towardPlayer.getOpposite(), towardPlayer.getClockWise(),
                    towardPlayer.getCounterClockWise(), Direction.UP, Direction.DOWN};
            String[] relative = {"朝我", "向前", "向左", "向右"};
            int n = SchedulerCatalog.supports(selected, Direction.UP) ? 6 : 4;
            for (int i = 0; i < n; i++) {
                var d = dirs[i];
                String side = SchedulerLabels.axis(d);
                String label = i < 4 ? relative[i] + " · " + side : "向" + side;
                int x = left + i * (span + 3) / n;
                button(label, x, footer + 19, left + (i + 1) * (span + 3) / n - x - 3,
                        direction == d, () -> { direction = d; init(); });
            }
        }
        if (SchedulerCatalog.laser(selected)) {
            int min = LaserProcessingCenterStructure.MIN_LENGTH, max = LaserProcessingCenterStructure.MAX_LENGTH;
            int step = Math.min(36, (span - 98) / (max - min + 1));
            for (int i = min; i <= max; i++) {
                int n = i;
                button(Integer.toString(n), left + span - (max - n + 1) * step + 3, footer + 41, step - 3,
                        n == length, () -> {
                            length = n;
                            choose(SchedulerCatalog.laserId(n));
                        });
            }
        }
        button("选择并显示范围", left + span - 126, footer + 69, 126, false, () -> {
            PacketDistributor.sendToServer(new SchedulerSelection.Select(selected, facing().ordinal(), hand == InteractionHand.OFF_HAND));
            onClose();
        });
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0) {
            for (var card : cards) {
                if (card.contains(x, y)) {
                    choose(card.id());
                    return true;
                }
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xFF1E202C);
        g.fill(left - 7, top - 6, left + span + 7, footer + 93, 0xFF2D3041);
        g.drawString(font, title, left, top + 5, 0xFFFFFF);
        g.drawCenteredString(font, (page + 1) + "/" + ((choices.size() + PER_PAGE - 1) / PER_PAGE),
                left + span - 65, top + 5, LIGHT);
        for (var card : cards) {
            int x = card.x(), y = card.y(), w = card.w(), h = card.h();
            g.fill(x, y, x + w, y + h, card.id() == selected ? 0xFF334F59 : 0xFF232636);
            if (card.id() == selected) g.renderOutline(x, y, w, h, ACCENT);
            else if (card.contains(mouseX, mouseY)) g.renderOutline(x, y, w, h, LIGHT);
            renderThumbnail(g, card);
        }
        g.fill(left, footer, left + span, footer + 1, 0xFF636980);
        g.drawString(font, SchedulerLabels.name(selected) + "   " + SchedulerLabels.direction(selected, facing()),
                left + 1, footer + 6, ACCENT);
        String extent = SchedulerLabels.size(SchedulerPlacement.bounds(selected, facing()));
        g.drawString(font, extent, left + span - font.width(extent), footer + 6, LIGHT);
        if (!SchedulerCatalog.hasFacing(selected)) {
            String note = SchedulerCatalog.orientation(selected) == SchedulerCatalog.Orientation.UPRIGHT_EYE
                    ? "对准朝上的寰眼核心，可按现有材料分批补建" : "结构沿世界坐标轴搭建，转身不会改变布局";
            g.drawCenteredString(font, note, width / 2, footer + 24, 0xE4E6F4);
        }
        if (SchedulerCatalog.laser(selected)) {
            g.drawString(font, SchedulerLabels.length(selected), left + 1, footer + 46, 0xFFFFFF);
        } else {
            String tip = SchedulerCatalog.hasFacing(selected) ? "选定方位后转身只移动范围，已有控制器优先沿用原朝向"
                    : "对准已有的中心方块，可直接补建";
            g.drawCenteredString(font, tip, width / 2, footer + 46, LIGHT);
        }
        g.fill(left, footer + 63, left + span, footer + 64, 0xFF51576C);
        g.drawString(font, "Shift + 右键   按预览搭建", left, footer + 74, 0xE4E6F4);
        for (var widget : renderables) widget.render(g, mouseX, mouseY, partialTick);
    }

    private record Model(int id, Direction facing) {}
    private record Thumbnail(AABB box, List<SchedulerCatalog.Cell> cells, int step) {}
    private record Card(int x, int y, int w, int h, int id, Thumbnail thumbnail) {
        boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    // Preserve thin shells and arms by rendering one representative block per occupied volume.
    // Group in local coordinates so rotating a model never changes which details are sampled.
    private static Thumbnail sample(Model model) {
        int id = model.id();
        var cells = SchedulerCatalog.entries().get(id).cells();
        int step = (int) Math.ceil(Math.sqrt(cells.size() / 1750.0));
        var groups = new LinkedHashMap<BlockPos, SchedulerCatalog.Cell>();
        for (var cell : cells) {
            if (cell.state().isAir()) continue;
            var p = cell.pos();
            var key = step == 1 ? p : new BlockPos(snap(p.getX(), step), snap(p.getY(), step), snap(p.getZ(), step));
            if (p.equals(key)) groups.put(key, cell);
            else groups.putIfAbsent(key, cell);
        }
        var sample = new ArrayList<SchedulerCatalog.Cell>(groups.size());
        groups.forEach((p, cell) -> sample.add(new SchedulerCatalog.Cell(
                SchedulerCatalog.orientCell(id, p, model.facing()), SchedulerCatalog.orientState(id, cell.state(), model.facing()))));
        return new Thumbnail(SchedulerPlacement.bounds(id, model.facing()), sample, step);
    }

    private static int snap(int pos, int step) { return Math.floorDiv(pos + step / 2, step) * step; }

    private void renderThumbnail(GuiGraphics g, Card card) {
        var thumb = card.thumbnail();
        var box = thumb.box();
        double size = Math.max(box.getXsize(), Math.max(box.getYsize(), box.getZsize()));
        var pose = g.pose();
        g.enableScissor(card.x() + 1, card.y() + 1, card.x() + card.w() - 1, card.y() + card.h() - 1);
        pose.pushPose();
        pose.translate(card.x() + card.w() * .5, card.y() + card.h() * .5, 180);
        RenderSystem.enableDepthTest();
        float scale = (float) ((card.h() - 3) / (1.5 * size));
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(25));
        pose.mulPose(Axis.YP.rotationDegrees(-35));
        var center = box.getCenter();
        pose.translate(-center.x, -center.y, -center.z);
        for (var cell : thumb.cells()) {
            pose.pushPose();
            pose.translate(cell.pos().getX(), cell.pos().getY(), cell.pos().getZ());
            if (thumb.step() > 1) {
                double offset = (1 - thumb.step()) * .5;
                pose.translate(offset, offset, offset);
                pose.scale(thumb.step(), thumb.step(), thumb.step());
            }
            minecraft.getBlockRenderer().renderSingleBlock(cell.state(), pose, g.bufferSource(), 15728880, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        g.flush();
        pose.popPose();
        g.disableScissor();
    }

    @Override public boolean isPauseScreen() { return false; }
}
