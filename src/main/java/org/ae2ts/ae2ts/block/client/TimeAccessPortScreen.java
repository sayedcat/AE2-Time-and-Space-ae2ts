package org.ae2ts.ae2ts.block.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.*;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class TimeAccessPortScreen extends AbstractContainerScreen<TimeAccessPortMenu> {
    private boolean coreInfoOpen;
    public boolean coreInfoOpen(){return coreInfoOpen;}
    private static final String PREFIX = "gui.ae2ts.time_port.";
    private static final int EDGE=0xFF413F54, PANEL=0xFF9A9FB4, WELL=0xFF696D88;
    public TimeAccessPortScreen(TimeAccessPortMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = TimeAccessPortMenu.WIDTH; imageHeight = TimeAccessPortMenu.HEIGHT;
    }
    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) {
        event.register(AccessPortRegistration.MENU.get(), TimeAccessPortScreen::new);
    }
    private Component tr(String name) { return Component.translatable(PREFIX + name); }
    private void box(GuiGraphics g,int x,int y,int w,int h,int color) {
        g.fill(leftPos+x,topPos+y,leftPos+x+w,topPos+y+h,color);
    }
    private void text(GuiGraphics g,Component value,int x,int y,int color,float scale,int maxWidth) {
        g.pose().pushPose(); g.pose().translate(leftPos+x,topPos+y,0); g.pose().scale(scale,scale,1);
        g.drawString(font,font.substrByWidth(value,(int)(maxWidth/scale)).getString(),0,0,color,false); g.pose().popPose();
    }
    private void label(GuiGraphics g,String key,int x,int y,int color,float scale,int maxWidth) {
        text(g,tr(key),x,y,color,scale,maxWidth);
    }
    private ItemStack selectedCore() { return TimeCoreAssembly.CORES.get(menu.selectedCore()).item().get().getDefaultInstance(); }
    private void button(GuiGraphics g,int x,int y,int w,int h,Component text,int mx,int my) {
        org.ae2ts.ae2ts.client.AeGuiTheme.button(g,leftPos+x,topPos+y,w,h,inside(mx,my,x,y,w,h));
        text(g,text,x+(w-(int)(font.width(text)*.7F))/2,y+(h-6)/2,0x413F54,.7F,w-4);
    }
    @Override protected void renderBg(GuiGraphics g,float delta,int mx,int my) {
        org.ae2ts.ae2ts.client.AeGuiTheme.panel(g,leftPos,topPos,imageWidth,imageHeight);
        g.renderItem(AccessPortRegistration.TIME_CUBE.item().get().getDefaultInstance(),leftPos+8,topPos+9);
        text(g,title,30,8,0x413F54,1,132);
        
        text(g,tr("embedded_hint"),30,21,0x413F54,.65F,150);
        label(g,"controller",164,10,0x413F54,.65F,24);
        box(g,7,32,180,16,WELL);box(g,7,32,180,1,0xFFA5A2CF);
        label(g,"overview",17,36,0xB8E4ED,.85F,160);
        box(g,7,48,180,16,WELL);box(g,12,54,3,3,menu.cubeFormed()?0xFF8FC7B8:menu.shellBuilt()?0xFFE0C77A:0xFFC29AAA);
        text(g,tr(!menu.modulesLocked()?"powered_off":menu.cubeFormed()?"complete":menu.shellBuilt()?"partial":"waiting"),20,52,0xDCE7F3,.85F,160);
        box(g,7,64,180,71,PANEL);
        text(g,menu.recognizedCore()<0?tr("unidentified"):TimeCoreAssembly.CORES.get(menu.recognizedCore()).item().get().getDefaultInstance().getHoverName(),12,72,0x413F54,.75F,96);
        button(g,113,70,67,12,tr("core_info"),mx,my);
        String[] moduleNames={"memory","parallel","instant","entropy"};
        for(int i=0;i<4;i++)label(g,"embedded_"+moduleNames[i],12+i*43,114,0x413F54,.7F,40);
        button(g,115,123,65,10,tr("dismantle_shell"),mx,my);
        button(g,12,123,90,10,tr(menu.modulesLocked()?"power_off":"power_on"),mx,my);
        // Inventory and upper display share the same outer shell and aligned inner edges.
        box(g,7,135,180,1,0xFF85869C);box(g,7,136,180,1,0xFFEEEFF7);
        text(g,playerInventoryTitle,9,141,0x413F54,.85F,175);
        for(var slot:menu.slots) {
            org.ae2ts.ae2ts.client.AeGuiTheme.slot(g,leftPos+slot.x,topPos+slot.y);
        }
        org.ae2ts.ae2ts.client.AeGuiTheme.inventory(g,menu,leftPos,topPos);
    }
    private void overview(GuiGraphics g,int mx,int my) {
        box(g,82,64,1,71,0xFFA6A7B8);
        label(g,"core_identification",12,68,0x413F54,.75F,36);
        button(g,48,66,32,11,tr("dismantle_shell"),mx,my);
        box(g,8,79,74,43,WELL);box(g,32,84,26,26,0xFF555B7D);box(g,33,85,24,24,0xFF0E1324);
        g.renderItem(selectedCore(),leftPos+37,topPos+89);
        button(g,12,88,14,17,Component.literal("<"),mx,my);
        button(g,64,88,14,17,Component.literal(">"),mx,my);
        text(g,selectedCore().getHoverName(),10,113,0xC4D5E5,.65F,70);
        button(g,10,123,69,11,tr("build_core"),mx,my);
        String[] names={"core_type","memory","parallel"};
        for(int i=0;i<names.length;i++) {
            int y=76+i*19;
            label(g,names[i],88,y,0x413F54,.75F,43);
            if(i==0 && menu.recognizedCore()>=0) text(g,TimeCoreAssembly.CORES.get(menu.recognizedCore()).item().get().getDefaultInstance().getHoverName(),136,y,0x413F54,.6F,46);
            else if(i>0 && menu.capacityAvailable()) text(g,menu.euler()?Component.literal("9.2E"):i==1
                    ? Component.translatable(PREFIX+"memory_value",menu.memoryCapacityBytes()/TimeCubeCapacity.BYTES_PER_GIB)
                    : Component.literal(Long.toString(menu.parallelism())),140,y,0x413F54,.75F,43);
            else label(g,i==0?"unidentified":"unconfigured",140,y,0x413F54,.75F,43);
            if(i<2)box(g,88,y+13,92,1,0xFFCBCCD8);
        }
    }
    private void coreInformation(GuiGraphics g,int mx,int my) {
        org.ae2ts.ae2ts.client.AeGuiTheme.panel(g,leftPos+7,topPos+32,180,103);
        label(g,"core_info",12,37,0x413F54,.85F,120);
        button(g,170,35,12,11,Component.literal("×"),mx,my);
        box(g,85,51,1,77,0xFF878FA5);
        for(int i=0;i<4;i++){
            int x=13+(i%2)*32,y=51+(i/2)*25;
            org.ae2ts.ae2ts.client.AeGuiTheme.slot(g,leftPos+x,topPos+y);
            if(menu.selectedCore()==i)box(g,x-2,y-2,20,20,0xFF8DE0ED);
            g.renderItem(TimeCoreAssembly.CORES.get(i).item().get().getDefaultInstance(),leftPos+x,topPos+y);
        }
        text(g,selectedCore().getHoverName(),11,102,0x413F54,.60F,72);
        button(g,11,113,69,13,tr(menu.modulesLocked()?"core_locked":"place_core"),mx,my);
        var preview=new TimeCubeCapacity.Snapshot(menu.selectedCore(),menu.memoryUnits(),menu.parallelUnits(),true);
        label(g,"memory",91,53,0x413F54,.8F,85);
        text(g,Component.literal(preview.euler()?"9.2E":(preview.memoryBytes()/TimeCubeCapacity.BYTES_PER_GIB)+" GiB"),91,65,0x413F54,.85F,87);
        label(g,"parallel",91,80,0x413F54,.8F,85);
        text(g,Component.literal(org.ae2ts.ae2ts.spatial.SpatialScreens.parallelLabel(preview.parallelism())),91,92,0x413F54,.85F,87);
        label(g,"core_preview",91,108,0x413F54,.6F,88);
        if(menu.buildResult()>0)label(g,"build_result_"+menu.buildResult(),11,128,0x413F54,.55F,170);
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my) { }
    @Override public void render(GuiGraphics g,int mx,int my,float delta) {
        super.render(g,mx,my,delta);
        if(menu.modulesLocked())for(int i=0;i<4;i++){
            int x=leftPos+12+i*43,y=topPos+94;
            g.pose().pushPose();g.pose().translate(0,0,400);
            g.fill(x,y,x+16,y+16,0x99201010);
            for(int j=0;j<12;j++){g.fill(x+2+j,y+2+j,x+4+j,y+4+j,0xFFFF3838);g.fill(x+14-j,y+2+j,x+16-j,y+4+j,0xFFFF3838);}
            g.pose().popPose();
        }
        if(coreInfoOpen){
            g.pose().pushPose();g.pose().translate(0,0,500);coreInformation(g,mx,my);
            for(int i=0;i<4;i++)if(inside(mx,my,13+(i%2)*32,51+(i/2)*25,16,16))g.renderTooltip(font,TimeCoreAssembly.CORES.get(i).item().get().getDefaultInstance(),mx,my);
            g.pose().popPose();return;
        }
        renderTooltip(g,mx,my);
        if(menu.modulesLocked()&&inside(mx,my,10,92,150,22))g.renderTooltip(font,tr("modules_locked"),mx,my);
        if(inside(mx,my,115,123,65,10))g.renderTooltip(font,tr("dismantle_tooltip"),mx,my);
    }
    private void capacityTooltip(GuiGraphics g,boolean memory,int mx,int my) {
        var lines=new java.util.ArrayList<Component>();
        lines.add(tr("unit_region"));
        if(menu.capacityAvailable() && menu.euler()) {
            lines.add(Component.translatable(PREFIX+(memory?"euler_memory":"euler_parallel"),Long.toString(Long.MAX_VALUE)));
            lines.add(tr("euler_orders"));
        } else if(menu.capacityAvailable()) lines.add(memory
                ? Component.translatable(PREFIX+"memory_calculation",menu.memoryUnits(),menu.coreMultiplier(),
                        menu.memoryCapacityBytes()/TimeCubeCapacity.BYTES_PER_GIB)
                : Component.translatable(PREFIX+"parallel_calculation",menu.parallelUnits(),menu.coreMultiplier(),menu.parallelism()));
        else lines.add(tr("capacity_unavailable"));
        g.renderTooltip(font,lines,java.util.Optional.empty(),mx,my);
    }
    private boolean inside(double mx,double my,int x,int y,int w,int h) {
        return mx>=leftPos+x&&mx<leftPos+x+w&&my>=topPos+y&&my<topPos+y+h;
    }
    @Override public boolean mouseClicked(double mx,double my,int button) {
        if(coreInfoOpen){
            if(button==0){
                if(inside(mx,my,170,35,12,11)){coreInfoOpen=false;return true;}
                for(int i=0;i<4;i++)if(inside(mx,my,13+(i%2)*32,51+(i/2)*25,16,16)){minecraft.gameMode.handleInventoryButtonClick(menu.containerId,20+i);clickSound();return true;}
                if(inside(mx,my,11,113,69,13)&&!menu.modulesLocked()){minecraft.gameMode.handleInventoryButtonClick(menu.containerId,24);clickSound();}
            }
            return true;
        }
        if(button==0&&inside(mx,my,113,70,67,12)){coreInfoOpen=true;clickSound();return true;}
        if(button==0&&inside(mx,my,12,123,90,10)){minecraft.gameMode.handleInventoryButtonClick(menu.containerId,10);clickSound();return true;}
        if(button==0&&inside(mx,my,115,123,65,10)){
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,3);clickSound();return true;
        }
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){return coreInfoOpen||super.mouseDragged(x,y,button,dx,dy);}
    @Override public boolean mouseReleased(double x,double y,int button){return coreInfoOpen||super.mouseReleased(x,y,button);}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){return coreInfoOpen||super.mouseScrolled(x,y,horizontal,vertical);}
    @Override public boolean keyPressed(int key,int scan,int modifiers){
        if(coreInfoOpen&&key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE){coreInfoOpen=false;return true;}
        if(coreInfoOpen)return true;
        return super.keyPressed(key,scan,modifiers);
    }
    private void clickSound() { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK,1)); }
}
