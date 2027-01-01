package org.ae2ts.ae2ts.machine;

import java.text.NumberFormat;
import java.util.*;

import Item.ModItem;
import appeng.api.client.AEKeyRendering;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import org.ae2ts.ae2ts.hollow.MolecularResources;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.ae2ts.ae2ts.block.UnificationControllerEntity;
import org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration;
import org.ae2ts.ae2ts.hollow.MolecularUnweaver;
import org.ae2ts.ae2ts.machine.MegastructureStatusNetwork.*;
import org.ae2ts.ae2ts.machine.MolecularPaths.*;
import org.lwjgl.glfw.GLFW;

/** Work monitor, per-item path directory and one-recipe browser for the bond ripper. */
public final class RipperScreen extends Screen {
    private static final int INK = 0xff233c4c, MUTED = 0xff536c7b, TEAL = 0xff166c78;
    private static final int PAPER = 0xffedf2f6, NAVY = 0xff263a4b, WHITE = 0xfff6fbff, AMBER = 0xff975518;
    private final ResourceLocation dimension;
    private final BlockPos pos;
    private View view;
    private int x, y, w, h, refresh, pendingPage, chosenPage, outputPage;
    private Query query;
    private int pendingRequests;
    private ProcessingTaskList tasks;
    private final List<Button> rowActions = new ArrayList<>();
    private final Map<UUID, Integer> outputPages = new HashMap<>();
    private Page page;
    private final List<Icon> icons = new ArrayList<>();
    private record Icon(int x, int y, GenericStack stack) {}

    RipperScreen(Update update) {
        super(Component.translatable("block.ae2ts.unification_square_controller"));
        dimension = update.dimension();
        pos = update.pos().immutable();
        view = update.view();
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("gui.ae2ts.unweave." + key, args);
    }
    private static String number(long n) { return NumberFormat.getIntegerInstance(Locale.ROOT).format(n); }
    private static GenericStack item(ResourceLocation id, long n) {
        var key = MolecularResources.key(id);
        return new GenericStack(key != null ? key : AEItemKey.of(Items.BARRIER), n);
    }
    private static String amount(GenericStack stack) {
        if (stack.what() instanceof AEItemKey) return number(stack.amount());
        long n = stack.amount();
        return n % 1000 == 0 ? number(n / 1000) + " B" : number(n) + " mB";
    }
    private static String fraction(int index, int count) { return (index + 1) + " / " + count; }
    private void request(Query next) {
        query = next;
        if (next != null) pendingRequests++;
        refresh = 0;
        PacketDistributor.sendToServer(new Request(dimension, pos, page == null && tasks != null ? tasks.offset() : view.offset(), next));
    }
    private void directory() { request(Query.directory(pendingPage, chosenPage)); }
    private void back() {
        if (page instanceof Detail) directory();
        else if (page instanceof Directory) {
            page = null;
            outputPage = 0;
            request(null);
            rebuildWidgets();
        } else onClose();
    }

    void receive(Update update) {
        if (!pos.equals(update.pos()) || !dimension.equals(update.dimension())) return;
        if (update.view() == null || update.view().reverse() == null) { onClose(); return; }
        var previous = view;
        var next = update.view().reverse().paths();
        // Replies arrive in order. A previous list refresh must not cancel a newer click on an item.
        if (next != null && pendingRequests > 0 && --pendingRequests > 0) return;
        if (query != null) {
            // A work-only reply must not replace a pending browser request.
            if (next == null) return;
            if (next instanceof Detail d) {
                if (!d.item().equals(query.item())) return;
                query = Query.recipe(d.item(), d.index());
            } else if (next instanceof Directory dir) {
                pendingPage = dir.pending().page();
                chosenPage = dir.chosen().page();
                query = Query.directory(pendingPage, chosenPage);
            }
        } else next = null;
        view = update.view();
        if (!Objects.equals(page, next) || page == null && (previous.offset() != view.offset()
                || previous.totalTasks() != view.totalTasks() || !previous.reverse().rows().equals(view.reverse().rows()))) {
            page = next;
            outputPage = 0;
            rebuildWidgets();
        }
    }

