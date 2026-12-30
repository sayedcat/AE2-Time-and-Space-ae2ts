package org.ae2ts.ae2ts.integration.jei;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import java.util.*;
import mezz.jei.api.gui.inputs.IJeiGuiEventListener;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.block.PolishedCrystalRegistration;
import org.ae2ts.ae2ts.block.client.ConstraintCubeClient;
import org.ae2ts.ae2ts.integration.jei.PhotoelectricJeiPlugin.Machine;
import org.ae2ts.ae2ts.integration.jei.PhotoelectricJeiPlugin.StructureRecipe;
import org.joml.Vector3f;

final class OpticalStructureWidget implements IRecipeWidget, IJeiGuiEventListener {
    static final int WIDTH = 348, HEIGHT = 204, ICON_X = 204;
    private static final int LEFT = 8, RIGHT = 195, TOP = 27, BOTTOM = 151;
    private static final int INK = 0xffe3edf8, MUTED = 0xffa4b7d1, CYAN = 0xff98e7eb, GOLD = 0xffffd795;
    private static final int[] BUTTON_X = {8, 35, 99, 123, 175};
    private static final int[] BUTTON_W = {23, 60, 20, 48, 20};
    private final StructureRecipe recipe;
    private record Face(BlockPos pos, BakedQuad quad, float shade, boolean glass) {}
    private List<Face> faces;
    private Object modelSentinel;
    private int layer = -1;
    private boolean cutaway;
    private float yaw, pitch, zoom;

    OpticalStructureWidget(StructureRecipe recipe) {
        this.recipe = recipe;
        reset();
    }

    private void reset() {
        yaw = recipe.machine() == Machine.LASER ? -26 : 204;
        pitch = 20;
        zoom = 1;
        layer = -1;
        cutaway = false;
        faces = null;
    }

    private static String text(String key, Object... args) {
        return Component.translatable("jei.ae2ts.optics." + key, args).getString();
    }

    @Override public ScreenPosition getPosition() { return new ScreenPosition(0, 0); }
    @Override public ScreenRectangle getArea() { return new ScreenRectangle(0, 0, WIDTH, HEIGHT); }
    @Override public ScreenRectangle getScreenRectangle() { return getArea(); }
    static int rowY(int row) { return 44 + 18 * row; }

    private static void label(GuiGraphics g, String value, int x, int y, int width, int color, boolean right) {
        var font = Minecraft.getInstance().font;
        int w = font.width(value);
        float scale = Math.min(1f, width / (float)Math.max(1, w));
        g.pose().pushPose();
        g.pose().translate(right ? x - w * scale : x, y + (1 - scale) * 4, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, value, 0, 0, color, false);
        g.pose().popPose();
    }

    // Draw before JEI's item slots, keeping native ingredient tooltips and lookups active.
    static void drawPanel(GuiGraphics g, StructureRecipe recipe) {
        var machine = recipe.machine();
        boolean laser = machine == Machine.LASER;
        g.fill(0, 0, WIDTH, HEIGHT, 0xff111827);
        g.fill(0, 0, 3, 22, 0xff989be0);
        g.fill(8, 21, 340, 22, 0xff39445e);
        g.fill(LEFT, TOP, RIGHT, BOTTOM, 0xff0b1120);
        label(g, machine.text("title").getString(), 9, 7, 170, INK, false);
        String size = recipe.sizeX() + " × " + recipe.sizeY() + " × " + recipe.sizeZ();
        label(g, laser ? text("length", recipe.sizeX(), recipe.sizeX() - 2) : "X × Y × Z   " + size,
                339, 7, 155, laser ? GOLD : CYAN, true);
        label(g, text("materials"), ICON_X, 30, 76, CYAN, false);
        label(g, text("total", recipe.cells().size()), 339, 30, 58, MUTED, true);
        int row = 0;
        for (var entry : recipe.materials().entrySet()) {
            int y = rowY(row++);
            g.fill(202, y, 340, y + 16, 0xff202c40);
            label(g, entry.getKey().getName().getString(), 223, y + 4, 86, INK, false);
            label(g, "×" + entry.getValue(), 337, y + 4, 25, GOLD, true);
        }
        if (laser) {
            // The end caps count towards total length, but only inner slices are processing stations.
            int step = 14, x = 271 - step * recipe.sizeX() / 2;
            for (int i = 0; i < recipe.sizeX(); i++) {
                boolean end = i == 0 || i == recipe.sizeX() - 1;
                g.fill(x + i * step, 141, x + i * step + 12, 146, end ? MUTED : GOLD);
            }
            label(g, "X × Y × Z   " + size, 205, 153, 134, CYAN, false);
        }
        label(g, machine.text("front").getString(), LEFT, 156, RIGHT - LEFT, CYAN, false);
        label(g, machine.text("hint1").getString(), 203, 175, 137, INK, false);
        label(g, machine.text("hint2").getString(), 203, 190, 137, MUTED, false);
        label(g, text("controls"), LEFT, 190, RIGHT - LEFT, MUTED, false);
    }

