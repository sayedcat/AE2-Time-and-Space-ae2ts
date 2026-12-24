package org.ae2ts.ae2ts.equipment.travel;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public final class TravelArmorConfigScreen extends Screen {
    private int left,top,panelWidth,panelHeight,rowHeight;
    private int pendingTicks;
    private ItemStack expected=ItemStack.EMPTY;
    private final ModuleButton[] modules=new ModuleButton[7];
    private Button gravityDown,gravityUp;

    public TravelArmorConfigScreen(){super(Component.translatable("gui.ae2ts.travel_armor.title"));}

    @Override protected void init(){
        panelWidth=Math.min(352,width-12);rowHeight=Math.min(25,Math.max(16,(height-87)/7));
        panelHeight=79+7*rowHeight;
        left=(width-panelWidth)/2;top=Math.max(4,(height-panelHeight)/2);
        for(int i=0;i<7;i++){
            final int index=i;
            var item=TravelArmorModules.module(i);
            modules[i]=addRenderableWidget(new ModuleButton(left+43,top+31+i*rowHeight,panelWidth-53,rowHeight-1,
                    item.getDefaultInstance().getHoverName(),i,b->request(index)));
        }
        gravityDown=addRenderableWidget(Button.builder(Component.literal("−"),b->request(TravelArmorModules.GRAVITY_DOWN))
                .bounds(left+panelWidth-52,top+panelHeight-40,20,17).build());
        gravityUp=addRenderableWidget(Button.builder(Component.literal("+"),b->request(TravelArmorModules.GRAVITY_UP))
                .bounds(left+panelWidth-30,top+panelHeight-40,20,17).build());
        addRenderableWidget(Button.builder(Component.literal("×"),b->onClose())
                .bounds(left+panelWidth-23,top+5,17,18).build());
        refresh();
    }

    private ItemStack armor(){return minecraft.player==null?ItemStack.EMPTY:minecraft.player.getItemBySlot(EquipmentSlot.CHEST);}
    private void request(int action){
        if(pendingTicks>0||!TravelArmorClient.wearingArmor())return;
        expected=armor().copy();pendingTicks=40;refresh();
        PacketDistributor.sendToServer(new TravelArmorNetwork.Install(action,expected));
    }
    private void refresh(){
        if(minecraft.player==null)return;var armor=armor();
        for(int i=0;i<7;i++)if(modules[i]!=null)modules[i].active=pendingTicks==0
                &&!TravelArmorModules.installed(armor,i)&&TravelArmorModules.hasItem(minecraft.player,i);
        if(gravityDown!=null)gravityDown.active=pendingTicks==0&&TravelArmorModules.hasProbe(armor)&&TravelArmorModules.gravity(armor)>1;
        if(gravityUp!=null)gravityUp.active=pendingTicks==0&&TravelArmorModules.hasProbe(armor)&&TravelArmorModules.gravity(armor)<20;
    }

    private static void bevel(GuiGraphics g,int x,int y,int w,int h,int fill){
        g.fill(x,y,x+w,y+h,0xff55566d);g.fill(x+1,y+1,x+w-1,y+h-1,fill);
        g.fill(x+1,y+1,x+w-1,y+2,0xfff2f4ff);g.fill(x+1,y+1,x+2,y+h-1,0xfff2f4ff);
        g.fill(x+2,y+h-2,x+w-1,y+h-1,0xff85879f);g.fill(x+w-2,y+2,x+w-1,y+h-1,0xff85879f);
    }

    @Override public void renderBackground(GuiGraphics g,int mx,int my,float dt){
        super.renderBackground(g,mx,my,dt);
        bevel(g,left,top,panelWidth,panelHeight,0xffc8c9d3);
        g.drawString(font,title,left+10,top+11,0xff37374c,false);
        // AAE-like equipment sidebar: this item currently supplies only a chestplate.
        bevel(g,left+9,top+31,27,27,0xff9c9eaf);
        if(minecraft.player!=null)g.renderItem(minecraft.player.getItemBySlot(EquipmentSlot.CHEST),left+14,top+36);
        g.fill(left+12,top+55,left+33,top+57,0xff77c9ed);
        bevel(g,left+40,top+28,panelWidth-48,5+7*rowHeight,0xff9092a8);
        var armor=armor();
        var gravity=Component.translatable("gui.ae2ts.travel_armor.gravity",TravelArmorModules.hasProbe(armor)?TravelArmorModules.gravity(armor):"—");
        g.drawString(font,gravity,left+12,top+panelHeight-35,0xff41485d,false);
        int tier=TravelArmorModules.tier(armor);
        var speed=tier==5?Component.translatable("gui.ae2ts.travel_armor.ftl_speed",TravelFtlClient.speed().toString())
                :Component.translatable("gui.ae2ts.travel_armor.speed",TravelArmorModules.groundMultiplier(tier),(int)TravelArmorModules.flightSpeed(tier));
        g.drawString(font,net.minecraft.locale.Language.getInstance().getVisualOrder(font.substrByWidth(speed,panelWidth-24)),left+12,top+panelHeight-16,0xff485773,false);
    }

    @Override public void render(GuiGraphics g,int mx,int my,float dt){
        super.render(g,mx,my,dt);
        if(mx>=left+9&&mx<left+36&&my>=top+31&&my<top+58)
            g.renderTooltip(font,TravelArmorRegistration.CHESTPLATE.toStack(),mx,my);
    }

    @Override public void tick(){
        if(!TravelArmorClient.wearingArmor()){onClose();return;}
        if(pendingTicks>0){pendingTicks--;if(!ItemStack.matches(armor(),expected))pendingTicks=0;}
        refresh();
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public boolean keyPressed(int key,int scan,int modifiers){
        var input=InputConstants.getKey(key,scan);
        if(TravelArmorClient.OPEN_CONFIG.matches(key,scan)||minecraft.options.keyInventory.isActiveAndMatches(input)){
            onClose();return true;
        }
        return super.keyPressed(key,scan,modifiers);
    }

    private final class ModuleButton extends Button {
        private final int index;
        ModuleButton(int x,int y,int w,int h,Component name,int index,OnPress press){
            super(x,y,w,h,name,press,DEFAULT_NARRATION);this.index=index;
            setTooltip(Tooltip.create(Component.translatable(index==TravelArmorModules.PROBE
                    ?"gui.ae2ts.travel_armor.probe_hint":"gui.ae2ts.travel_armor.install_hint")));
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
            int x=getX(),y=getY();boolean chosen=TravelArmorModules.installed(armor(),index);
            bevel(g,x,y,width,height,chosen?0xffbbcfe0:isHoveredOrFocused()?0xffc6cadb:0xffb0b1c4);
            g.renderItem(TravelArmorModules.module(index).getDefaultInstance(),x+4,y+(height-16)/2);
            g.drawString(font,net.minecraft.locale.Language.getInstance().getVisualOrder(font.substrByWidth(getMessage(),width-83)),x+25,y+(height-8)/2,0xff353b54,false);
            var status=Component.translatable("gui.ae2ts.travel_armor."+(chosen?"installed":active?"install":"missing"));
            g.drawString(font,status,x+width-52,y+(height-8)/2,chosen?0xff23768d:active?0xff414b66:0xff777b8d,false);
        }
    }
}