    @Override public void tick() {
        if (minecraft.player == null || minecraft.level == null || !minecraft.level.dimension().location().equals(dimension)
                || minecraft.player.distanceToSqr(pos.getCenter()) > 64 || !minecraft.level.hasChunkAt(pos)
                || !(minecraft.level.getBlockEntity(pos) instanceof UnificationControllerEntity)) {
            onClose();
            return;
        }
        if (pendingRequests == 0 && ++refresh >= (page == null ? 10 : 20)) request(query);
    }
    @Override public boolean isPauseScreen() { return false; }

    @Override protected void init() {
        w = Math.min(ProcessingTaskList.MAX_WIDTH, width - 12);
        h = Math.min(ProcessingTaskList.MAX_HEIGHT, height - 12);
        tasks = null;
        rowActions.clear();
        if (page instanceof Detail d) outputPage = Math.min(outputPage, (d.recipe().materials().size()-1)/recipeSlots());
        x = (width - w) / 2;
        y = (height - h) / 2;
        button(w-25, 4, 20, 19, Component.literal("×"), true, this::onClose);
        if (page == null) {
            button(w-87, 4, 58, 19, tr("paths"), true, this::directory);
            tasks = new ProcessingTaskList(x, y+102, w, y+h, dimension, pos, view, this::addRenderableWidget,
                    offset -> {
                        refresh = 0;
                        PacketDistributor.sendToServer(new Request(dimension,pos,offset));
                    });
            var visible = new HashSet<UUID>();
            for (int i=0; i<tasks.size(); i++) {
                var row = view.reverse().rows().get(i);
                visible.add(row.control().id());
                rowButtons(row, tasks.rowY(i)+17-y);
            }
            outputPages.keySet().retainAll(visible);
            return;
        }
        button(w-87, 4, 58, 19, tr("back"), true, this::back);
        if (page instanceof Directory dir) {
            groupButtons(dir.pending(), false);
            groupButtons(dir.chosen(), true);
        } else if (page instanceof Detail d) {
            button(11, 35, 24, 20, Component.literal("<"), false, () -> browse(-1)).active = d.total() > 1;
            button(w-35, 35, 24, 20, Component.literal(">"), false, () -> browse(1)).active = d.total() > 1;
            button(w-131, h-33, 120, 22, tr(d.locked() ? "locked" : d.chosen() ? "selected" : "select"), true, () -> {
                PacketDistributor.sendToServer(new Control(dimension, pos, Action.CHOOSE, d.item(), d.recipe().id(), null, view.offset()));
                chosenPage = 0;
                directory();
            }).active = !d.chosen() && !d.locked();
            outputButtons(d.recipe().materials(), recipeSlots(), 65);
        }
    }

    private int rowStep() { return 25 + (h-228)/5; }
    private int columnWidth() { return (w-26)/2; }
    private int columnX(boolean chosen) { return chosen ? w-10-columnWidth() : 10; }
    private void groupButtons(Group group, boolean chosen) {
        int left = columnX(chosen), size = columnWidth();
        for (int i=0; i<group.entries().size(); i++) {
            var entry = group.entries().get(i);
            addRenderableWidget(new PathButton(x+left, y+55+i*rowStep(), size, rowStep()-2, entry));
        }
        button(left, h-45, 22, 18, Component.literal("<"), false, () -> turn(chosen, -1)).active = group.page() > 0;
        button(left+size-22, h-45, 22, 18, Component.literal(">"), false, () -> turn(chosen, 1))
                .active = group.page()+1 < group.pages();
    }
    private void turn(boolean chosen, int delta) {
        if (!(page instanceof Directory dir)) return;
        var group = chosen ? dir.chosen() : dir.pending();
        int index = group.page() + delta;
        if (index < 0 || index >= group.pages()) return;
        if (chosen) chosenPage = index;
        else pendingPage = index;
        directory();
    }
    private void browse(int delta) {
        if (page instanceof Detail d && d.total()>1 && query != null && d.item().equals(query.item()))
            request(Query.recipe(d.item(), Math.floorMod(query.index()+delta, d.total())));
    }

