package org.ae2ts.ae2ts.injector;

import appeng.client.gui.Icon;
import appeng.core.definitions.AEItems;
import appeng.core.localization.GuiText;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.ae2ts.ae2ts.client.MachineToolbarButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class TimeInjectorScreen extends AbstractContainerScreen<TimeInjectorMenu> {
    private static final ResourceLocation PANEL = ResourceLocation.fromNamespaceAndPath("ae2ts", "textures/gui/time_injector_panel.png");
    private static final ResourceLocation PROGRESS = ResourceLocation.parse("ae2ts:textures/gui/spacetime_assembly_progress.png");
    private boolean configuring;
    private MachineToolbarButton autoOutputButton;
    private MachineToolbarButton outputSidesButton;
    // Cross-shaped six-face layout: front, back, left, right, up, down.
    private static final int[][] FACE_POS = {{76,58},{96,80},{56,58},{96,58},{76,36},{76,80}};
    public TimeInjectorScreen(TimeInjectorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title); imageWidth = 176; imageHeight = 176;
    }
    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) { event.register(TimeInjectorRegistration.MENU.get(), TimeInjectorScreen::new); }
    @Override protected void init() {
        super.init();
        autoOutputButton = addRenderableWidget(new MachineToolbarButton(leftPos - 21, topPos + 3,
                () -> menu.autoOutput() ? Icon.AUTO_EXPORT_ON : Icon.AUTO_EXPORT_OFF,
                button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0)));
        outputSidesButton = addRenderableWidget(new MachineToolbarButton(leftPos - 21, topPos + 25,
                () -> null, button -> configure(true)));
        updateToolbar();
    }
    private void updateToolbar() {
        if (configuring && !menu.autoOutput()) configure(false);
        autoOutputButton.visible = !configuring;
        outputSidesButton.visible = !configuring && menu.autoOutput();
        autoOutputButton.setMessage(Component.translatable("gui.ae2ts.injector.auto_" + (menu.autoOutput() ? "on" : "off")));
        outputSidesButton.setMessage(Component.translatable("gui.ae2ts.injector.output_sides"));
    }
    /** Reserved for the sidebars so JEI cannot draw or intercept clicks over them. */
    public java.util.List<Rect2i> extraGuiAreas() {
        if (configuring) return java.util.List.of();
        return java.util.List.of(new Rect2i(leftPos - 24, topPos, 24, menu.autoOutput() ? 48 : 26),
                new Rect2i(leftPos + 176, topPos, 24, 78));
    }
    private void clickSound() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }
    private void icon(GuiGraphics graphics, Icon icon, int x, int y) {
        icon.getBlitter().dest(leftPos + x, topPos + y).blit(graphics);
    }
    private void button(GuiGraphics graphics, int x, int y, boolean hovered) {
        icon(graphics, hovered ? Icon.TOOLBAR_BUTTON_BACKGROUND_HOVER : Icon.TOOLBAR_BUTTON_BACKGROUND, x, y);
    }
    private void configure(boolean value) { configuring = value; menu.setConfiguring(value); }
    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mx, int my) {
        if (configuring) {
            graphics.fill(leftPos+39,topPos+19,leftPos+133,topPos+113,0xFF413F54);
            graphics.fill(leftPos+40,topPos+20,leftPos+132,topPos+112,0xFFF2F2F2);
            graphics.fill(leftPos+42,topPos+22,leftPos+130,topPos+110,0xFFCBCCD4);
            button(graphics, 124, 14, inside(mx,my,124,14,18,20));
            icon(graphics, Icon.BACK, 125, 15);
            for (int side = 0; side < 6; side++) {
                int x = FACE_POS[side][0], y = FACE_POS[side][1];
                boolean selected = (menu.outputMask() & (1 << side)) != 0;
                button(graphics, x, y, selected || inside(mx,my,x,y,18,20));
                if (selected) graphics.fill(leftPos+x+3,topPos+y+17,leftPos+x+15,topPos+y+18,0xFF95E7FF);
                graphics.renderItem(menu.neighborIcon(side), leftPos+x+1, topPos+y+1);
            }
            icon(graphics, Icon.S_CLEAR, 123, 100);
            return;
        }
        graphics.blit(PANEL, leftPos, topPos, 24, 0, 200, 176, 224, 176);
        if (menu.autoOutput()) graphics.blit(PANEL, leftPos - 24, topPos, 0, 0, 24, 48, 224, 176);
        else {
            // Close the shortened toolbar with the same seamless edge as the original panel.
            graphics.blit(PANEL, leftPos - 24, topPos, 0, 0, 24, 24, 224, 176);
            graphics.blit(PANEL, leftPos - 24, topPos + 24, 0, 46, 24, 2, 224, 176);
            graphics.blit(PANEL, leftPos, topPos + 26, 24, 48, 2, 22, 224, 176);
        }
        graphics.fill(leftPos+18,topPos+18,leftPos+59,topPos+75,org.ae2ts.ae2ts.client.AeGuiTheme.PANEL);
        for(int i=0;i<4;i++)org.ae2ts.ae2ts.client.AeGuiTheme.slot(graphics,leftPos+20+i%2*18,topPos+29+i/2*18);
        // The same 31x10 right-facing indicator as the assembly machine.
        graphics.setColor(.56f,.57f,.64f,1);
        graphics.blit(PROGRESS,leftPos+72,topPos+41,0,0,31,10,31,10);
        graphics.setColor(1,1,1,1);
        float progress=menu.duration()>0?Math.clamp((float)menu.progress()/menu.duration(),0,1):0;
        int width=(int)Math.ceil(31*progress);
        if(width>0)graphics.blit(PROGRESS,leftPos+72,topPos+41,0,0,width,10,31,10);
        org.ae2ts.ae2ts.client.AeGuiTheme.inventory(graphics,menu,leftPos,topPos);
        org.ae2ts.ae2ts.client.MachineEnergyBar.render(graphics,leftPos,topPos,menu.energyStored(),menu.energyCapacity());
        for (int card = 0; card < 4; card++) if (!menu.slots.get(2 + card).hasItem()) icon(graphics, Icon.BACKGROUND_UPGRADE, 180, 5 + 18 * card);
    }
    @Override protected void renderLabels(GuiGraphics graphics, int mx, int my) {
        if (!configuring) graphics.drawString(font, title, 8, 6, 0x413f54, false);
    }
    @Override protected void renderSlotContents(GuiGraphics graphics, ItemStack stack, Slot slot, String count) {
        if (slot.index < TimeInjectorMenu.MACHINE_SLOTS) org.ae2ts.ae2ts.client.MachineStackCount.renderSlot(graphics, font, stack, slot, count);
        else super.renderSlotContents(graphics, stack, slot, count);
    }
    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= leftPos + x && mx < leftPos + x + w && my >= topPos + y && my < topPos + y + h;
    }
    @Override protected boolean hasClickedOutside(double mx, double my, int left, int top, int button) {
        if (!configuring && (inside(mx,my,176,0,24,78) || inside(mx,my,-24,0,24,menu.autoOutput() ? 48 : 26))) return false;
        return super.hasClickedOutside(mx,my,left,top,button);
    }
    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (configuring) {
            if (button == 0) {
                if (inside(mx,my,124,14,18,20)) { clickSound(); configure(false); return true; }
                if (inside(mx,my,123,100,8,8)) { clickSound(); minecraft.gameMode.handleInventoryButtonClick(menu.containerId,16); return true; }
                for (int side = 0; side < 6; side++) if (inside(mx,my,FACE_POS[side][0],FACE_POS[side][1],18,20)) {
                    clickSound(); minecraft.gameMode.handleInventoryButtonClick(menu.containerId,10+side); return true;
                }
            }
            return true;
        }
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (configuring && key == 256) { configure(false); return true; }
        return super.keyPressed(key,scanCode,modifiers);
    }
    @Override public void render(GuiGraphics graphics, int mx, int my, float partialTick) {
        updateToolbar();
        super.render(graphics,mx,my,partialTick);
        String help = null;
        if (configuring) {
            if (inside(mx,my,124,14,18,20)) help="back";
            if (inside(mx,my,123,100,8,8)) help="clear";
            for (int side=0;side<6;side++) if (inside(mx,my,FACE_POS[side][0],FACE_POS[side][1],18,20)) help="face_"+side;
        } else if (inside(mx,my,-21,3,18,20)) help="auto_"+(menu.autoOutput()?"on":"off");
        else if (menu.autoOutput() && inside(mx,my,-21,25,18,20)) help="output_sides";
        else if (inside(mx,my,179,4,18,72)) {
            int card=(my-topPos-4)/18;
            if (!menu.slots.get(2+card).hasItem()) help="speed_cards";
        }
        if (!configuring && org.ae2ts.ae2ts.client.MachineEnergyBar.hovered(mx,my,leftPos,topPos))
            graphics.renderTooltip(font,org.ae2ts.ae2ts.client.MachineEnergyBar.tooltip(menu.energyStored(),menu.energyCapacity()),mx,my);
        else if (help!=null && help.startsWith("auto_")) graphics.renderComponentTooltip(font,java.util.List.of(
                Component.translatable("gui.ae2ts.injector."+help),
                Component.translatable("gui.ae2ts.injector."+help+"_desc").withStyle(net.minecraft.ChatFormatting.GRAY)),mx,my);
        else if ("speed_cards".equals(help)) graphics.renderComponentTooltip(font, org.ae2ts.ae2ts.upgrade.HyperspacetimeCard.localTooltip(), mx, my);
        else if (help!=null) graphics.renderTooltip(font,Component.translatable("gui.ae2ts.injector."+help),mx,my);
        else if (!configuring) renderTooltip(graphics,mx,my);
    }
}
