package org.ae2ts.ae2ts.meinterface;

import appeng.client.gui.implementations.InterfaceScreen;
import appeng.client.gui.style.ScreenStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.GuiGraphics;
import appeng.menu.SlotSemantics;

public final class TimeTechInterfaceScreen extends InterfaceScreen<TimeTechInterfaceMenu> {
    private final InterfaceTransferPanel transferPanel;
    private final VectorConnectionsPanel vectorPanel;
    private final PartAccelerationPanel accelerationPanel;
    public TimeTechInterfaceScreen(TimeTechInterfaceMenu menu, Inventory inventory, Component title, ScreenStyle style) {
        super(menu, inventory, title, style);
        transferPanel=new InterfaceTransferPanel(menu);
        addToLeftToolbar(new TimeInterfaceToolbarButton(TimeInterfaceToolbarButton.Kind.TRANSFER,menu,transferPanel::toggle));
        vectorPanel = new VectorConnectionsPanel(menu);
        accelerationPanel = new PartAccelerationPanel(menu);
        setTextContent(TEXT_ID_DIALOG_TITLE, title);
        addToLeftToolbar(new TimeInterfaceToolbarButton(TimeInterfaceToolbarButton.Kind.OUTPUT, menu));
        addToLeftToolbar(new TimeInterfaceToolbarButton(TimeInterfaceToolbarButton.Kind.INPUT, menu));
        if (menu.supportsVector()) {
            addToLeftToolbar(new TimeInterfaceToolbarButton(TimeInterfaceToolbarButton.Kind.VECTOR, menu, vectorPanel::open));
            addToLeftToolbar(new TimeInterfaceToolbarButton(TimeInterfaceToolbarButton.Kind.VECTOR_DISPLAY, menu));
        } else {
            addToLeftToolbar(new TimeInterfaceToolbarButton(TimeInterfaceToolbarButton.Kind.ACCELERATION, menu, accelerationPanel::open));
        }
        if (menu.supportsInfinityMode())
            addToLeftToolbar(new TimeInterfaceToolbarButton(TimeInterfaceToolbarButton.Kind.INFINITY, menu));
    }