    private int takeX() { return tasks.controlsX()-64; }
    private int arrowX() { return x+Math.min(144, (takeX()-x)/3); }
    private int productX() { return arrowX()+18; }
    private int productSlots() { return Math.max(1, (takeX()-productX()-26)/22); }
    private int productPage(ReverseRow row) {
        int pages = Math.ceilDiv(row.products().size(), productSlots());
        return outputPages.getOrDefault(row.control().id(), 0) % Math.max(1, pages);
    }

    private void rowButtons(ReverseRow row, int top) {
        var task = row.control();
        String take = MolecularResources.key(row.item()) instanceof AEItemKey ? "withdraw" : "withdraw_tank";
        var withdraw = button(takeX()-x, top, 60, 18, tr(take), false, () -> PacketDistributor.sendToServer(
                new Control(dimension, pos, Action.WITHDRAW, row.item(), null, task.id(), view.offset())));
        withdraw.active = row.count()>0 && !row.locked() && task.phase()==ProcessingTask.Phase.RUNNING;
        rowActions.add(withdraw);
        int space = takeX()-productX()-4;
        if (row.count()>0 && !row.unavailable() && row.selection()==null && !task.refunding() && !row.returning()) {
            rowActions.add(button(productX()-x, top, Math.min(70,space), 18, tr("paths"), false,
                    () -> request(Query.recipe(row.item(),-1))));
        } else if (row.products().size()>productSlots()) {
            // Keep all paid materials inspectable, even on the narrowest layout.
            rowActions.add(button(takeX()-x-24, top, 20, 18, Component.literal("…"), false, () -> {
                outputPages.put(task.id(), productPage(row)+1);
                rebuildWidgets();
            }));
        }
    }

    private int recipeRows() { return 4 + (h-228)/20; }
    private int recipeSlots() { return (w-150)/20 * recipeRows(); }
    private void outputButtons(List<GenericStack> stacks, int limit, int top) {
        int pages = Math.ceilDiv(stacks.size(), limit);
        if (pages <= 1) return;
        button(w-88, top, 17, 15, Component.literal("<"), false, () -> { outputPage--; rebuildWidgets(); })
                .active = outputPage > 0;
        button(w-32, top, 17, 15, Component.literal(">"), false, () -> { outputPage++; rebuildWidgets(); })
                .active = outputPage+1 < pages;
    }

