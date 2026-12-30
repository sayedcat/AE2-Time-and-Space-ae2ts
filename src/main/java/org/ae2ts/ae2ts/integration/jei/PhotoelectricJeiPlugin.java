package org.ae2ts.ae2ts.integration.jei;

import Item.ModItem;
import java.util.*;
import java.util.function.Supplier;
import mezz.jei.api.*;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.LaserProcessingCenterStructure;
import org.ae2ts.ae2ts.block.PhotoelectricStructure;
import org.ae2ts.ae2ts.block.SchedulerCatalog;
import org.ae2ts.ae2ts.block.SchedulerCatalog.Cell;
import org.ae2ts.ae2ts.lens.WaveCenterStructure;
import org.ae2ts.ae2ts.lithography.LithographyStructure;

@JeiPlugin
public final class PhotoelectricJeiPlugin implements IModPlugin {
    public enum Machine {
        PHOTO("photoelectric", Ae2ts.PHOTOELECTRIC_IRRADIATION_CONTROLLER),
        LITHOGRAPHY("lithography", Ae2ts.SHIMMERING_BLOCK),
        WAVE("wave_center", Ae2ts.ME_STANDARD_WAVE_FUNCTION_GENERATOR),
        LASER("laser_processing_center", Ae2ts.LASER_EMITTER);

        final String key;
        final Supplier<? extends Block> primary;
        public final RecipeType<StructureRecipe> type;

        Machine(String key, Supplier<? extends Block> primary) {
            this.key = key;
            this.primary = primary;
            type = RecipeType.create("ae2ts", key + "_structure", StructureRecipe.class);
        }

        Component text(String suffix, Object... args) {
            return Component.translatable("jei.ae2ts." + key + "." + suffix, args);
        }

        ItemStack icon() { return new ItemStack(primary.get()); }
    }

    // One JEI recipe per blueprint, so pagination, bookmarks and material transfer use the same length.
    public record StructureRecipe(Machine machine, List<Cell> cells, AABB bounds, Map<Block, Integer> materials) {
        static StructureRecipe of(Machine machine, List<Cell> source) {
            var cells = source.stream().filter(c -> !c.state().isAir()).toList();
            // Keep the same row order when paging between repeated and full-length blueprints.
            var primary = machine.primary.get();
            var counts = new TreeMap<Block, Integer>(Comparator.comparing((Block block) -> block != primary)
                    .thenComparing(BuiltInRegistries.BLOCK::getKey));
            for (var cell : cells) counts.merge(cell.state().getBlock(), 1, Integer::sum);
            var bounds = new SchedulerCatalog.Entry(machine.key, source).bounds();
            return new StructureRecipe(machine, cells, bounds, Collections.unmodifiableMap(counts));
        }

        public int sizeX() { return (int) bounds.getXsize(); }
        public int sizeY() { return (int) bounds.getYsize(); }
        public int sizeZ() { return (int) bounds.getZsize(); }
    }

    public static final RecipeType<StructureRecipe> TYPE = Machine.PHOTO.type;

    @Override public ResourceLocation getPluginUid() { return ResourceLocation.parse("ae2ts:photoelectric"); }

    @Override public void registerCategories(IRecipeCategoryRegistration r) {
        var gui = r.getJeiHelpers().getGuiHelper();
        for (var machine : Machine.values())
            r.addRecipeCategories(new Category(machine, gui.createDrawableItemStack(machine.icon())));
    }

    @Override public void registerRecipes(IRecipeRegistration r) {
        var photo = PhotoelectricStructure.cells().stream()
                .map(c -> new Cell(c.at(BlockPos.ZERO, Direction.NORTH), c.block().defaultBlockState())).toList();
        r.addRecipes(TYPE, List.of(StructureRecipe.of(Machine.PHOTO, photo)));
        r.addIngredientInfo(Machine.PHOTO.icon(), mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
                Machine.PHOTO.text("instructions"));
        r.addRecipes(Machine.LITHOGRAPHY.type, List.of(StructureRecipe.of(Machine.LITHOGRAPHY, LithographyStructure.cells())));
        r.addRecipes(Machine.WAVE.type, List.of(StructureRecipe.of(Machine.WAVE, WaveCenterStructure.cells(Direction.NORTH))));
        var factories = new ArrayList<StructureRecipe>();
        for (int length = LaserProcessingCenterStructure.MIN_LENGTH; length <= LaserProcessingCenterStructure.MAX_LENGTH; length++)
            factories.add(StructureRecipe.of(Machine.LASER, LaserProcessingCenterStructure.cells(length)));
        r.addRecipes(Machine.LASER.type, factories);
    }

    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r) {
        for (var machine : Machine.values()) {
            r.addRecipeCatalyst(machine.icon(), machine.type);
            r.addRecipeCatalyst(ModItem.STRUCTURE_SCHEDULER.toStack(), machine.type);
        }
        r.addRecipeCatalyst(Ae2ts.PHOTOSENSITIVE_PORT_ITEM.toStack(),
                Machine.WAVE.type, Machine.LITHOGRAPHY.type, Machine.LASER.type);
        r.addRecipeCatalyst(Ae2ts.LASER_EMITTER_ITEM.toStack(), Machine.LITHOGRAPHY.type);
        r.addRecipeCatalyst(Ae2ts.CONVEYOR_BELT_ITEM.toStack(), Machine.LASER.type);
    }

    @Override public void registerRecipeTransferHandlers(IRecipeTransferRegistration r) {
        for (var machine : Machine.values())
            MultiblockPatternTransfer.register(r, machine.type, StructureRecipe::materials, machine::icon);
    }

    private record Category(Machine machine, IDrawable icon) implements IRecipeCategory<StructureRecipe> {
        @Override public RecipeType<StructureRecipe> getRecipeType() { return machine.type; }
        @Override public Component getTitle() { return machine.text("title"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return OpticalStructureWidget.WIDTH; }
        @Override public int getHeight() { return OpticalStructureWidget.HEIGHT; }

        @Override public ResourceLocation getRegistryName(StructureRecipe recipe) {
            return machine.type.getUid().withSuffix(machine == Machine.LASER ? "/length_" + recipe.sizeX() : "/layout");
        }

        @Override public void setRecipe(IRecipeLayoutBuilder b, StructureRecipe recipe, IFocusGroup focus) {
            b.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(machine.icon());
            int row = 0;
            for (var block : recipe.materials().keySet()) {
                b.addSlot(RecipeIngredientRole.INPUT, OpticalStructureWidget.ICON_X, OpticalStructureWidget.rowY(row++))
                        .addItemStack(new ItemStack(block));
            }
        }

        @Override public void draw(StructureRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            OpticalStructureWidget.drawPanel(g, recipe);
        }

        @Override public void createRecipeExtras(IRecipeExtrasBuilder b, StructureRecipe recipe, IFocusGroup focus) {
            var widget = new OpticalStructureWidget(recipe);
            b.addWidget(widget);
            b.addGuiEventListener(widget);
        }
    }
}