    @Override
    protected void init() {
        super.init();
        removeEaepScaleButtons();
        for (var child : children()) {
            if (child instanceof AbstractWidget widget && child.getClass().getName().equals(
                    "appeng.client.gui.implementations.InterfaceScreen$SetAmountButton")) {
                if (menu.supportsUnlimited())
                    widget.setMessage(Component.translatable("gui.ae2ts.interface_amount_mode"));
            }
        }
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if(transferPanel.isOpen())return transferPanel.click(x,y,button,width,height);
        if (accelerationPanel.isOpen()) return accelerationPanel.click(x, y, button, width, height);
        if (vectorPanel.isOpen()) return vectorPanel.click(x, y, button, width, height);
        if ((button == 0 || button == 1) && hasShiftDown() && menu.supportsUnlimited()) {
            var slots = menu.getSlots(SlotSemantics.CONFIG);
            for (int i = 0; i < slots.size(); i++) {
                var slot = slots.get(i);
                // Use the same slot-relative rectangle as AE's amount gear, including after scaling.
                if (!slot.getItem().isEmpty() && x >= leftPos + slot.x && x < leftPos + slot.x + 16
                        && y >= topPos + slot.y - 18 && y < topPos + slot.y - 2) {
                    menu.toggleUnlimited(i);
                    net.minecraft.client.Minecraft.getInstance().getSoundManager().play(
                            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                                    net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    return true;
                }
            }
        }
        return super.mouseClicked(x, y, button);
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (accelerationPanel.isOpen()) { accelerationPanel.render(graphics, mouseX, mouseY, width, height); return; }
        if (vectorPanel.isOpen()) { vectorPanel.render(graphics, mouseX, mouseY, width, height); return; }
        super.render(graphics, mouseX, mouseY, partialTick);
        if(transferPanel.isOpen())transferPanel.render(graphics,width,height);
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if(transferPanel.isOpen()){if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE)transferPanel.toggle();return true;}
        if (accelerationPanel.isOpen()) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) accelerationPanel.close();
            return true;
        }
        if (vectorPanel.isOpen()) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) vectorPanel.close();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (transferPanel.isOpen()||accelerationPanel.isOpen()) return true;
        if (vectorPanel.isOpen()) { vectorPanel.scroll(vertical); return true; }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        if(transferPanel.isOpen()){transferPanel.release();return true;}
        return vectorPanel.isOpen() || accelerationPanel.isOpen() || super.mouseReleased(x, y, button);
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if(transferPanel.isOpen()){transferPanel.move(x,width);return true;}
        return vectorPanel.isOpen() || accelerationPanel.isOpen() || super.mouseDragged(x, y, button, dx, dy);
    }
    public boolean vectorPanelOpen() { return vectorPanel.isOpen(); }
    public boolean accelerationPanelOpen() { return accelerationPanel.isOpen(); }
    @Override public java.util.List<net.minecraft.client.renderer.Rect2i> getExclusionZones() {
        var zones = super.getExclusionZones();
        if(transferPanel!=null&&transferPanel.isOpen())zones.add(new net.minecraft.client.renderer.Rect2i(Math.max(4,(width-210)/2),Math.max(4,(height-68)/2),210,68));
        // The modal page is wider than the stocking menu. Recipe browsers must not
        // keep invisible ingredient click targets over the return/disconnect buttons.
        if (vectorPanel != null && vectorPanel.isOpen()) zones.add(vectorPanel.bounds(width, height));
        if (accelerationPanel != null && accelerationPanel.isOpen()) zones.add(accelerationPanel.bounds(width, height));
        return zones;
    }

    @Override public void drawFG(GuiGraphics graphics, int offsetX, int offsetY, int mouseX, int mouseY) {
        super.drawFG(graphics, offsetX, offsetY, mouseX, mouseY);
        var slots = menu.getSlots(SlotSemantics.CONFIG);
        for (int i = 0; i < slots.size(); i++) {
            if (menu.isUnlimited(i)) {
                var slot = slots.get(i);
                graphics.fill(slot.x + 6, slot.y - 8, slot.x + 16, slot.y - 1, 0xFF344555);
                graphics.drawString(font, "∞", slot.x + 7, slot.y - 9, 0xFFBFF9FF, false);
            }
        }
    }

    @Override public void renderSlot(GuiGraphics graphics, net.minecraft.world.inventory.Slot slot) {
        super.renderSlot(graphics, slot);
        int index = menu.getSlots(SlotSemantics.CONFIG).indexOf(slot);
        if (index >= 0 && menu.isUnlimited(index)) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 300);
            graphics.drawString(font, "∞", slot.x + 9, slot.y + 9, 0xFFFFFFFF, true);
            graphics.pose().popPose();
        }
    }

    @Override protected void updateBeforeRender() {
        super.updateBeforeRender();
        var slots = menu.getSlots(SlotSemantics.CONFIG);
        for (int i = 0; i < slots.size(); i++)
            ((appeng.menu.slot.AppEngSlot) slots.get(i)).setHideAmount(menu.isUnlimited(i));
    }

    @Override
    public void containerTick() {
        super.containerTick();
        // EAEP adds the six buttons again from AEBaseScreen.containerTick.
        removeEaepScaleButtons();
    }

    private void removeEaepScaleButtons() {
        // These are the only ActionEPPButtons added to an AE interface screen.
        // Avoid a hard dependency on either optional addon. Removing the actual
        // widget also removes mouse/keyboard focus and narration targets.
        var children = children();
        for (int i = children.size() - 1; i >= 0; i--) {
            var child = children.get(i);
            if (child instanceof AbstractWidget widget && child.getClass().getName().equals(
                    "com.glodblock.github.extendedae.client.button.ActionEPPButton")) {
                removeWidget(widget);
            }
        }
    }
}