    @Override public void drawWidget(GuiGraphics g, double mx, double my) {
        drawModel(g);
        String[] labels = {"↺", text("cutaway"), "−",
                layer < 0 ? text("all") : "Y " + (layer + (int)recipe.bounds().minY), "+"};
        var font = Minecraft.getInstance().font;
        for (int i = 0; i < labels.length; i++) {
            int x = BUTTON_X[i], width = BUTTON_W[i];
            boolean active = i == 1 && cutaway || i == 3 && layer >= 0;
            boolean hover = mx >= x && mx < x + width && my >= 169 && my < 185;
            g.fill(x, 169, x + width, 185, hover ? 0xff405671 : active ? 0xff30515f : 0xff24334a);
            g.drawString(font, labels[i], x + (width - font.width(labels[i])) / 2, 173, active ? GOLD : CYAN, false);
        }
    }

    private boolean visible(BlockPos pos) {
        int y = pos.getY() - (int)recipe.bounds().minY;
        if (layer >= 0) return y == layer;
        if (!cutaway) return true;
        return switch (recipe.machine()) {
            case LASER -> pos.getZ() < recipe.bounds().maxZ - 1;
            // Open the glass corner and the roof above it, keeping the feed block and emitter.
            case LITHOGRAPHY -> y == 0 || pos.getX() < 2 || pos.getX() == 2 && pos.getZ() >= 1;
            case PHOTO, WAVE -> pos.getZ() >= 3 || pos.getY() <= 0;
        };
    }

