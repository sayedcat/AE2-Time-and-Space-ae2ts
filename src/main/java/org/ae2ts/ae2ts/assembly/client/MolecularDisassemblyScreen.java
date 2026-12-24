package org.ae2ts.ae2ts.assembly.client;

import appeng.client.gui.Icon;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.ae2ts.ae2ts.assembly.MolecularDisassemblyMenu;

public final class MolecularDisassemblyScreen extends AbstractContainerScreen<MolecularDisassemblyMenu> {
    private static final int[] TILE_COLORS = {0xFFEAF2F6, 0xFF8FC6DA};
    private int sideButtonX(int side) { return switch (side) { case 1 -> 68; case 3 -> 20; default -> 44; }; }
    private int sideButtonY(int side) { return height / 2 + switch (side) { case 0 -> -48; case 1, 3 -> -24; case 2 -> 0; default -> 0; }; }

    public MolecularDisassemblyScreen(MolecularDisassemblyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 0;
        imageHeight = 0;
    }

    @Override protected void init() { super.init(); }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {}

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xF014171F);
        graphics.drawString(font, Component.translatable("block.ae2ts.molecular_disassembly_workbench"),
                18, 18, 0xFFE3EAF2, false);

        // Keep square cells and let the board fill 90% of the screen's shorter side.
        int cell = Math.max(1, (int)(Math.min(width, height) * 0.90 / 13));
        int board = cell * 13;
        int controlArea = 110;
        int left = controlArea + Math.max(0, (width - controlArea - board) / 2);
        int top = (height - board) / 2;
        drawGrid(graphics, left, top, cell, board);
        drawFlows(graphics, left, top, cell, partialTick);
        drawSideConfiguration(graphics, mouseX, mouseY);
        for (int side = 0; side < 4; side++) {
            int x = sideButtonX(side);
            int y = sideButtonY(side);
            if (mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 20) {
                graphics.renderTooltip(font, Component.translatable("gui.ae2ts.molecular_workbench.side_mode",
                        directionName(sideDirection(side)), Component.translatable(switch(menu.sideMode(side)){
                            case 0 -> "gui.ae2ts.molecular_workbench.input";
                            case 1 -> "gui.ae2ts.molecular_workbench.output";
                            default -> "gui.ae2ts.molecular_workbench.disabled";
                        })), mouseX, mouseY);
                break;
            }
        }
    }

    private void drawGrid(GuiGraphics graphics, int left, int top, int cell, int board) {
        graphics.fill(left - 14, top - 14, left + board + 14, top + board + 14, 0xFF171B24);
        graphics.fill(left - 15, top - 15, left + board + 15, top + board + 15, 0xFF596B80);
        graphics.fill(left - 13, top - 13, left + board + 13, top + board + 13, 0xFF171B24);
        for (int row = 0; row < 13; row++) {
            for (int column = 0; column < 13; column++) {
                int x = left + column * cell;
                int y = top + row * cell;
                graphics.fill(x, y, x + cell, y + cell, TILE_COLORS[(row + column) & 1]);
                graphics.fill(x, y, x + cell, y + 1, 0xFF547C94);
                graphics.fill(x, y, x + 1, y + cell, 0xFF547C94);
            }
        }
    }

    private void drawFlows(GuiGraphics graphics, int left, int top, int cell, float partialTick) {
        if (minecraft.level == null) return;
        double now = minecraft.level.getGameTime() + partialTick;
        graphics.enableScissor(left, top, left + cell * 13, top + cell * 13);
        for (var flow : menu.flows()) {
            double progress = Math.clamp((now-flow.moved()) / org.ae2ts.ae2ts.assembly.MolecularDisassemblyBlockEntity.STEP_TICKS,0,1);
            double x=flow.oldX()+(flow.x()-flow.oldX())*progress+0.5;
            double y=flow.oldY()+(flow.y()-flow.oldY())*progress+0.5;            float scale = Math.min(1.5f, cell * 0.8f / 16);
            graphics.pose().pushPose();
            graphics.pose().translate(left + x * cell - 8 * scale, top + y * cell - 8 * scale, 0);
            graphics.pose().scale(scale, scale, 1);
            graphics.renderItem(flow.icon(), 0, 0);
            graphics.pose().popPose();
        }
        graphics.disableScissor();
    }

    private void drawSideConfiguration(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int side = 0; side < 4; side++) {
            int x = sideButtonX(side);
            int y = sideButtonY(side);
            boolean hovered = mouseX >= x && mouseX < x + 18
                    && mouseY >= y && mouseY < y + 20;
            (hovered ? Icon.TOOLBAR_BUTTON_BACKGROUND_HOVER : Icon.TOOLBAR_BUTTON_BACKGROUND)
                    .getBlitter().dest(x, y).blit(graphics);
            drawModeIcon(graphics,x+9,y+9,side,menu.sideMode(side));
        }
    }

    private void drawModeIcon(GuiGraphics graphics,int cx,int cy,int side,int mode){
        if(mode==2){
            for(int i=-4;i<=4;i++){
                graphics.fill(cx+i-1,cy+i-1,cx+i+1,cy+i+1,0xFFFF5555);
                graphics.fill(cx+i-1,cy-i-1,cx+i+1,cy-i+1,0xFFFF5555);
            }
            return;
        }
        // The four buttons surround a center: input points inward, output outward.
        int dx=switch(side){case 1->-1;case 3->1;default->0;};
        int dy=switch(side){case 0->1;case 2->-1;default->0;};
        if(mode==1){dx=-dx;dy=-dy;}
        int color=mode==0?0xFF76D7F5:0xFFFFCE70;
        for(int i=-5;i<=4;i++)graphics.fill(cx+dx*i-1,cy+dy*i-1,cx+dx*i+2,cy+dy*i+2,color);
        for(int i=0;i<5;i++)for(int sign:new int[]{-1,1}){
            int px=cx+dx*(5-i)-dy*i*sign,py=cy+dy*(5-i)+dx*i*sign;
            graphics.fill(px-1,py-1,px+1,py+1,color);
        }
    }

    private Direction sideDirection(int side) {
        Direction front = menu.facing();
        return switch (side) {
            case 0 -> front;
            case 1 -> front.getClockWise();
            case 2 -> front.getOpposite();
            case 3 -> front.getCounterClockWise();
            default -> front;
        };
    }

    private Component directionName(Direction direction) {
        String point = switch (direction) {
            case NORTH -> "north";
            case EAST -> "east";
            case SOUTH -> "south";
            case WEST -> "west";
            default -> "north";
        };
        return Component.translatable("gui.ae2ts.molecular_workbench.direction." + point);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int side = 0; side < 4; side++) {
                int x = sideButtonX(side);
                int y = sideButtonY(side);
                if (mouseX >= x && mouseX < x + 18
                        && mouseY >= y && mouseY < y + 20) {
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, side);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public boolean isPauseScreen() { return false; }
}
