package org.ae2ts.ae2ts.meinterface;

import appeng.client.gui.Icon;
import appeng.client.gui.style.Blitter;
import appeng.client.gui.widgets.IconButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class TimeInterfaceToolbarButton extends IconButton {
    public enum Kind { OUTPUT, INPUT, VECTOR, VECTOR_DISPLAY, ACCELERATION, INFINITY, TRANSFER }
    private final Kind kind;
    private final TimeTechInterfaceMenu menu;
    private final Blitter vectorIcon = Blitter.texture(ResourceLocation.fromNamespaceAndPath(
            "ae2ts", "textures/gui/interface_vector.png"), 16, 16).src(0, 0, 16, 16);
    private final Blitter[] inputIcons = createModeIcons("interface_input_modes.png");
    private final Blitter[] outputIcons = createModeIcons("interface_output_modes.png");
    private final Blitter watchIcon = Blitter.texture(ResourceLocation.fromNamespaceAndPath(
            "ae2ts", "textures/gui/interface_acceleration.png"), 16, 16).src(0, 0, 16, 16);
    private final Blitter infinityIcon = Blitter.texture(ResourceLocation.fromNamespaceAndPath(
            "ae2ts", "textures/gui/interface_infinity.png"), 16, 16).src(0, 0, 16, 16);

    private static Blitter[] createModeIcons(String filename) {
        var icons = new Blitter[4];
        var texture = ResourceLocation.fromNamespaceAndPath("ae2ts", "textures/gui/" + filename);
        for (int i = 0; i < icons.length; i++)
            icons[i] = Blitter.texture(texture, 64, 16).src(i * 16, 0, 16, 16);
        return icons;
    }

    public TimeInterfaceToolbarButton(Kind kind) {
        this(kind, null);
    }
    public TimeInterfaceToolbarButton(Kind kind, TimeTechInterfaceMenu menu) {
        this(kind, menu, () -> {});
    }
    public TimeInterfaceToolbarButton(Kind kind, TimeTechInterfaceMenu menu, Runnable openVector) {
        super(button -> {
            if (kind == Kind.VECTOR || kind == Kind.ACCELERATION || kind == Kind.TRANSFER) openVector.run();
            else if (kind == Kind.VECTOR_DISPLAY && menu != null) menu.setVectorDisplay(!menu.vectorDisplay);
            else if (menu != null && kind == Kind.INFINITY) menu.setInfinityMode(!menu.infinityMode);
            else if (menu != null) menu.cycleVectorMode(kind == Kind.OUTPUT);
        });
        this.kind = kind;
        this.menu = menu;
        setMessage(Component.translatable("gui.ae2ts.interface_toolbar." + kind.name().toLowerCase(java.util.Locale.ROOT)));
    }

    public Kind kind() { return kind; }

    @Override public java.util.List<Component> getTooltipMessage() {
        if (menu != null && kind == Kind.INFINITY) return java.util.List.of(
                getMessage(), Component.translatable(menu.infinityMode
                        ? "gui.ae2ts.interface_infinity.on" : "gui.ae2ts.interface_infinity.off"));
        if (menu != null && kind == Kind.VECTOR_DISPLAY) return java.util.List.of(
                getMessage(), Component.translatable(menu.vectorDisplay
                        ? "gui.ae2ts.interface_vector_display.on" : "gui.ae2ts.interface_vector_display.off"));
        if (menu != null && kind == Kind.ACCELERATION) return java.util.List.of(
                Component.translatable("gui.ae2ts.interface_toolbar.acceleration"),
                menu.vectorOutput&&(menu.vectorOutputMode==0||menu.vectorOutputMode==2)
                        ?Component.translatable("gui.ae2ts.vector.acceleration", 128 << menu.vectorAccelerationTier, org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.costBucketsLabel(menu.vectorAccelerationTier))
                        :Component.translatable("gui.ae2ts.interface_acceleration.off"));
        if(kind==Kind.TRANSFER)return java.util.List.of(getMessage());
        if (menu == null || kind == Kind.VECTOR) return super.getTooltipMessage();
        int mode = kind == Kind.OUTPUT ? menu.vectorOutputMode : menu.vectorInputMode;
        String resource = org.ae2ts.ae2ts.vector.VectorResourceMode.fromId(mode).name().toLowerCase(java.util.Locale.ROOT);
        boolean selected = kind == Kind.OUTPUT ? menu.vectorOutput : menu.vectorInput;
        if(kind==Kind.OUTPUT){selected=selected&&(mode==1||mode==2);resource=selected?"items":"reject";}
        var tooltip = new java.util.ArrayList<Component>(java.util.List.of(Component.translatable("gui.ae2ts.vector." + kind.name().toLowerCase(java.util.Locale.ROOT) + "." + resource),
                Component.translatable(resource.equals("reject") ? "gui.ae2ts.vector.rejected"
                        : selected ? "gui.ae2ts.vector.active" : "gui.ae2ts.vector.inactive"),
                Component.translatable("gui.ae2ts.vector.click_cycle")));
        if (kind == Kind.OUTPUT && menu.supportsVector()) {
            tooltip.add(Component.translatable("gui.ae2ts.vector.manager_acceleration"));
        }
        return tooltip;
    }

    @Override protected Icon getIcon() {
        return switch (kind) {
            case OUTPUT -> menu == null ? Icon.ARROW_UP : null;
            case INPUT -> menu == null ? Icon.ARROW_DOWN : null;
            case VECTOR, VECTOR_DISPLAY, ACCELERATION, INFINITY, TRANSFER -> null;
        };
    }

    @Override public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        if (visible && (kind == Kind.INPUT || kind == Kind.OUTPUT) && menu != null) {
            boolean output = kind == Kind.OUTPUT;
            var mode = org.ae2ts.ae2ts.vector.VectorResourceMode.fromId(output ? menu.vectorOutputMode : menu.vectorInputMode);
            if(output)mode=menu.vectorOutput&&(mode==org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS||mode==org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH)
                    ?org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS:org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT;
            (output ? outputIcons : inputIcons)[mode.ordinal()]
                    .dest(getX(), getY() + 1 + (isHovered() ? 1 : 0)).zOffset(3).blit(graphics);
        }
        if (visible && menu != null && (kind == Kind.INPUT || kind == Kind.OUTPUT) && (kind == Kind.OUTPUT ? menu.vectorOutput&&(menu.vectorOutputMode==1||menu.vectorOutputMode==2) : menu.vectorInput)) {
            graphics.pose().pushPose(); graphics.pose().translate(0, 0, 5);
            graphics.fill(getX()-1, getY()+3, getX()+1, getY()+17, 0xFF88D8ED);
            graphics.pose().popPose();
        }
        if (visible && kind == Kind.VECTOR) {
            vectorIcon.dest(getX(), getY() + 1 + (isHovered() ? 1 : 0)).zOffset(3).blit(graphics);
        }
        if (visible && kind == Kind.VECTOR_DISPLAY) {
            vectorIcon.colorRgb(menu != null && menu.vectorDisplay ? 0xFFFFFF : 0x777780)
                    .dest(getX(), getY() + 1 + (isHovered() ? 1 : 0)).zOffset(3).blit(graphics);
            graphics.pose().pushPose(); graphics.pose().translate(0, 0, 5);
            graphics.fill(getX()-1, getY()+3, getX()+1, getY()+17,
                    menu != null && menu.vectorDisplay ? 0xFF88D8ED : 0xFF777780);
            graphics.pose().popPose();
        }
        if (visible && kind == Kind.ACCELERATION)
            watchIcon.dest(getX(), getY() + 1 + (isHovered() ? 1 : 0)).zOffset(3).blit(graphics);
        if(visible&&kind==Kind.TRANSFER){graphics.pose().pushPose();graphics.pose().translate(0,0,6);int x=getX()+2,y=getY()+5;
            graphics.fill(x,y,x+12,y+2,0xFFB9C5E3);graphics.fill(x,y+7,x+12,y+9,0xFFB9C5E3);
            graphics.fill(x+3,y-2,x+6,y+4,0xFF8FE0EF);graphics.fill(x+8,y+5,x+11,y+11,0xFFDDD3AA);graphics.pose().popPose();
        }
        if (visible && kind == Kind.INFINITY) {
            infinityIcon.colorRgb(menu != null && menu.infinityMode ? 0xFFFFFF : 0x808080)
                    .dest(getX(), getY() + 1 + (isHovered() ? 1 : 0)).zOffset(3).blit(graphics);
            if (menu != null && menu.infinityMode) {
                graphics.pose().pushPose(); graphics.pose().translate(0, 0, 5);
                graphics.fill(getX()-1, getY()+3, getX()+1, getY()+17, 0xFF88D8ED);
                graphics.pose().popPose();
            }
        }
    }
}
