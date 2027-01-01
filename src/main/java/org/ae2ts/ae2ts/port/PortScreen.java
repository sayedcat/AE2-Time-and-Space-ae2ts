package org.ae2ts.ae2ts.port;

import appeng.api.client.AEKeyRendering;
import appeng.client.gui.Icon;
import net.minecraft.client.renderer.Rect2i;
import net.neoforged.neoforge.network.PacketDistributor;
import appeng.api.stacks.*;
import appeng.client.gui.me.common.StackSizeRenderer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.client.AeGuiTheme;
import static org.ae2ts.ae2ts.client.AeGuiTheme.*;

@EventBusSubscriber(modid="ae2ts", value=Dist.CLIENT)
public final class PortScreen extends AbstractContainerScreen<PortMenu> {
    private static final int HINT = 0xff51556b, PURPLE = 0xff534385;
    private static final ResourceLocation INTERFACE = ResourceLocation.parse("ae2:textures/guis/interface.png");
    private final boolean me, input;
    private final ItemStack icon;
    private final List<Component> tips = new ArrayList<>();

    private int dragMask;

    @SubscribeEvent public static void setup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        if (PortRegistration.MEK && !PortRegistration.APP_MEK) event.enqueueWork(PortChemicalRenderer::register);
    }
    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) {
        event.register(PortRegistration.MENU.get(), PortScreen::new);
        appeng.init.client.InitScreens.register(event, PortRegistration.AMOUNT.get(), PortAmountScreen::new,
                "/screens/set_stock_amount.json");
    }
    public PortScreen(PortMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 182;
        imageHeight = 240;
        me = menu.kind() == PortMenu.Kind.ME;
        input = menu.kind() == PortMenu.Kind.INPUT;
        icon = menu.kind().icon();
    }
    private static Component tr(String key, Object... args) {
        return Component.translatable("gui.ae2ts.port." + key, args);
    }
    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x+w && my >= y && my < y+h;
    }
    private void label(GuiGraphics g, Component text, int x, int y, int limit, int color) {
        float scale = Math.min(1f, limit / (float)Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y + 4 * (1 - scale), 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }
    private void right(GuiGraphics g, String text, int x, int y, int color) {
        g.drawString(font, text, x - font.width(text), y, color, false);
    }
    private Component status() {
        if (me) return tr(menu.online() ? "online" : "offline");
        return tr(input ? (menu.mode() == 1 ? "pull" : "manual_in") : (menu.mode() == 1 ? "push" : "manual_out"));
    }
    private int statusLeft() { return 160 - font.width(status()); }
    private void header(GuiGraphics g, int mx, int my) {
        int accent = me ? 0xffa79af7 : input ? 0xff54cfc1 : 0xff59a8f0;
        int x = statusLeft();
        boolean active = me ? menu.online() : menu.mode() == 1;
        g.renderItem(icon,8,4);
        label(g, title, 28,8,x-32,TEXT);
        if (!me && inside(mx,my,x-2,4,176-x,16)) {
            g.fill(x-2,4,174,20,0x88eef2ff);
            tips.add(tr(input ? "hint_pull" : "hint_push"));
        }
        g.fill(x+2,9,x+7,14,EDGE);
        g.fill(x+3,10,x+6,13,active ? (me ? 0xff64e1ab : accent) : SHADOW);
        g.fill(x+3,10,x+5,11,0xffe8faff);
        g.drawString(font, status(), x+11,8,active ? (me ? 0xff266553 : input ? 0xff20655f : 0xff234f7e) : HINT,false);
        g.fill(9,22,173,23,0xffa2a6bb);
        g.fill(9,23,173,24,LIGHT);
        g.fill(9,22,25,23,accent);
    }

    private static void grid(GuiGraphics g, int x, int y, int columns, int rows, int color, int shadow) {
        g.fill(x,y,x+18*columns,y+18*rows,LIGHT);
        g.fill(x+1,y+1,x+18*columns-1,y+18*rows-1,PANEL);
        for (int i = 0; i < rows * columns; i++) {
            int a = x + 1 + i % columns * 18, b = y + 1 + i / columns * 18;
            g.fill(a,b,a+16,b+16,color);
            g.fill(a,b,a+16,b+1,shadow);
        }
    }
    private static void drop(GuiGraphics g,int x,int y) {
        int c = 0xff748cae;
        g.fill(x+3,y,x+5,y+2,c);
        g.fill(x+2,y+2,x+6,y+4,c);
        g.fill(x+1,y+4,x+7,y+9,c);
        g.fill(x,y+5,x+8,y+8,c);
        g.fill(x+2,y+9,x+6,y+10,c);
        g.fill(x+1,y+6,x+2,y+8,0xffddecf8);
        g.fill(x+2,y+8,x+4,y+9,0xffddecf8);
    }
    private void port(GuiGraphics g, int mx, int my) {
        int items=0, tanks=0;
        for (int i=0;i<TimePortEntity.SLOTS;i++) if (menu.getSlot(i).hasItem()) items++;
        grid(g,10,37,6,6,SLOT,INSET);
        label(g,tr("items"),10,27,65,TEXT);
        right(g,items+" / 36",118,27,HINT);
        label(g,tr("fluids"),122,27,28,TEXT);
        g.fill(122,37,172,145,LIGHT);
        g.fill(123,38,171,144,PANEL);
        for (int i=0;i<TimePortEntity.TANKS;i++) {
            int y=37+18*i;
            var stack=menu.display(i);
            long amount=stack==null ? 0 : stack.amount();
            g.fill(123,y+1,171,y+17,0xffb8bfd1);
            g.fill(123,y+1,171,y+2,0xff96a0b6);
            g.fill(123,y+1,139,y+17,LIGHT);
            g.fill(123,y+1,138,y+16,0xff71829b);
            g.fill(124,y+2,138,y+16,0xff93a6c0);
            if (stack!=null) {
                var key=stack.what();
                tanks++;
                g.pose().pushPose();
                g.pose().translate(124,y+2,0);
                g.pose().scale(.875f,.875f,1);
                AEKeyRendering.drawInGui(minecraft,g,0,0,key);
                g.pose().popPose();
                String value=amount<1000 ? amount+"mB" : amount/1000+"B";
                label(g,Component.literal(value),170-Math.min(30,font.width(value)),y+4,30,TEXT);
                int fill=Math.clamp(Math.round(28f * amount / TimePortEntity.CAPACITY),1,28);
                g.fill(141,y+13,169,y+15,0xff808ca5);
                g.fill(141,y+13,141+fill,y+15,key instanceof AEFluidKey fluid
                        ? fluid.getFluid()==net.minecraft.world.level.material.Fluids.LAVA ? 0xffd96d30 : 0xff3a79ce
                        : 0xff7652a6);
            } else {
                drop(g,127,y+4);
                g.fill(141,y+13,169,y+15,0xffa0abc1);
            }
            if (inside(mx,my,122,y,50,18)) {
                g.fill(123,y+1,171,y+17,0x55ffffff);
                tips.add(stack==null ? tr("empty") : stack.what().getDisplayName());
                tips.add(tr("tanks",stack==null ? "0 B" : stack.what().formatAmount(amount,AmountFormat.FULL)));
                tips.add(Component.literal(amount+" mB"));
                tips.add(tr(input ? "hint_input" : "hint_output"));
            }
        }
        right(g,tanks+"/6",172,27,HINT);
    }

    private void drawStack(GuiGraphics g, int x, int y, GenericStack stack) {
        var key=stack.what();
        long amount=stack.amount();
        if (amount>0 && key instanceof AEItemKey item && amount<=item.getMaxStackSize()) {
            var normal=item.toStack((int)amount);
            g.renderItem(normal,x,y);
            g.renderItemDecorations(font,normal,x,y);
            return;
        }
        AEKeyRendering.drawInGui(minecraft,g,x,y,key);
        StackSizeRenderer.renderSizeLabel(g,font,x,y,key.formatAmount(amount,AmountFormat.SLOT),false);
    }
    private void pager(GuiGraphics g,int mx,int my,boolean forward) {
        int x=forward ? 109 : 59;
        boolean enabled=forward ? menu.page()<3 : menu.page()>0;
        boolean hover=inside(mx,my,x,124,18,18);
        AeGuiTheme.button(g,x,124,18,18,hover && enabled);
        if (!enabled) g.fill(x+2,126,x+16,140,0xffc0c3d0);
        for(int j=0;j<4;j++) {
            int a=x+(forward ? 7+j : 10-j);
            g.fill(a,129+j,a+1,136-j,enabled ? EDGE : SHADOW);
        }
        if (hover) tips.add(tr(forward ? "next" : "previous"));
    }
    private void assembly(GuiGraphics g,int mx,int my) {
        boolean manual=menu.mode()==0;
        int used=0;
        for (int row=0;row<2;row++) {
            int y=configY(row);
            label(g,tr("config"),8,y+5,18,TEXT);
            label(g,tr("stock"),8,y+23,18,TEXT);
            // Use the native two-row interface grid, skipping one inner column to keep both end caps.
            g.blit(INTERFACE,28,y,7,52,7*18,36);
            g.blit(INTERFACE,28+7*18,y,7+8*18,52,18,36);
            for(int i=0;i<8;i++) {
                int x=28+18*i;
                int slot=8*row+i;
                var item=manual ? menu.sample(slot) : menu.display(slot);
                var stock=menu.stock(slot);
                if (item!=null) {
                    used++;
                    if (manual) {
                        boolean over=inside(mx,my,x,y-10,18,10);
                        (over ? Icon.COG : Icon.COG_DISABLED).getBlitter().dest(x+4,y-10,10,10).blit(g);
                        if (over) tips.add(tr("edit"));
                        drawStack(g,x+1,y+1,item);
                    } else AEKeyRendering.drawInGui(minecraft,g,x+1,y+1,item.what());
                    if (stock!=null) drawStack(g,x+1,y+19,stock);
                    if (menu.held(slot)) {
                        g.pose().pushPose();
                        g.pose().translate(0,0,210);
                        g.fill(x+10,y+1,x+17,y+9,0xff923d38);
                        g.fill(x+12,y+3,x+13,y+7,0xffffffff);
                        g.fill(x+14,y+3,x+15,y+7,0xffffffff);
                        g.pose().popPose();
                    }
                }
                if (inside(mx,my,x,y,18,36)) {
                    boolean config=my<y+18;
                    int sy=config ? y : y+18;
                    g.renderOutline(x,sy,18,18,0xffdaffff);
                    g.fillGradient(net.minecraft.client.renderer.RenderType.guiOverlay(),x+1,sy+1,x+17,sy+17,
                            0x669cd3ff,0x669cd3ff,0);
                    if (item!=null) tips.addAll(AEKeyRendering.getTooltip(item.what()));
                    if (menu.held(slot)) tips.add(tr("held"));
                    if (config) {
                        if (manual && item!=null) tips.add(tr("configured",item.what().formatAmount(item.amount(),AmountFormat.FULL)));
                        tips.add(tr(manual ? "hint_config" : "hint_auto"));
                        if (manual) tips.add(tr("hint_container"));
                    } else if (item!=null) {
                        var available=menu.display(slot);
                        if (manual) tips.add(tr("configured",item.what().formatAmount(item.amount(),AmountFormat.FULL)));
                        if (!menu.online()) tips.add(tr("offline"));
                        else if (available!=null && available.what().equals(item.what()))
                            tips.add(tr("amount",available.what().formatAmount(available.amount(),AmountFormat.FULL)));
                    }
                }
            }
        }
        boolean hover=inside(mx,my,9,121,49,23);
        label(g,tr("mode_"+menu.mode()),10,129,39,hover ? PURPLE : HINT);
        for(int j=0;j<3;j++) g.fill(50+j,130+j,51+j,135-j,hover ? PURPLE : SHADOW);
        if (hover) tips.add(tr("hint_mode"));
        pager(g,mx,my,false);
        pager(g,mx,my,true);
        String page=(menu.page()+1)+" / 4";
        g.drawString(font,page,93-font.width(page)/2,129,TEXT,false);
        right(g,used+"/16",172,129,HINT);
        for(int j=0;j<4;j++) g.fill(80+7*j,139,85+7*j,141,j==menu.page()?PURPLE:INSET);
    }

    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my) {
        tips.clear();
        g.pose().pushPose();
        g.pose().translate(leftPos,topPos,0);
        panel(g,0,0,imageWidth,imageHeight);
        header(g,mx-leftPos,my-topPos);
        if(me) assembly(g,mx-leftPos,my-topPos);
        else port(g,mx-leftPos,my-topPos);
        g.drawString(font,playerInventoryTitle,10,149,TEXT,false);
        AeGuiTheme.inventory(g,menu,0,0);
        g.pose().popPose();
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my) {}
    @Override public void render(GuiGraphics g,int mx,int my,float partial) {
        super.render(g,mx,my,partial);
        if (!tips.isEmpty() && menu.getCarried().isEmpty()) g.renderTooltip(font,tips,Optional.empty(),mx,my);
        else renderTooltip(g,mx,my);
    }
    private boolean send(int action) {
        if (minecraft.gameMode!=null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId,action);
        return true;
    }
    @Override public boolean mouseClicked(double mouseX,double mouseY,int button) {
        double x=mouseX-leftPos,y=mouseY-topPos;
        dragMask=0;
        if (button==0 || button==1) {
            if (!me) {
                if (inside(x,y,statusLeft()-2,4,176-statusLeft(),16)) return send(PortMenu.MODE);
                if (inside(x,y,122,37,50,108)) return send(PortMenu.TANK+(int)((y-37)/18));
            } else {
                if (inside(x,y,9,121,49,23)) return send(PortMenu.MODE);
                if (inside(x,y,59,124,18,18)) return send(PortMenu.PREVIOUS);
                if (inside(x,y,109,124,18,18)) return send(PortMenu.NEXT);
                if (canConfigure()) for (int row=0;row<2;row++) {
                    int slot=row*8+(int)((x-28)/18);
                    if (inside(x,y,28,configY(row)-10,144,10) && menu.sample(slot)!=null) {
                        return send(PortMenu.AMOUNT+slot);
                    }
                    if (inside(x,y,28,configY(row),144,18)) {
                        dragMask=1<<slot;
                        return send((button==1?PortMenu.RIGHT:PortMenu.CONFIG)+slot);
                    }
                }
            }
        }
        return super.mouseClicked(mouseX,mouseY,button);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if (me && dy!=0 && inside(mx-leftPos,my-topPos,0,0,182,145))
            return send(dy>0 ? PortMenu.PREVIOUS : PortMenu.NEXT);
        return super.mouseScrolled(mx,my,dx,dy);
    }

    private static int configY(int row) { return 34+46*row; }
    public boolean canConfigure() { return me && menu.mode()==0; }
    public Rect2i configArea(int slot) {
        return new Rect2i(leftPos+28+slot%8*18,topPos+configY(slot/8),18,18);
    }
    public void ghost(int slot, GenericStack stack) {
        if (!canConfigure()) return;
        PacketDistributor.sendToServer(new PortSampleEdit(menu.containerId,menu.page()*MEAssemblyEntity.PAGE_SIZE+slot,
                stack));
    }

    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy) {
        if (dragMask!=0 && canConfigure() && !menu.getCarried().isEmpty()) {
            for (int i=0;i<MEAssemblyEntity.PAGE_SIZE;i++) {
                if ((dragMask & 1<<i)==0 && configArea(i).contains((int)x,(int)y)) {
                    dragMask |= 1<<i;
                    return send((button==1?PortMenu.SINGLE:PortMenu.CONFIG)+i);
                }
            }
            return true;
        }
        return super.mouseDragged(x,y,button,dx,dy);
    }
    @Override public boolean mouseReleased(double x,double y,int button) {
        if (dragMask!=0) { dragMask=0; return true; }
        return super.mouseReleased(x,y,button);
    }
}
