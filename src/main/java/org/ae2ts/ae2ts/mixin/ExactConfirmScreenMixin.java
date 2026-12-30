package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.core.localization.GuiText;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.ae2ts.ae2ts.crafting.amount.ExactPlanSummary;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CraftConfirmScreen.class, remap = false)
public abstract class ExactConfirmScreenMixin extends AEBaseScreen<CraftConfirmMenu> {
    @Unique private boolean ae2ts$timeLayout;
    @Unique private boolean ae2ts$wideLayout;
    @Unique private ScreenStyle ae2ts$nativeStyle;
    @Unique private final org.ae2ts.ae2ts.crafting.amount.ChronologyView ae2ts$chronology=new org.ae2ts.ae2ts.crafting.amount.ChronologyView();
    @ModifyVariable(method="<init>",at=@At("HEAD"),argsOnly=true)
    private static ScreenStyle ae2ts$ownStyle(ScreenStyle original) {
        // AE's resource deserializers are not round-trip serializers. Use a
        // reflective copy while retaining Minecraft's component codec.
        var copier=new com.google.gson.GsonBuilder().registerTypeHierarchyAdapter(Component.class,
                ScreenStyle.GSON.getAdapter(Component.class)).create();
        return copier.fromJson(copier.toJson(original),ScreenStyle.class);
    }
    @Override protected void init() {
        // Third-party confirmation subclasses own their height and widget layout.
        // Only restore our own dimensions after a screen actually used chronology.
        boolean time=org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin.active(menu);
        if(!time&&!ae2ts$timeLayout){super.init();return;}
        if(ae2ts$nativeStyle==null)ae2ts$nativeStyle=ae2ts$ownStyle(style);
        ae2ts$timeLayout=org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin.active(menu);
        ae2ts$wideLayout=ae2ts$timeLayout;
        boolean patterns=ae2ts$timeLayout&&org.ae2ts.ae2ts.crafting.amount.PlanningPatternClient.open((CraftConfirmScreen)(Object)this);
        var layout=org.ae2ts.ae2ts.crafting.amount.ChronologyLayout.fit(width,height);
        imageWidth=ae2ts$timeLayout?layout.width():ae2ts$nativeStyle.getBackground().getSrcWidth();
        imageHeight=ae2ts$timeLayout?layout.height():ae2ts$nativeStyle.getBackground().getSrcHeight();
        // Reinitialization only moves AE widgets; it does not apply their sizes
        // again. Restore original anchors and actual sizes after a native fallback.
        for(var id:java.util.List.of("scrollbar","selectCpu","start","cancel")){
            var original=ae2ts$nativeStyle.getWidget(id);var widget=style.getWidget(id);
            ae2ts$restorePosition(widget,original);widget.setWidth(original.getWidth());widget.setHeight(original.getHeight());
        }
        var status=style.getText().get("cpu_status").getPosition();
        ae2ts$restorePosition(status,ae2ts$nativeStyle.getText().get("cpu_status").getPosition());
        if(ae2ts$timeLayout){
            var scroll=style.getWidget("scrollbar");scroll.setLeft(imageWidth-10);scroll.setTop(layout.gridY());scroll.setHeight(layout.rows()*layout.cellHeight());
            var cpu=style.getWidget("selectCpu");cpu.setLeft(62);cpu.setTop(imageHeight-67);cpu.setWidth(Math.min(142,imageWidth-100));cpu.setHeight(25);
            var startStyle=style.getWidget("start");startStyle.setLeft(imageWidth-96);startStyle.setTop(imageHeight-31);startStyle.setWidth(82);startStyle.setHeight(25);
            var cancelStyle=style.getWidget("cancel");cancelStyle.setLeft(12);cancelStyle.setTop(imageHeight-31);cancelStyle.setWidth(40);cancelStyle.setHeight(25);
            status.setLeft(imageWidth/2);status.setTop(imageHeight-20);
        }
        super.init();
        var cpuStyle=style.getWidget("selectCpu");selectCPU.setWidth(cpuStyle.getWidth());selectCPU.setHeight(cpuStyle.getHeight());
        var startStyle=style.getWidget("start");start.setWidth(startStyle.getWidth());start.setHeight(startStyle.getHeight());
        if(!ae2ts$timeLayout)start.setMessage(GuiText.Start.text());
        var cancelStyle=style.getWidget("cancel");
        for(var child:children())if(child instanceof Button b&&b.getMessage().equals(GuiText.Cancel.text())){b.setWidth(cancelStyle.getWidth());b.setHeight(cancelStyle.getHeight());}
        scrollbar.setHeight(style.getWidget("scrollbar").getHeight());
        setTextHidden(TEXT_ID_DIALOG_TITLE,ae2ts$timeLayout);setTextHidden("cpu_status",ae2ts$timeLayout);
    }
    @Unique private static void ae2ts$restorePosition(appeng.client.gui.style.Position target,appeng.client.gui.style.Position original){
        target.setLeft(original.getLeft());target.setTop(original.getTop());target.setRight(original.getRight());target.setBottom(original.getBottom());
    }
    @Override public void drawBG(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int mx,int my,float partial) {
        if(org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin.active(menu)) {
            ae2ts$chronology.background(graphics,x,y,new org.ae2ts.ae2ts.crafting.amount.ChronologyLayout(imageWidth,imageHeight));
        }
        else super.drawBG(graphics,x,y,mx,my,partial);
    }
    @Shadow @Final private Button start;
    @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method="start")
    private void ae2ts$submitDisplayedExactPlan(com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        if (menu.getPlan() instanceof ExactPlanSummary) {
            if (start.active) menu.startJob();
        } else original.call();
    }
    @Shadow @Final private Button selectCPU;
    @Shadow @Final private appeng.client.gui.widgets.Scrollbar scrollbar;
    @Shadow @Final private appeng.client.gui.me.crafting.CraftConfirmTableRenderer table;
    protected ExactConfirmScreenMixin(CraftConfirmMenu menu, Inventory inv, Component title, ScreenStyle style) {
        super(menu,inv,title,style);
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        var self=(CraftConfirmScreen)(Object)this;
        if(button==0&&ae2ts$hasCycles()&&!org.ae2ts.ae2ts.crafting.amount.PlanningPatternClient.open(self)){
            int bx=getGuiLeft()+imageWidth-(ae2ts$timeLayout?158:134),by=getGuiTop()+imageHeight-(ae2ts$timeLayout?31:25);
            if(x>=bx&&x<bx+56&&y>=by&&y<by+(ae2ts$timeLayout?25:20)){
                switchToScreen(new org.ae2ts.ae2ts.crafting.amount.CycleGraphScreen(self,org.ae2ts.ae2ts.crafting.amount.PlanRelationships.graph(menu.getPlan())));return true;
            }
        }
        if(org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin.active(menu)) {
            if(org.ae2ts.ae2ts.crafting.amount.PlanningPatternClient.click(self,x,y,button))return true;
            if(org.ae2ts.ae2ts.crafting.amount.PlanningPatternClient.open(self))return true;
            var entry=ae2ts$chronology.at(self,x,y,scrollbar.getCurrentScroll());
            if(button==0&&entry!=null){ae2ts$chronology.select(entry.getWhat());org.ae2ts.ae2ts.crafting.amount.PlanningPatternClient.select(self,entry.getWhat());return true;}
        }
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
        if(org.ae2ts.ae2ts.crafting.amount.PlanningPatternClient.scroll((CraftConfirmScreen)(Object)this,x,y,dy))return true;
        if(org.ae2ts.ae2ts.crafting.amount.PlanningPatternClient.open((CraftConfirmScreen)(Object)this))return true;
        return super.mouseScrolled(x,y,dx,dy);
    }
    @Inject(method="keyPressed",at=@At("HEAD"),cancellable=true)
    private void ae2ts$patternKeyboard(int key,int scan,int modifiers,org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir){
        var self=(CraftConfirmScreen)(Object)this;
        if(org.ae2ts.ae2ts.crafting.amount.PlanningPatternClient.open(self)){
            if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE)org.ae2ts.ae2ts.crafting.amount.PlanningPatternClient.select(self,null);
            cir.setReturnValue(true);
        }
    }
    @Override public java.util.List<net.minecraft.client.renderer.Rect2i> getExclusionZones() {
        var zones=new java.util.ArrayList<>(super.getExclusionZones());
        var self=(CraftConfirmScreen)(Object)this;
        if(org.ae2ts.ae2ts.crafting.amount.PlanningPatternClient.open(self))zones.add(org.ae2ts.ae2ts.crafting.amount.PlanningPatternClient.layout(self).bounds());
        return zones;
    }
    @Override public void render(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float partial) {
        super.render(g,mx,my,partial);
        if(ae2ts$hasCycles()&&!org.ae2ts.ae2ts.crafting.amount.PlanningPatternClient.open((CraftConfirmScreen)(Object)this)){
            int x=getGuiLeft()+imageWidth-(ae2ts$timeLayout?158:134),y=getGuiTop()+imageHeight-(ae2ts$timeLayout?31:25),h=ae2ts$timeLayout?25:20;
            org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin.button(g,x,y,56,h,mx>=x&&mx<x+56&&my>=y&&my<y+h);
            org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin.center(g,Component.translatable("gui.ae2ts.cycles.open"),x+3,y+(h-8)/2,50,org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin.INK,.85f);
        }
        org.ae2ts.ae2ts.crafting.amount.PlanningPatternClient.render((CraftConfirmScreen)(Object)this,g,mx,my);
    }
    @Unique private boolean ae2ts$hasCycles(){return menu.getPlan() instanceof ExactPlanSummary exact&&exact.timePlanning();}
    @Inject(method="drawFG",at=@At("HEAD"),cancellable=true)
    private void ae2ts$chronologyForeground(net.minecraft.client.gui.GuiGraphics g,int x,int y,int mx,int my,CallbackInfo ci){
        if(!org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin.active(menu))return;
        ae2ts$chronology.render((CraftConfirmScreen)(Object)this,g,mx,my,scrollbar.getCurrentScroll());ci.cancel();
    }
    @Inject(method="getStackUnderMouse",at=@At("HEAD"),cancellable=true)
    private void ae2ts$chronologyHover(double x,double y,org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<appeng.client.gui.StackWithBounds> cir){
        if(org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin.active(menu))cir.setReturnValue(org.ae2ts.ae2ts.crafting.amount.PlanningPatternClient.open((CraftConfirmScreen)(Object)this)?null:ae2ts$chronology.hovered((CraftConfirmScreen)(Object)this,x,y,scrollbar.getCurrentScroll()));
    }
    @Inject(method = "updateBeforeRender", at = @At("HEAD"), cancellable = true)
    private void updateExact(CallbackInfo ci) {
        if(ae2ts$timeLayout!=org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin.active(menu))init(minecraft,width,height);
        if (!(menu.getPlan() instanceof ExactPlanSummary exact)) return;
        ci.cancel();
        // Preserve AE's general widget update, but avoid formatting the exact quantities as longs.
        super.updateBeforeRender();
        var error = menu.submitError.result();
        if (error != null && error.errorCode() != null) {
            switchToScreen(new appeng.client.gui.me.crafting.CraftErrorScreen(
                    (CraftConfirmScreen)(Object)this, error.errorCode(), error.errorDetail()));
            return;
        }
        boolean fits = exact.instantCompletion() || !menu.hasNoCPU() && (menu.getCpuAvailableBytes() == 0
                || org.ae2ts.ae2ts.crafting.amount.InfiniteOrderSupport.fits(menu.getCpuAvailableBytes(),exact.exactBytes()));
        start.active = !exact.isSimulation() && fits;
        selectCPU.active = !exact.isSimulation() && !exact.instantCompletion();
        selectCPU.setMessage(menu.hasNoCPU() ? GuiText.NoCraftingCPUs.text()
                : GuiText.SelectedCraftingCPU.text(menu.cpuName == null ? GuiText.Automatic.text() : menu.cpuName));
        if(ae2ts$timeLayout){selectCPU.setMessage(menu.hasNoCPU()?GuiText.NoCraftingCPUs.text():menu.cpuName==null?GuiText.Automatic.text():menu.cpuName);start.setMessage(Component.translatable("gui.ae2ts.chronology.start"));}
        var title = exact.timePlanning()?Component.translatable("gui.ae2ts.time_planning",exact.exactBytes().display())
                :GuiText.CraftingPlan.text(GuiText.BytesUsed.text(exact.exactBytes().display()));
        setTextContent(TEXT_ID_DIALOG_TITLE, font.width(title) > imageWidth-28
                ? Component.literal(font.plainSubstrByWidth(title.getString(),imageWidth-38)+"…") : title);
        setTextContent("cpu_status", exact.instantCompletion() ? Component.empty() : !fits ? Component.translatable("gui.ae2ts.order.capacity_short")
                : exact.isSimulation() ? GuiText.PartialPlan.text()
                : menu.getCpuAvailableBytes() > 0 ? GuiText.ConfirmCraftCpuStatus.text(menu.getCpuAvailableBytes(),menu.getCpuCoProcessors())
                : Component.empty());
        int rows=ae2ts$timeLayout?new org.ae2ts.ae2ts.crafting.amount.ChronologyLayout(imageWidth,imageHeight).rows():5;
        scrollbar.setRange(0,Math.max(0,(exact.getEntries().size()+2)/3-rows),1);
    }
    @Inject(method="updateBeforeRender",at=@At("TAIL"))
    private void ae2ts$pendingTitle(CallbackInfo ci) {
        int state=((org.ae2ts.ae2ts.crafting.amount.TimePlanningMenu)menu).ae2ts$planningState();
        if(state==org.ae2ts.ae2ts.crafting.amount.TimePlanningMenu.NATIVE_INSTANT
                &&menu.getPlan()!=null&&!menu.getPlan().isSimulation()&&menu.submitError.result()==null){
            start.active=true;
            selectCPU.active=false;
            setTextContent("cpu_status",Component.empty());
        }
        if(menu.getPlan()==null&&state>0)setTextContent(TEXT_ID_DIALOG_TITLE,
                Component.translatable("gui.ae2ts.time_planning."+(state==1?"reading":state==3?"compatibility":"calculating")));
    }
    @Inject(method = "drawFG", at = @At("TAIL"))
    private void exactPlanTooltip(net.minecraft.client.gui.GuiGraphics graphics,int offsetX,int offsetY,int mx,int my,CallbackInfo ci) {
        if(ae2ts$timeLayout)return;
        if (!(menu.getPlan() instanceof ExactPlanSummary exact)) return;
        int localX = mx - getGuiLeft(), localY = my - getGuiTop();
        int statusY=ae2ts$wideLayout?183:160;
        if (localX >= 0 && localX <= imageWidth-8 && (localY >= 0 && localY <= 18 || localY >= statusY && localY <= statusY+16)) {
            drawTooltipWithHeader(graphics,localX,localY,java.util.List.of(
                    Component.translatable("gui.ae2ts.order.requested",exact.expression()),
                    Component.translatable("gui.ae2ts.order.required_bytes",exact.exactBytes().display())));
        }
    }
}