    private void prepare() {
        var mc = Minecraft.getInstance();
        var current = mc.getBlockRenderer().getBlockModel(recipe.machine().primary.get().defaultBlockState());
        if (modelSentinel != current) { modelSentinel = current; faces = null; }
        if (faces != null) return;
        faces = new ArrayList<>();
        var cells = new HashMap<BlockPos, BlockState>();
        for (var cell : recipe.cells()) if (visible(cell.pos())) cells.put(cell.pos(), cell.state());
        var view = new net.minecraft.world.level.BlockGetter() {
            @Override public BlockState getBlockState(BlockPos p) { return cells.getOrDefault(p, Blocks.AIR.defaultBlockState()); }
            @Override public net.minecraft.world.level.material.FluidState getFluidState(BlockPos p) { return getBlockState(p).getFluidState(); }
            @Override public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos p) { return null; }
            @Override public int getMinBuildHeight() { return (int)recipe.bounds().minY; }
            @Override public int getHeight() { return recipe.sizeY(); }
        };
        var random = RandomSource.create(42);
        var glassBlock = PolishedCrystalRegistration.GLASS_BLOCK.get();
        for (var entry : cells.entrySet()) {
            var pos = entry.getKey();
            var state = entry.getValue();
            var model = mc.getBlockRenderer().getBlockModel(state);
            boolean glass = state.is(glassBlock);
            var type = glass ? RenderType.translucent() : RenderType.solid();
            var data = model instanceof ConstraintCubeClient.ConnectedModel connected
                    ? connected.connections(view, pos, state, ModelData.EMPTY) : ModelData.EMPTY;
            for (var direction : Direction.values()) {
                var neighbor = cells.get(pos.relative(direction));
                if (neighbor != null && (neighbor.canOcclude() || glass && neighbor.is(glassBlock))) continue;
                float shade = direction == Direction.UP ? 1 : direction == Direction.DOWN ? .65f :
                        direction.getAxis() == Direction.Axis.X ? .88f : .76f;
                random.setSeed(42);
                for (var quad : model.getQuads(state, direction, random, data, type))
                    faces.add(new Face(pos, quad, shade, glass));
            }
            random.setSeed(42);
            for (var quad : model.getQuads(state, null, random, data, type))
                faces.add(new Face(pos, quad, 1, glass));
        }
    }

    private void drawModel(GuiGraphics g) {
        prepare();
        g.flush();
        var poses = g.pose();
        var min = poses.last().pose().transformPosition(new Vector3f(LEFT, TOP, 0));
        var max = poses.last().pose().transformPosition(new Vector3f(RIGHT, BOTTOM, 0));
        g.enableScissor(Mth.floor(min.x), Mth.floor(min.y), Mth.ceil(max.x), Mth.ceil(max.y));
        RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = RenderSystem.getShaderFogEnd();
        poses.pushPose();
        try {
            var center = recipe.bounds().getCenter();
            float scale = zoom * switch (recipe.machine()) {
                case WAVE, PHOTO -> 12f;
                case LITHOGRAPHY -> 19f;
                case LASER -> Math.min(21f, 167f / (recipe.sizeX() + 1));
            };
            poses.translate((LEFT + RIGHT) / 2f, (TOP + BOTTOM) / 2f, 250);
            poses.scale(scale, -scale, scale);
            poses.mulPose(Axis.XP.rotationDegrees(pitch));
            poses.mulPose(Axis.YP.rotationDegrees(yaw));
            poses.translate(-center.x, layer < 0 ? -center.y : -recipe.bounds().minY - layer - .5, -center.z);
            Lighting.setupForFlatItems();
            RenderSystem.setShaderFogStart(1000000);
            RenderSystem.setShaderFogEnd(1000001);
            for (boolean glass : new boolean[]{false, true}) {
                var type = glass ? RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS)
                        : RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
                var ordered = glass ? faces.stream().filter(Face::glass)
                        .sorted(Comparator.comparingDouble(f -> depth(f, poses.last().pose()))).toList() : faces;
                var buffer = g.bufferSource().getBuffer(type);
                for (var face : ordered) if (face.glass == glass) {
                    poses.pushPose();
                    poses.translate(face.pos.getX(), face.pos.getY(), face.pos.getZ());
                    buffer.putBulkData(poses.last(), face.quad, face.shade, face.shade, face.shade, 1,
                            LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                    poses.popPose();
                }
                g.bufferSource().endBatch(type);
            }
        } finally {
            poses.popPose();
            Lighting.setupFor3DItems();
            RenderSystem.setShaderFogStart(fogStart);
            RenderSystem.setShaderFogEnd(fogEnd);
            g.disableScissor();
        }
    }

    private static double depth(Face face, org.joml.Matrix4f pose) {
        var v = face.quad.getVertices();
        int stride = v.length / 4;
        float x = 0, y = 0, z = 0;
        for (int i = 0; i < 4; i++) {
            x += Float.intBitsToFloat(v[i * stride]);
            y += Float.intBitsToFloat(v[i * stride + 1]);
            z += Float.intBitsToFloat(v[i * stride + 2]);
        }
        return pose.transformPosition(new Vector3f(face.pos.getX() + x / 4, face.pos.getY() + y / 4, face.pos.getZ() + z / 4)).z;
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button != 0 || y < 169 || y >= 185) return false;
        for (int i = 0; i < BUTTON_X.length; i++) {
            if (x < BUTTON_X[i] || x >= BUTTON_X[i] + BUTTON_W[i]) continue;
            switch (i) {
                case 0 -> reset();
                case 1 -> { cutaway = !cutaway; layer = -1; }
                case 2 -> { layer = layer <= 0 ? recipe.sizeY() - 1 : layer - 1; cutaway = false; }
                case 3 -> { layer = -1; cutaway = false; }
                case 4 -> { layer = (layer + 1) % recipe.sizeY(); cutaway = false; }
            }
            faces = null;
            return true;
        }
        return false;
    }

    private static boolean overModel(double x, double y) {
        return x >= LEFT && x < RIGHT && y >= TOP && y < BOTTOM;
    }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (button != 0 || !overModel(x, y)) return false;
        yaw += dx * .7f;
        pitch = Mth.clamp(pitch + (float)dy * .7f, -80, 80);
        return true;
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (!overModel(x, y)) return false;
        zoom = Mth.clamp(zoom * (float)Math.pow(1.12, vertical), .5f, 2);
        return true;
    }
}
