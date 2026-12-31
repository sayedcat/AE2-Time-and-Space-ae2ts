package org.ae2ts.ae2ts.machine;

import java.text.NumberFormat;
import java.util.*;

import Item.ModItem;
import appeng.api.client.AEKeyRendering;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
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
    private static final int HEIGHT = 228;
    private final ResourceLocation dimension;
    private final BlockPos pos;
    private View view;
    private int x, y, w, refresh, pendingPage, chosenPage, outputPage;
    private Query query;
    private int pendingRequests;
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
        return new GenericStack(AEItemKey.of(BuiltInRegistries.ITEM.get(id)), n);
    }
    private static String fraction(int index, int count) { return (index + 1) + " / " + count; }
    private void request(Query next) {
        query = next;
        if (next != null) pendingRequests++;
        refresh = 0;
        PacketDistributor.sendToServer(new Request(dimension, pos, 0, next));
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
        var previous = view.reverse();
        view = update.view();
        var next = view.reverse().paths();
        // Replies arrive in order. A previous list refresh must not cancel a newer click on an item.
        if (next != null && pendingRequests > 0 && --pendingRequests > 0) return;
        if (query != null) {
            // Action acknowledgments only refresh the work data. Keep the browser open.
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
        if (!Objects.equals(page, next) || page == null && !previous.equals(view.reverse())) {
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
        w = Math.min(388, width - 12);
        if (page instanceof Detail d) outputPage = Math.min(outputPage, (d.recipe().materials().size()-1)/recipeSlots());
        else if (page == null) outputPage = Math.min(outputPage, Math.max(0, view.reverse().products().size()-1)/workSlots());
        x = (width - w) / 2;
        y = (height - HEIGHT) / 2;
        button(w-25, 4, 20, 19, Component.literal("×"), true, this::onClose);
        if (page == null) {
            button(w-87, 4, 58, 19, tr("paths"), true, this::directory);
            var state = view.reverse();
            int stopX = x+w-16-ProcessingTaskButton.WIDTH;
            int pauseX = stopX-ProcessingTaskButton.GAP-ProcessingTaskButton.WIDTH;
            addRenderableWidget(new ProcessingTaskButton(pauseX,y+93,false,dimension,pos,()->0)).bind(state.control());
            addRenderableWidget(new ProcessingTaskButton(stopX,y+93,true,dimension,pos,()->0)).bind(state.control());
            button(w-184, 93, 64, 18, tr("withdraw"), false, () -> PacketDistributor.sendToServer(
                    new Control(dimension, pos, Action.WITHDRAW, view.reverse().item(), null)))
                    .active = state.count() > 0 && !state.locked() && state.control() != null
                            && state.control().phase() == ProcessingTask.Phase.RUNNING;
            outputButtons(state.products(), workSlots(), 127);
            return;
        }
        button(w-87, 4, 58, 19, tr("back"), true, this::back);
        if (page instanceof Directory dir) {
            groupButtons(dir.pending(), false);
            groupButtons(dir.chosen(), true);
        } else if (page instanceof Detail d) {
            button(11, 35, 24, 20, Component.literal("<"), false, () -> browse(-1)).active = d.total() > 1;
            button(w-35, 35, 24, 20, Component.literal(">"), false, () -> browse(1)).active = d.total() > 1;
            button(w-131, 195, 120, 22, tr(d.locked() ? "locked" : d.chosen() ? "selected" : "select"), true, () -> {
                PacketDistributor.sendToServer(new Control(dimension, pos, Action.CHOOSE, d.item(), d.recipe().id()));
                chosenPage = 0;
                directory();
            }).active = !d.chosen() && !d.locked();
            outputButtons(d.recipe().materials(), recipeSlots(), 65);
        }
    }

    private int columnWidth() { return (w-26)/2; }
    private int columnX(boolean chosen) { return chosen ? w-10-columnWidth() : 10; }
    private void groupButtons(Group group, boolean chosen) {
        int left = columnX(chosen), size = columnWidth();
        for (int i=0; i<group.entries().size(); i++) {
            var entry = group.entries().get(i);
            addRenderableWidget(new PathButton(x+left, y+55+i*25, size, entry));
        }
        button(left, 183, 22, 18, Component.literal("<"), false, () -> turn(chosen, -1)).active = group.page() > 0;
        button(left+size-22, 183, 22, 18, Component.literal(">"), false, () -> turn(chosen, 1))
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

    private int workSlots() { return (w-36)/20 * 2; }
    private int recipeSlots() { return (w-150)/20 * 4; }
    private void outputButtons(List<GenericStack> stacks, int limit, int top) {
        int pages = Math.ceilDiv(stacks.size(), limit);
        if (pages <= 1) return;
        button(w-88, top, 17, 15, Component.literal("<"), false, () -> { outputPage--; rebuildWidgets(); })
                .active = outputPage > 0;
        button(w-32, top, 17, 15, Component.literal(">"), false, () -> { outputPage++; rebuildWidgets(); })
                .active = outputPage+1 < pages;
    }

    @Override public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (vertical == 0 || mx<x || mx>=x+w || my<y || my>=y+HEIGHT) return false;
        if (page instanceof Directory) turn(mx>=x+w/2, vertical>0 ? -1 : 1);
        else if (page instanceof Detail) browse(vertical>0 ? -1 : 1);
        else return false;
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
        g.fill(x, y, x+w, y+HEIGHT, 0xff677e8e);
        g.fill(x, y, x+w-1, y+HEIGHT-1, WHITE);
        g.fill(x+1, y+1, x+w-1, y+HEIGHT-1, 0xffd6dfe6);
        g.fill(x+1, y+1, x+w-1, y+27, NAVY);
        g.renderItem(UnificationSquareControllerRegistration.ITEM.get().getDefaultInstance(), x+8, y+6);
        text(g, page == null ? title : tr(page instanceof Directory ? "directory" : "recipe"), x+30, y+10, w-122, WHITE);
        if (page instanceof Directory dir) {
            group(g, dir.pending(), false);
            group(g, dir.chosen(), true);
            centered(g, tr("hint"), x+w/2, y+210, w-16, MUTED);
        } else if (page instanceof Detail d) detail(g, d);
        else work(g, view.reverse());
    }

    private Component phase(ReverseView state) {
        if (state.control() != null && state.control().refunding()) return Component.translatable("gui.ae2ts.mega.refunding");
        if (state.control() != null && state.control().paused()) return Component.translatable("gui.ae2ts.mega.paused");
        if (state.returning()) return tr(state.products().isEmpty() ? "refund" : state.portOutput() ? "port_wait" : "returning");
        if (state.count()>0 && state.unavailable()) return tr("unknown");
        if (state.item()!=null && !state.unavailable() && state.selection()==null) return tr("choose");
        if (!view.formed() || !view.online()) return tr("offline");
        if (state.count()==0) return tr("empty");
        if (state.missingEntropy()) return tr("entropy");
        if (state.count()<state.required()) return tr("short", number(state.required()));
        return tr("running", number(state.required()));
    }

    private void work(GuiGraphics g, ReverseView s) {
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
        g.fill(x+10, y+64, x+w-10, y+120, PAPER);
        text(g, tr("heading"), x+17, y+72, 81, TEAL);
        int statusWidth = w-118;
        var status = phase(s);
        text(g, status, x+w-17-Math.min(statusWidth, font.width(status)), y+72, statusWidth,
                s.missingEntropy() || s.returning() || s.count()>0 && s.selection()==null ? AMBER : MUTED);
        g.fill(x+17, y+86, x+w-17, y+87, 0xffcfdae2);
        slot(g, x+18, y+93);
        if (s.count()>0 && s.item()!=null) {
            var input = item(s.item(), s.count());
            icon(g, input, x+19, y+94, false);
            text(g, tr("stock", input.what().getDisplayName(), number(s.count())), x+43, y+98, w-231, INK);
        } else text(g, tr("no_stock"), x+43, y+98, w-231, MUTED);
        g.fill(x+10, y+126, x+w-10, y+191, PAPER);
        boolean refunding = s.control() != null && s.control().refunding();
        text(g, tr(s.returning() || refunding ? "buffer" : "yield"), x+17, y+131, w-110, TEAL);
        if (s.products().size() > workSlots()) outputFraction(g, s.products(), workSlots(), 131);
        if (s.products().size()==1) {
            var output = s.products().getFirst();
            slot(g, x+18, y+156);
            icon(g, output, x+19, y+157, false);
            text(g, tr("amount", output.what().getDisplayName(), number(output.amount())), x+43, y+161, w-62, INK);
        } else if (s.products().isEmpty()) {
            text(g, tr(refunding ? "refund_wait" : s.count()>0 && !s.unavailable() ? "undecided" : "no_output"), x+18, y+161, w-36, MUTED);
        } else {
            grid(g, s.products(), x+18, y+146, (w-36)/20, 2);
        }
        cost(g);
        if (s.count()>0 || !s.products().isEmpty()) {
            var dest = tr(refunding ? "network" : s.toPort() ? "port" : "provider");
            int room = (w-24)/2;
            text(g, dest, x+w-12-Math.min(room, font.width(dest)), y+202, room, TEAL);
        }
    }

    private void group(GuiGraphics g, Group list, boolean chosen) {
        int left = x+columnX(chosen), size = columnWidth();
        g.fill(left, y+34, left+size, y+54, chosen ? 0xff326e78 : 0xff526c82);
        text(g, tr(chosen ? "chosen" : "pending", number(list.total())), left+7, y+40, size-14, WHITE);
        g.fill(left, y+55, left+size, y+179, 0xffc7d3dd);
        if (list.entries().isEmpty()) centered(g, tr(chosen ? "none_chosen" : "none_pending"), left+size/2, y+111, size-12, MUTED);
        centered(g, Component.literal(fraction(list.page(), list.pages())), left+size/2, y+188, size-50, INK);
    }

    private void detail(GuiGraphics g, Detail d) {
        var recipe = d.recipe();
        var source = switch (d.type().toString()) {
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
            default -> BuiltInRegistries.ITEM.getOptional(d.type()).orElse(Items.KNOWLEDGE_BOOK);
        };
        var label = switch (d.type().toString()) {
            case "ae2ts:transform" -> Component.translatable("recipe.ae2ts.transform");
            case "ae2:transform" -> tr("transform");
            default -> source == Items.KNOWLEDGE_BOOK ? Component.literal(d.type().getPath().replace('_', ' ')) : source.getDescription();
        };
        g.fill(x+37, y+35, x+w-37, y+55, PAPER);
        g.renderItem(source.getDefaultInstance(), x+42, y+37);
        text(g, label, x+64, y+41, w-175, INK);
        centered(g, Component.literal(fraction(d.index(), d.total())), x+w-77, y+41, 73, TEAL);
        g.fill(x+10, y+62, x+w-10, y+171, PAPER);
        g.fill(x+10, y+62, x+w-10, y+82, 0xffc2d2de);
        centered(g, tr("batch"), x+63, y+68, 96, INK);
        text(g, tr("yield"), x+142, y+68, w-158, INK);
        var input = item(d.item(), recipe.required());
        slot(g, x+54, y+103);
        icon(g, input, x+55, y+104, false);
        centered(g, input.what().getDisplayName(), x+63, y+130, 96, INK);
        centered(g, Component.literal("× " + number(input.amount())), x+63, y+144, 96, TEAL);
        int arrow = x+105;
        g.fill(arrow, y+124, arrow+20, y+129, 0xff43939e);
        for (int i=0; i<8; i++) g.fill(arrow+20+i, y+119+i, arrow+21+i, y+134-i, 0xff43939e);
        var outputs = recipe.materials();
        int columns = (w-150)/20;
        if (outputs.size()<=4) {
            int top = y+126-outputs.size()*10;
            for (var output : outputs) {
                slot(g, x+143, top+2);
                icon(g, output, x+144, top+3, false);
                text(g, tr("amount", output.what().getDisplayName(), number(output.amount())), x+168, top+7, w-185, INK);
                top += 20;
            }
        } else {
            if (outputs.size()>recipeSlots()) outputFraction(g, outputs, recipeSlots(), 68);
            grid(g, outputs, x+143, y+86, columns, 4);
        }
        centered(g, tr("cost", number(MolecularUnweaver.COST)), x+w/2, y+178, w-24, MUTED);
        text(g, tr(d.locked() ? "order" : d.chosen() ? "remembered" : "browse"), x+12, y+202, w-150, TEAL);
    }

    private void cost(GuiGraphics g) {
        g.renderItem(ModItem.ENTROPY.get().getDefaultInstance(), x+11, y+198);
        text(g, tr("fee", number(MolecularUnweaver.COST)), x+32, y+202, w/2-34, MUTED);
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
        for (var icon : icons) {
            if (mx<icon.x || mx>=icon.x+16 || my<icon.y || my>=icon.y+16) continue;
            var lines = new ArrayList<>(AEKeyRendering.getTooltip(icon.stack.what()));
            lines.add(Component.literal("× " + number(icon.stack.amount())));
            g.renderTooltip(font, lines, Optional.empty(), mx, my);
            return;
        }
        if (page instanceof Detail d && mx>=x+37 && mx<x+w-37 && my>=y+35 && my<y+55) {
            g.renderTooltip(font, font.split(Component.literal(d.recipe().id().toString()), width-36), mx, my);
        } else if (page == null && mx>=x+10 && mx<x+w/2 && my>=y+195 && my<y+HEIGHT) {
            g.renderTooltip(font, font.split(tr("help"), Math.min(width-32, 260)), mx, my);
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
        PathButton(int left, int top, int width, Entry entry) {
            super(left, top, width, 23, item(entry.item(),1).what().getDisplayName(),
                    b -> request(Query.recipe(entry.item(), -1)), DEFAULT_NARRATION);
            this.entry = entry;
        }
        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            int left = getX(), top = getY();
            g.fill(left, top, left+width, top+height, isHoveredOrFocused() ? 0xffd7f2f3 : PAPER);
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
