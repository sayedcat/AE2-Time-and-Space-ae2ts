package org.ae2ts.ae2ts.integration.jei;

import Item.ModItem;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.lithography.ChipSubstratePattern;
import org.ae2ts.ae2ts.lithography.LithographyInputEntity;

@JeiPlugin
public final class LithographyJeiPlugin implements IModPlugin {
    public static final RecipeType<ChipSubstratePattern> TYPE =
            RecipeType.create("ae2ts", "lithography", ChipSubstratePattern.class);

    @Override public ResourceLocation getPluginUid() { return ResourceLocation.parse("ae2ts:lithography"); }

    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(TYPE, List.of(ChipSubstratePattern.FINISHED));
    }

    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(Ae2ts.SHIMMERING_BLOCK_ITEM.toStack(), TYPE);
        registration.addRecipeCatalyst(Ae2ts.PHOTOSENSITIVE_PORT_ITEM.toStack(), TYPE);
        registration.addRecipeCatalyst(Ae2ts.LASER_EMITTER_ITEM.toStack(), TYPE);
        registration.addRecipeCatalyst(ModItem.SPIRAL_ROTOR.toStack(), TYPE);
    }

    private static final class Category implements IRecipeCategory<ChipSubstratePattern> {
        private static final int GRID_X = 9, GRID_Y = 25, CELL = 6, SIZE = CELL * 16;
        private static final int INK = 0xff413f54, ACCENT = 0xff86510b;
        private final IDrawable icon, arrow;

        Category(IGuiHelper helper) {
            icon = helper.createDrawableItemStack(Ae2ts.SHIMMERING_BLOCK_ITEM.toStack());
            arrow = helper.createAnimatedRecipeArrow(52);
        }

        @Override public RecipeType<ChipSubstratePattern> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return Component.translatable("menu.ae2ts.lithography"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 244; }
        @Override public int getHeight() { return 156; }

        @Override public ResourceLocation getRegistryName(ChipSubstratePattern recipe) {
            return ResourceLocation.parse("ae2ts:lithography/chip_substrate");
        }

        @Override public void setRecipe(IRecipeLayoutBuilder b, ChipSubstratePattern recipe, IFocusGroup focus) {
            b.addInputSlot(121, 8).setStandardSlotBackground().addItemStack(ModItem.ULTRAPURE_MONOCRYSTALLINE_SILICON.toStack());
            b.addOutputSlot(211, 8).setStandardSlotBackground().addItemStack(ModItem.CHIP_SUBSTRATE.toStack());
        }

        private static Component text(String key, Object... args) {
            return Component.translatable("jei.ae2ts.lithography." + key, args);
        }

        private static void label(GuiGraphics g, Component label, int cx, int y, int width, int color) {
            var font = Minecraft.getInstance().font;
            int pixels = font.width(label);
            float scale = Math.min(1f, width / (float) Math.max(1, pixels));
            g.pose().pushPose();
            g.pose().translate(cx, y, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, label, -pixels / 2, 0, color, false);
            g.pose().popPose();
        }

        private static int stepAt(double x, double y) {
            if (x < 113 || x >= 236) return 0;
            if (y >= 44 && y < 85) return 1;
            if (y >= 87 && y < 116) return 2;
            if (y >= 118 && y < 138) return 3;
            return 0;
        }

        private static void stepHeader(GuiGraphics g, int step, int top, boolean hovered) {
            int height = step == 1 ? 41 : step == 2 ? 29 : 20;
            int y = top + (step == 3 ? 6 : 4);
            g.fill(113, top, 236, top + height, hovered ? 0xffffefc6 : 0xffdcdde6);
            g.fill(116, y - 2, 127, y + 9, hovered ? ACCENT : 0xff5d607b);
            label(g, Component.literal(Integer.toString(step)), 122, y, 10, 0xffffffff);
            label(g, text("pass" + step), 181, y, 103, hovered ? ACCENT : INK);
        }

        private static void pass(GuiGraphics g, ChipSubstratePattern pattern, int step, int top, boolean hovered) {
            stepHeader(g, step, top, hovered);
            var cuts = pattern.cuts();
            g.fill(177, top + 16, 178, top + 14 + 6 * cuts.size(), 0xffadb0c4);
            for (int i = 0; i < cuts.size(); i++) {
                var cut = cuts.get(i);
                var line = cut.firstRow() == cut.lastRow()
                        ? text("cut", cut.firstRow(), cut.length())
                        : text("each", cut.firstRow(), cut.lastRow(), cut.length());
                label(g, line, i % 2 == 0 ? 145 : 207, top + 17 + 12 * (i / 2), 57, INK);
            }
        }

        @Override public void draw(ChipSubstratePattern recipe, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            int step = stepAt(mx, my);
            var preview = switch (step) {
                case 1 -> ChipSubstratePattern.FIRST;
                case 2 -> ChipSubstratePattern.SECOND;
                default -> recipe;
            };
            g.fill(0, 0, getWidth(), getHeight(), 0xffececf0);
            label(g, step == 1 || step == 2 ? text("preview", step) : text("target"), 57, 8, 102, INK);
            g.fill(GRID_X - 1, GRID_Y - 1, GRID_X + SIZE + 1, GRID_Y + SIZE + 1, INK);
            g.fill(GRID_X, GRID_Y, GRID_X + SIZE, GRID_Y + SIZE, 0xff696b7e);
            for (int row = 0; row < 16; row++) {
                for (int col = 0; col < 16; col++) {
                    int x = GRID_X + CELL * col, y = GRID_Y + CELL * row;
                    g.fill(x + 1, y + 1, x + CELL, y + CELL, preview.etched(col, row) ? 0xffffffff : 0xff12131b);
                }
            }
            label(g, text("legend"), 57, 128, 102, INK);
            arrow.draw(g, 174 - arrow.getWidth() / 2, 16 - arrow.getHeight() / 2);
            label(g, text("power", LithographyInputEntity.MIN_LIGHT, LithographyInputEntity.CELL_TICKS), 174, 30, 122, INK);
            pass(g, ChipSubstratePattern.FIRST, 1, 44, step == 1);
            pass(g, ChipSubstratePattern.SECOND, 2, 87, step == 2);
            stepHeader(g, 3, 118, step == 3);
            label(g, text("hint"), getWidth() / 2, 144, getWidth() - 8, 0xff565971);
        }

        @Override public void getTooltip(ITooltipBuilder tooltip, ChipSubstratePattern recipe,
                                         IRecipeSlotsView slots, double x, double y) {
            if (x >= GRID_X && x < GRID_X + SIZE && y >= GRID_Y && y < GRID_Y + SIZE) {
                int col = (int) (x - GRID_X) / CELL, row = (int) (y - GRID_Y) / CELL;
                tooltip.add(text("cell", row + 1, col + 1, text(recipe.etched(col, row) ? "etched" : "uncut")));
            } else if ((x >= 113 && x < 236 && y >= 27 && y < 43) || stepAt(x, y) == 3) {
                tooltip.add(text("input"));
                tooltip.add(text("output"));
                tooltip.add(Component.translatable("gui.ae2ts.lithography.hint"));
            }
        }
    }
}
