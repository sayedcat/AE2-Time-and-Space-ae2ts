package org.ae2ts.ae2ts.spatial;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class SpatialScreens {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event){event.register(SpatialRegistration.PATTERNS.get(),Patterns::new);event.register(SpatialRegistration.PORT.get(),Port::new);}
    public static String parallelLabel(long value){
        String[] units={"","K","M","G","T","P","E"};
        double scaled=value;int unit=0;
        while(scaled>=1000&&unit<units.length-1){scaled/=1000;unit++;}
        return String.format(java.util.Locale.ROOT,"%.1f%s",scaled,units[unit]);
    }
    private static void panel(GuiGraphics g,int x,int y,int w,int h){
        org.ae2ts.ae2ts.client.AeGuiTheme.panel(g,x,y,w,h);
    }
    private static void slot(GuiGraphics g,int x,int y){org.ae2ts.ae2ts.client.AeGuiTheme.slot(g,x,y);}
    public static final class Patterns extends AbstractContainerScreen<SpatialPatternMenu>{
        private net.minecraft.client.gui.components.EditBox search;
        private boolean hideEmpty,help,dragging;
        private int pendingSearch=-1,requestedRow=-1;
        public Patterns(SpatialPatternMenu menu,Inventory inv,Component title){super(menu,inv,title);imageWidth=195;imageHeight=201;inventoryLabelY=105;titleLabelX=7;inventoryLabelX=7;}
        @Override protected void init(){String previous=search==null?"":search.getValue();super.init();
            search=new net.minecraft.client.gui.components.EditBox(font,leftPos+9,topPos+19,61,9,Component.translatable("gui.ae2ts.spatial.search"));
            search.setMaxLength(128);search.setBordered(false);search.setTextColor(0xfff2f2f5);search.setHint(Component.translatable("gui.ae2ts.spatial.search"));
            search.setValue(previous);
            search.setResponder(text->pendingSearch=3);addRenderableWidget(search);
            tool(0,appeng.client.gui.Icon.HELP,"help",()->help=!help);
            tool(1,appeng.client.gui.Icon.CLEAR,"clear_search",()->{search.setValue("");hideEmpty=false;sendView();});
            tool(2,appeng.client.gui.Icon.PATTERN_ACCESS_SHOW,"hide_empty",()->{hideEmpty=!hideEmpty;sendView();});
        }
        private void tool(int row,appeng.client.gui.Icon icon,String tip,Runnable action){
            var button=new appeng.client.gui.widgets.IconButton(b->action.run()){
                @Override protected appeng.client.gui.Icon getIcon(){return row==2&&hideEmpty?appeng.client.gui.Icon.PATTERN_ACCESS_HIDE:icon;}
            };
            button.setPosition(leftPos-18,topPos+3+row*22);
            button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.ae2ts.spatial."+tip)));addRenderableWidget(button);
        }
        private void sendView(){
            pendingSearch=-1;requestedRow=0;String query=search.getValue().strip().toLowerCase(java.util.Locale.ROOT);
            // Item names are localized by the client; the server still selects actual pattern slots.
            var registry=net.minecraft.core.registries.BuiltInRegistries.ITEM;
            var matches=query.isEmpty()?java.util.List.<net.minecraft.resources.ResourceLocation>of():registry.stream()
                .filter(item->item.getName(item.getDefaultInstance()).getString().toLowerCase(java.util.Locale.ROOT).contains(query))
                .map(registry::getKey).limit(8192).toList();
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new SpatialPatternNetwork.View(menu.containerId,search.getValue(),hideEmpty,matches));
        }
        @Override protected void containerTick(){super.containerTick();if(pendingSearch>=0&&--pendingSearch<=0)sendView();}
        private void row(int target){target=Math.clamp(target,0,menu.maxRow());if(target==requestedRow)return;requestedRow=target;minecraft.gameMode.handleInventoryButtonClick(menu.containerId,1000+target);}
        private void drag(double y){row((int)Math.round(Math.clamp((y-topPos-31-7)/58,0,1)*menu.maxRow()));}
        @Override public boolean mouseClicked(double x,double y,int button){
            if(button==0&&x>=leftPos+175&&x<leftPos+187&&y>=topPos+31&&y<topPos+103){dragging=true;drag(y);return true;}
            return super.mouseClicked(x,y,button);
        }
        @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(dragging&&button==0){drag(y);return true;}return super.mouseDragged(x,y,button,dx,dy);}
        @Override public boolean mouseReleased(double x,double y,int button){dragging=false;return super.mouseReleased(x,y,button);}
        @Override public boolean mouseScrolled(double x,double y,double dx,double dy){if(x>=leftPos&&x<leftPos+195&&y>=topPos+29&&y<topPos+105){row((requestedRow<0?menu.page():requestedRow)+(dy>0?-1:1));return true;}return super.mouseScrolled(x,y,dx,dy);}
        @Override public boolean keyPressed(int key,int scan,int mods){if(search.isFocused()&&key!=256)return search.keyPressed(key,scan,mods)||search.canConsumeInput();return super.keyPressed(key,scan,mods);}
        @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
            g.blit(net.minecraft.resources.ResourceLocation.parse("ae2ts:textures/gui/spatial_patterns.png"),leftPos-21,topPos,0,0,216,201,216,201);
            int handle=menu.maxRow()==0?0:menu.page()*58/menu.maxRow();
            g.blitSprite(net.minecraft.resources.ResourceLocation.parse("ae2:big_scroller"+(menu.maxRow()==0?"_disabled":"")),leftPos+175,topPos+31+handle,12,15);
        }
        @Override protected void renderLabels(GuiGraphics g,int mx,int my){
            super.renderLabels(g,mx,my);
            var text=Component.translatable("gui.ae2ts.spatial.running",Long.toString(menu.active()));
            float scale=Math.min(1,108f/font.width(text));g.pose().pushPose();g.pose().translate(80,19,0);g.pose().scale(scale,scale,1);g.drawString(font,text,0,0,0x413f54,false);g.pose().popPose();
        }
        @Override protected void renderSlotContents(GuiGraphics g,net.minecraft.world.item.ItemStack stack,net.minecraft.world.inventory.Slot slot,String count){
            // Only replace the icon. Clicks, synchronization and tooltips still use the real encoded pattern.
            if(slot.index<SpatialPatternMenu.VISIBLE&&stack.getItem() instanceof appeng.crafting.pattern.EncodedPatternItem pattern){
                var output=pattern.getOutput(stack);
                if(!output.isEmpty()){super.renderSlotContents(g,output,slot,count);return;}
            }
            super.renderSlotContents(g,stack,slot,count);
        }
        @Override public void render(GuiGraphics g,int x,int y,float partial){super.render(g,x,y,partial);renderTooltip(g,x,y);
            if(help)g.renderComponentTooltip(font,java.util.List.of(Component.translatable("gui.ae2ts.spatial.patterns_capacity",menu.totalSlots(),menu.moduleCount()),Component.translatable("gui.ae2ts.spatial.help_detail")),leftPos,topPos+108);
        }
    }
    public static final class Port extends AbstractContainerScreen<SpatialPortMenu>{
        public Port(SpatialPortMenu menu,Inventory inv,Component title){super(menu,inv,title);imageWidth=176;imageHeight=208;inventoryLabelY=114;}
        @Override protected void init(){
            super.init();
            var button=new net.minecraft.client.gui.components.Button(leftPos+114,topPos+4,56,15,
                    Component.translatable("gui.ae2ts.spatial.dismantle_shell"),
                    b->{if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,SpatialPortMenu.DISMANTLE_SHELL);},
                    message->message.get()){
                @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
                    int x=getX(),y=getY();org.ae2ts.ae2ts.client.AeGuiTheme.button(g,x,y,width,height,isHoveredOrFocused());
                    String text=getMessage().getString();g.drawString(font,text,x+(width-font.width(text))/2,y+4,0xff413f54,false);
                }
            };
            button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.ae2ts.spatial.dismantle_hint")));
            addRenderableWidget(button);
            var transfer=new net.minecraft.client.gui.components.Button(leftPos+114,topPos+22,56,15,
                    Component.translatable("gui.ae2ts.spatial.transfer_patterns"),
                    b->{if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,SpatialPortMenu.TRANSFER_PATTERNS);},
                    message->message.get()){
                @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
                    org.ae2ts.ae2ts.client.AeGuiTheme.button(g,getX(),getY(),width,height,isHoveredOrFocused());
                    String text=getMessage().getString();g.drawString(font,text,getX()+(width-font.width(text))/2,getY()+4,0xff413f54,false);
                }
            };
            transfer.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.ae2ts.spatial.transfer_patterns_hint")));
            addRenderableWidget(transfer);
            var build=new net.minecraft.client.gui.components.Button(leftPos+114,topPos+109,56,14,Component.translatable("gui.ae2ts.spatial.build_modules"),
                    b->{if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,SpatialPortMenu.BUILD_MODULES);}
                    ,message->message.get()){
                @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){org.ae2ts.ae2ts.client.AeGuiTheme.button(g,getX(),getY(),width,height,isHoveredOrFocused());g.drawString(font,getMessage(),getX()+(width-font.width(getMessage()))/2,getY()+3,0xff413f54,false);}
            };
            build.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.ae2ts.spatial.build_modules_hint")));
            addRenderableWidget(build);
        }
        @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){panel(g,leftPos,topPos,imageWidth,imageHeight);for(var s:menu.slots)slot(g,leftPos+s.x,topPos+s.y);org.ae2ts.ae2ts.client.AeGuiTheme.inventory(g,menu,leftPos,topPos);}
        @Override protected void renderLabels(GuiGraphics g,int mx,int my){
            g.drawString(font,font.plainSubstrByWidth(title.getString(),102),titleLabelX,titleLabelY,0x413f54,false);
            g.drawString(font,playerInventoryTitle,inventoryLabelX,inventoryLabelY,0x413f54,false);
            g.drawString(font,Component.translatable("gui.ae2ts.spatial.stage_"+menu.stage()),8,26,menu.stage()==2?0x247e79:0x845e41,false);
            g.drawString(font,Component.translatable(menu.online()?"gui.ae2ts.spatial.online":"gui.ae2ts.spatial.offline"),8,41,0x413f54,false);
            g.drawString(font,Component.translatable("gui.ae2ts.spatial.slots",menu.patterns()*512),8,58,0x413f54,false);
            g.drawString(font,Component.translatable("gui.ae2ts.spatial.assemblers",menu.assemblers()),8,73,0x413f54,false);
            String parallel=parallelLabel(menu.parallel());
            g.drawString(font,Component.translatable("gui.ae2ts.spatial.parallel",parallel),8,88,0x413f54,false);
            g.drawString(font,Component.translatable("gui.ae2ts.spatial.active",Long.toString(menu.active())),8,101,0x413f54,false);
        }
        @Override public void render(GuiGraphics g,int x,int y,float partial){super.render(g,x,y,partial);renderTooltip(g,x,y);}
    }
}