    @Override public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (vertical == 0 || mx<x || mx>=x+w || my<y || my>=y+h) return false;
        if (page instanceof Directory) turn(mx>=x+w/2, vertical>0 ? -1 : 1);
        else if (page instanceof Detail) browse(vertical>0 ? -1 : 1);
        else return tasks.scroll(mx, my, vertical);
        return true;
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE) { back(); return true; }
        if (page instanceof Detail && (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT)) {
            browse(key == GLFW.GLFW_KEY_LEFT ? -1 : 1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        super.renderBackground(g, mx, my, partial);
        icons.clear();
        g.fill(x, y, x+w, y+h, 0xff677e8e);
        g.fill(x, y, x+w-1, y+h-1, WHITE);
        g.fill(x+1, y+1, x+w-1, y+h-1, 0xffd6dfe6);
        g.fill(x+1, y+1, x+w-1, y+27, NAVY);
        g.renderItem(UnificationSquareControllerRegistration.ITEM.get().getDefaultInstance(), x+8, y+6);
        text(g, page == null ? title : tr(page instanceof Directory ? "directory" : "recipe"),
                x+30, y+10, w-122, WHITE);
        if (page instanceof Directory dir) {
            group(g, dir.pending(), false);
            group(g, dir.chosen(), true);
            centered(g, tr("hint"), x+w/2, y+h-18, w-16, MUTED);
        } else if (page instanceof Detail d) detail(g, d);
        else work(g);
    }

    private Component phase(ReverseRow state) {
        if (state.control().refunding()) return Component.translatable("gui.ae2ts.mega.refunding");
        if (state.control().paused()) return Component.translatable("gui.ae2ts.mega.paused");
        if (state.returning()) return tr(state.products().isEmpty() ? "refund" : state.portOutput() ? "port_wait" : "returning");
        if (state.count()>0 && state.unavailable()) return tr("unknown");
        if (state.item()!=null && !state.unavailable() && state.selection()==null) return tr("pending_path");
        if (!view.formed() || !state.online()) return tr("offline");
        if (state.count()==0) return tr("empty");
        if (state.missingEntropy()) return tr("entropy");
        var input = item(state.item(), state.required());
        boolean needsMore = state.count() < state.required();
        if (input.what() instanceof AEItemKey) return tr(needsMore ? "short" : "running", amount(input));
        return tr(needsMore ? "short_fluid" : "running_fluid", amount(input));
    }

    private void parallel(GuiGraphics g, boolean threads) {
        long limit = threads ? view.taskLimit() : view.parallel();
        String amount = limit == Long.MAX_VALUE ? "9.2E" : number(limit);
        int left = x+columnX(threads), right = left+columnWidth();
        int valueX = right-9-font.width(amount);
        g.fill(left, y+61, right, y+81, PAPER);
        g.fill(left, y+61, left+3, y+81, 0xff348e99);
        text(g, tr(threads ? "thread_parallel" : "work_parallel"), left+9, y+67, valueX-left-14, INK);
        g.drawString(font, amount, valueX, y+67, TEAL, false);
    }

    private void work(GuiGraphics g) {
        String percent = String.format(Locale.ROOT, "%.1f", 100.0*view.matched()/Math.max(1,view.required()));
        var formation = Component.translatable("gui.ae2ts.mega.formation", percent, number(view.matched()), number(view.required()));
        var online = Component.translatable("gui.ae2ts.mega." + (!view.loaded() ? "unloaded" : !view.formed() ? "incomplete"
                : view.online() ? "online" : "offline"));
        int margin = Math.min(116, font.width(online)+14);
        text(g, formation, x+12, y+37, w-26-margin, INK);
        int right = x+w-12-Math.min(margin-10, font.width(online));
        g.fill(right-9, y+38, right-4, y+43, view.online() ? 0xff279888 : 0xffc88442);
        text(g, online, right, y+37, margin-10, MUTED);
        g.fill(x+12, y+51, x+w-12, y+55, 0xffadbdc9);
        g.fill(x+12, y+51, x+12+(w-24)*view.matched()/Math.max(1,view.required()), y+55, 0xff348e99);
        parallel(g, false);
        parallel(g, true);
        tasks.render(g, y+88);
        var fee = tr("fee", number(MolecularUnweaver.COST));
        int feeWidth = Math.min(font.width(fee), w/2-32);
        g.renderItem(ModItem.ENTROPY.get().getDefaultInstance(), x+w-32-feeWidth, y+84);
        text(g, fee, x+w-12-feeWidth, y+88, feeWidth, MUTED);
        for (int i=0; i<tasks.size(); i++) drawRow(g, view.reverse().rows().get(i), i);
    }

    private Component destination(ReverseRow row) {
        return tr(row.control().refunding() ? "network" : row.toPort() ? "port" : "provider");
    }

    private void drawRow(GuiGraphics g, ReverseRow row, int index) {
        int left = x+18, right = x+w-25, top = tasks.rowY(index);
        var input = item(row.item(), row.count());
        var name = Component.literal(number(view.offset()+index+1L)+". ").append(input.what().getDisplayName());
        if (row.count()>0) name.append(" × "+amount(input));
        var state = phase(row);
        int stateWidth = Math.min(font.width(state), (right-left)*2/3);
        text(g, name, left, top+4, right-left-stateWidth-8, 0xff286b86);
        int color = row.control().refunding() ? 0xff923d38
                : !row.control().paused() && (row.missingEntropy() || row.selection()==null) ? AMBER : 0xff486476;
        text(g, state, right-stateWidth, top+4, stateWidth, color);

        // The name shows the entire buffer. Icons describe a single batch or the outstanding paid output.
        if (row.count()>0) {
            var batch = row.required()>0 && !row.control().refunding() ? item(row.item(),row.required()) : input;
            icon(g, batch, left, top+18, true);
        }
        if (!row.products().isEmpty() || row.selection()==null && !row.unavailable() && !row.control().refunding())
            g.drawString(font, "→", arrowX(), top+23, 0xff286b86, false);
        int slots = productSlots(), start = productPage(row)*slots;
        for (int i=0; i<slots && start+i<row.products().size(); i++)
            icon(g, row.products().get(start+i), productX()+i*22, top+18, true);

        var dest = destination(row);
        int destWidth = Math.min(font.width(dest), (right-left)/2);
        text(g, dest, right-destWidth, top+36, destWidth, MUTED);
        if (row.returning() || row.control().refunding()) {
            text(g, tr(row.products().isEmpty() ? "refund_wait" : "buffer"), left, top+36, right-left-destWidth-6, MUTED);
        } else if (row.required()>0) {
            var queued = Component.translatable("gui.ae2ts.mega.queued", number(row.count()/row.required()));
            text(g, queued, left, top+36, right-left-destWidth-6, MUTED);
        }
    }

    private void group(GuiGraphics g, Group list, boolean chosen) {
        int left = x+columnX(chosen), size = columnWidth();
        g.fill(left, y+34, left+size, y+54, chosen ? 0xff326e78 : 0xff526c82);
        text(g, tr(chosen ? "chosen" : "pending", number(list.total())), left+7, y+40, size-14, WHITE);
        g.fill(left, y+55, left+size, y+54+5*rowStep(), 0xffc7d3dd);
        if (list.entries().isEmpty()) centered(g, tr(chosen ? "none_chosen" : "none_pending"), left+size/2, y+51+5*rowStep()/2, size-12, MUTED);
        centered(g, Component.literal(fraction(list.page(), list.pages())), left+size/2, y+h-40, size-50, INK);
    }

    private static ResourceLocation machineIcon(ResourceLocation type) {
        String path = switch (type.toString()) {
            case "mekanism:crushing" -> "crusher";
            case "mekanism:enriching" -> "enrichment_chamber";
            case "mekanism:combining" -> "combiner";
            case "mekanism:sawing" -> "precision_sawmill";
            case "mekanism:chemical_infusing" -> "chemical_infuser";
            case "mekanism:metallurgic_infusing" -> "metallurgic_infuser";
            case "mekanism:oxidizing" -> "chemical_oxidizer";
            case "mekanism:evaporating" -> "thermal_evaporation_controller";
            case "mekanism:crystallizing" -> "chemical_crystallizer";
            case "mekanism:washing" -> "chemical_washer";
            case "mekanism:centrifuging" -> "isotopic_centrifuge";
            case "mekanism:activating" -> "solar_neutron_activator";
            case "mekanism:reaction" -> "pressurized_reaction_chamber";
            case "mekanism:nucleosynthesizing" -> "antiprotonic_nucleosynthesizer";
            case "mekanism:painting" -> "painting_machine";
            case "mekanism:pigment_extracting" -> "pigment_extractor";
            case "mekanism:pigment_mixing" -> "pigment_mixer";
            case "create:mixing" -> "mechanical_mixer";
            case "create:pressing", "create:compacting" -> "mechanical_press";
            case "create:cutting" -> "mechanical_saw";
            case "create:milling" -> "millstone";
            case "create:deploying", "create:item_application" -> "deployer";
            case "create:filling" -> "spout";
            case "create:haunting", "create:splashing" -> "encased_fan";
            case "create:mechanical_crafting" -> "mechanical_crafter";
            case "create:sandpaper_polishing" -> "sand_paper";
            case "ae2lt:lightning_assembly" -> "lightning_assembly_chamber";
            case "ae2lt:lightning_simulation" -> "lightning_simulation_room";
            case "ae2lt:overload_processing" -> "overload_processing_factory";
            case "ae2_gvt:gravity_processing" -> "gravity_processing_factory";
            case "ae2_gvt:fusion" -> "fusion_controller";
            case "advanced_ae:reaction" -> "reaction_chamber";
            case "neoecoprototype:processor_assembler" -> "ec9_processor_assembler";
            case "mysticalagriculture:infusion" -> "infusion_altar";
            case "mysticalagriculture:awakening" -> "awakening_altar";
            case "mysticalagriculture:reprocessor" -> "seed_reprocessor";
            case "draconicevolution:fusion_crafting" -> "crafting_core";
            default -> type.getPath();
        };
        return type.withPath(path);
    }

    private void detail(GuiGraphics g, Detail d) {
        var recipe = d.recipe();
        var source = switch (d.type().toString()) {
            case "mekanism:rotary" -> BuiltInRegistries.ITEM.getOptional(
                    ResourceLocation.parse("mekanism:rotary_condensentrator")).orElse(Items.KNOWLEDGE_BOOK);
            case "neoecoae:cooling" -> BuiltInRegistries.ITEM.getOptional(
                    ResourceLocation.parse("neoecoae:computation_cooling_controller_l4")).orElse(Items.KNOWLEDGE_BOOK);
            case "mekanism:separating" -> BuiltInRegistries.ITEM.getOptional(
                    ResourceLocation.parse("mekanism:electrolytic_separator")).orElse(Items.KNOWLEDGE_BOOK);
            case "minecraft:crafting" -> Items.CRAFTING_TABLE;
            case "minecraft:smelting" -> Items.FURNACE;
            case "minecraft:blasting" -> Items.BLAST_FURNACE;
            case "minecraft:smoking" -> Items.SMOKER;
            case "minecraft:campfire_cooking" -> Items.CAMPFIRE;
            case "minecraft:stonecutting" -> Items.STONECUTTER;
            case "minecraft:smithing" -> Items.SMITHING_TABLE;
            case "ae2ts:batch_injector", "ae2ts:time_injection" -> MachineJeiPresentation.icon(1).getItem();
            case "ae2ts:batch_engraver", "ae2ts:time_engraving" -> MachineJeiPresentation.icon(2).getItem();
            case "ae2ts:batch_assembly" -> MachineJeiPresentation.icon(3).getItem();
            case "ae2ts:spacetime_factory" -> MachineJeiPresentation.icon(4).getItem();
            case "ae2ts:hollow_dimension" -> MachineJeiPresentation.icon(5).getItem();
            default -> BuiltInRegistries.ITEM.getOptional(machineIcon(d.type())).orElse(Items.KNOWLEDGE_BOOK);
        };
        var label = switch (d.type().toString()) {
            case "mekanism:rotary" -> tr(MolecularResources.key(d.item()) instanceof appeng.api.stacks.AEFluidKey
                    ? "condensing" : "decondensing");
            case "neoecoae:cooling" -> Component.translatable("category.neoecoae.cooling");
            case "ae2ts:transform" -> Component.translatable("recipe.ae2ts.transform");
            case "ae2:transform" -> tr("transform");
            default -> source == Items.KNOWLEDGE_BOOK ? Component.literal(d.type().getPath().replace('_', ' ')) : source.getDescription();
        };
        g.fill(x+37, y+35, x+w-37, y+55, PAPER);
        g.renderItem(source.getDefaultInstance(), x+42, y+37);
        text(g, label, x+64, y+41, w-175, INK);
        centered(g, Component.literal(fraction(d.index(), d.total())), x+w-77, y+41, 73, TEAL);
        g.fill(x+10, y+62, x+w-10, y+h-57, PAPER);
        g.fill(x+10, y+62, x+w-10, y+82, 0xffc2d2de);
        centered(g, tr("batch"), x+63, y+68, 96, INK);
        text(g, tr("yield"), x+142, y+68, w-158, INK);
        var input = item(d.item(), recipe.required());
        int middle = y+126+(h-228)/2;
        slot(g, x+54, middle-23);
        icon(g, input, x+55, middle-22, false);
        centered(g, input.what().getDisplayName(), x+63, middle+4, 96, INK);
        centered(g, Component.literal("× " + amount(input)), x+63, middle+18, 96, TEAL);
        int arrow = x+105;
        g.fill(arrow, middle-2, arrow+20, middle+3, 0xff43939e);
        for (int i=0; i<8; i++) g.fill(arrow+20+i, middle-7+i, arrow+21+i, middle+8-i, 0xff43939e);
        var outputs = recipe.materials();
        int columns = (w-150)/20;
        if (outputs.size()<=recipeRows()) {
            int top = middle-outputs.size()*10;
            for (var output : outputs) {
                slot(g, x+143, top+2);
                icon(g, output, x+144, top+3, false);
                text(g, tr("amount", output.what().getDisplayName(), amount(output)), x+168, top+7, w-185, INK);
                top += 20;
            }
        } else {
            if (outputs.size()>recipeSlots()) outputFraction(g, outputs, recipeSlots(), 68);
            grid(g, outputs, x+143, middle-recipeRows()*10, columns, recipeRows());
        }
        centered(g, tr("cost", number(MolecularUnweaver.COST)), x+w/2, y+h-50, w-24, MUTED);
        text(g, tr(d.locked() ? "order" : d.chosen() ? "remembered" : "browse"), x+12, y+h-26, w-150, TEAL);
    }

    private void outputFraction(GuiGraphics g, List<GenericStack> outputs, int limit, int top) {
        centered(g, Component.literal(fraction(outputPage, Math.ceilDiv(outputs.size(), limit))), x+w-52, y+top, 37, INK);
    }
    private void grid(GuiGraphics g, List<GenericStack> stacks, int left, int top, int columns, int rows) {
        int limit = rows*columns, start = outputPage*limit, n = Math.min(limit, stacks.size()-start);
        top += (rows-Math.ceilDiv(n,columns))*10;
        for (int i=0; i<n; i++) {
            int sx = left+i%columns*20, sy = top+i/columns*20;
            slot(g, sx, sy);
            icon(g, stacks.get(start+i), sx+1, sy+1, true);
        }
    }
    private void slot(GuiGraphics g, int sx, int sy) {
        g.fill(sx, sy, sx+18, sy+18, 0xff8497a6);
        g.fill(sx+1, sy+1, sx+18, sy+18, 0xffd0dde5);
    }
    private void icon(GuiGraphics g, GenericStack stack, int sx, int sy, boolean count) {
        AEKeyRendering.drawInGui(minecraft, g, sx, sy, stack.what());
        icons.add(new Icon(sx, sy, stack));
        if (!count || stack.amount()<=1) return;
        String amount = Long.toString(stack.amount());
        if (amount.length()>4) amount = amount.substring(0,1) + "." + amount.charAt(1) + "e" + (amount.length()-1);
        float scale = Math.min(.8f, 18f/font.width(amount));
        g.pose().pushPose();
        g.pose().translate(sx+16, sy+11, 200);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, amount, -font.width(amount), 0, WHITE, true);
        g.pose().popPose();
    }
    private void centered(GuiGraphics g, Component label, int cx, int top, int room, int color) {
        text(g, label, cx-Math.min(room, font.width(label))/2, top, room, color);
    }
    private void text(GuiGraphics g, Component label, int left, int top, int room, int color) {
        String value = label.getString();
        if (font.width(value)>room) value = font.plainSubstrByWidth(value, Math.max(0,room-font.width("…"))) + "…";
        g.drawString(font, value, left, top, color, false);
    }
    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        if (tasks != null && (tasks.overControl(mx,my) || rowActions.stream().anyMatch(b -> b.isMouseOver(mx,my)))) return;
        for (var icon : icons) {
            if (mx<icon.x || mx>=icon.x+16 || my<icon.y || my>=icon.y+16) continue;
            var lines = new ArrayList<>(AEKeyRendering.getTooltip(icon.stack.what()));
            lines.add(Component.literal("× " + amount(icon.stack)));
            g.renderTooltip(font, lines, Optional.empty(), mx, my);
            return;
        }
        if (page instanceof Detail d && mx>=x+37 && mx<x+w-37 && my>=y+35 && my<y+55) {
            g.renderTooltip(font, font.split(Component.literal(d.recipe().id().toString()), width-36), mx, my);
        } else if (page == null && my>=y+61 && my<y+81) {
            boolean threads = mx>=x+w/2;
            int left = x+columnX(threads);
            if (mx>=left && mx<left+columnWidth())
                g.renderTooltip(font, List.of(tr(threads ? "thread_parallel" : "work_parallel"),
                        Component.literal(number(threads ? view.taskLimit() : view.parallel()))), Optional.empty(), mx, my);
        } else if (page == null && mx>=x+w/2 && mx<x+w-10 && my>=y+83 && my<y+101) {
            g.renderTooltip(font, font.split(tr("help"), Math.min(width-32, 260)), mx, my);
        } else if (tasks != null) {
            for (int i=0; i<tasks.size(); i++) if (tasks.overRow(i,mx,my)) {
                var row = view.reverse().rows().get(i);
                var input = item(row.item(),row.count());
                var lines = new ArrayList<Component>();
                lines.add(row.count()>0 ? tr("stock", input.what().getDisplayName(), amount(input)) : input.what().getDisplayName());
                lines.add(phase(row));
                if (row.required()>0 && row.count()>0 && !row.control().refunding())
                    lines.add(tr("batch").copy().append(" × "+amount(item(row.item(),row.required()))));
                if (!row.products().isEmpty()) {
                    lines.add(tr(row.returning() ? "buffer" : "yield"));
                    int start = productPage(row)*productSlots();
                    for (int j=start; j<Math.min(start+productSlots(),row.products().size()); j++) {
                        var product = row.products().get(j);
                        lines.add(Component.literal("→ ").append(product.what().getDisplayName()).append(" × "+amount(product)));
                    }
                    if (row.products().size()>productSlots()) lines.add(Component.literal(
                            fraction(productPage(row),Math.ceilDiv(row.products().size(),productSlots()))));
                }
                lines.add(destination(row));
                g.renderTooltip(font,lines,Optional.empty(),mx,my);
                return;
            }
        } else if (page instanceof Directory) {
            for (var child : children()) if (child instanceof PathButton row && row.isMouseOver(mx, my)) {
                var entry = row.entry;
                g.renderTooltip(font, List.of(item(entry.item(),1).what().getDisplayName(), tr("options", number(entry.count()))),
                        Optional.empty(), mx, my);
                return;
            }
        }
    }

    private Button button(int left, int top, int width, int height, Component label, boolean dark, Runnable action) {
        return addRenderableWidget(new Button(x+left, y+top, width, height, label, b -> action.run(), supplier -> supplier.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                boolean hover = active && isHoveredOrFocused();
                int bg = !active ? 0xffc3cfd8 : dark ? (hover ? 0xff368a98 : 0xff336374) : (hover ? 0xffb0d6de : 0xffb8cbd8);
                g.fill(getX(), getY(), getX()+width, getY()+height, bg);
                centered(g, getMessage(), getX()+width/2, getY()+(height-8)/2, width-4, !active ? MUTED : dark ? WHITE : INK);
            }
        });
    }

    private final class PathButton extends Button {
        private final Entry entry;
        PathButton(int left, int top, int width, int height, Entry entry) {
            super(left, top, width, height, item(entry.item(),1).what().getDisplayName(),
                    b -> request(Query.recipe(entry.item(), -1)), DEFAULT_NARRATION);
            this.entry = entry;
        }
        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            int left = getX(), top = getY();
            g.fill(left, top, left+width, top+height, isHoveredOrFocused() ? 0xffd7f2f3 : PAPER);
            top += (height-23)/2;
            AEKeyRendering.drawInGui(minecraft, g, left+4, top+3, item(entry.item(),1).what());
            int extra = entry.otherMaterials()>0 ? 21 : 0;
            text(g, getMessage(), left+25, top+7, width-72-extra, INK);
            if (entry.preview() == null)
                centered(g, tr("options", number(entry.count())), left+width-23, top+7, 43, TEAL);
            else {
                text(g, Component.literal("→"), left+width-37-extra, top+7, 12, TEAL);
                icon(g, entry.preview(), left+width-22-extra, top+3, true);
                if (extra>0) text(g, Component.literal("+" + entry.otherMaterials()), left+width-20, top+7, 19, TEAL);
            }
        }
    }
}
