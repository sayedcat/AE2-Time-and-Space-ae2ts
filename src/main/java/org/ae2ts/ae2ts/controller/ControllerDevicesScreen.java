package org.ae2ts.ae2ts.controller;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import appeng.client.gui.style.ScreenStyle;
@net.neoforged.fml.common.EventBusSubscriber(modid="ae2ts",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class ControllerDevicesScreen extends appeng.client.gui.AEBaseScreen<ControllerDevicesMenu> {
 public ControllerDevicesScreen(ControllerDevicesMenu m,Inventory i,Component t,ScreenStyle s){super(m,i,t,s);}
 @net.neoforged.bus.api.SubscribeEvent public static void register(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e){appeng.init.client.InitScreens.register(e,org.ae2ts.ae2ts.block.SpacetimeControllerRegistration.MENU.get(),ControllerDevicesScreen::new,"/screens/terminals/ae2ts_controller_devices.json");}
 @Override protected boolean shouldAddToolbar(){return false;}
 @Override public void drawBG(GuiGraphics g,int x,int y,int mx,int my,float partial){g.fill(x,y,x+imageWidth,y+imageHeight,0xffcbccd4);g.fill(x+8,y+34,x+imageWidth-8,y+260,0xff9a9fb4);}
 @Override public void drawFG(GuiGraphics g,int x,int y,int mx,int my){
  g.drawString(font,"超时空控制器 · 网络设备",12,12,0xff413f54,false);g.fill(imageWidth-120,8,imageWidth-10,28,0xffadb0c4);g.drawString(font,menu.sampleSeconds>0?"采样中 "+menu.sampleSeconds+"s":"手动采样 30s",imageWidth-114,14,0xff413f54,false);g.drawString(font,"设备                         刻预算占用 / ms每刻       定位",12,34,0xff413f54,false);
  var rows=menu.entries();for(int i=0;i<rows.size();i++){var r=rows.get(i);int yy=50+i*25;g.fill(10,yy-2,imageWidth-10,yy+21,i%2==0?0xffe5e6ec:0xffd6d8e2);var id=net.minecraft.resources.ResourceLocation.tryParse(r.icon());if(id!=null)g.renderItem(new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id)),r.child()?40:24,yy);String name=(r.header()?(r.open()?"▼ ":"▶ "):"")+Component.translatable(r.name()).getString()+(r.header()?" ×"+r.count():"");g.drawString(font,font.plainSubstrByWidth(name,r.child()?160:180),r.child()?62:46,yy+4,0xff413f54,false);String cost=r.nanos()<0?(menu.sampled?"设备未工作":"未采样"):String.format(java.util.Locale.ROOT,"%.3f%% / %.4f",r.nanos()/500000d,r.nanos()/1000000d);g.drawString(font,cost,235,yy+4,0xff413f54,false);if(!r.header())g.drawString(font,"⌖",imageWidth-30,yy+4,0xff286b86,false);}
  for(int first=0;first<rows.size();first++){
   if(!rows.get(first).child())continue;
   int last=first;while(last+1<rows.size()&&rows.get(last+1).child()&&rows.get(last+1).group().equals(rows.get(first).group()))last++;
   int top=48+first*25,bottom=71+last*25;
   g.fill(27,top,29,bottom,0xff677087);
   if(first>0)g.fill(27,top,36,top+2,0xff677087);
   if(last<rows.size()-1||menu.page==menu.pages-1)g.fill(27,bottom-2,36,bottom,0xff677087);
   first=last;
  }
  g.drawString(font,"‹ 上页",16,267,0xff413f54,false);g.drawString(font,(menu.page+1)+" / "+menu.pages,imageWidth/2-20,267,0xff413f54,false);g.drawString(font,"下页 ›",imageWidth-66,267,0xff413f54,false);g.drawString(font,"AE调度 / 50ms预算；线缆为网络寻路分摊估算",12,285,0xff64677b,false);
 }
 @Override public boolean mouseClicked(double mx,double my,int b){double x=mx-leftPos,y=my-topPos;if(b==0&&x>=imageWidth-120&&x<imageWidth-10&&y>=8&&y<28){menu.sample();clickSound();return true;}if(b==0&&y>=50&&y<250&&x>=10&&x<230){int i=(int)(y-50)/25;var rows=menu.entries();if(i<rows.size()&&rows.get(i).header()){menu.toggle(rows.get(i).group());clickSound();return true;}}if(b==0&&y>=50&&y<250&&x>=imageWidth-42&&x<imageWidth-10){int i=(int)(y-50)/25;var rows=menu.entries();if(i<rows.size()&&!rows.get(i).header()){menu.locate(rows.get(i).token());net.minecraft.client.Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK,1f));return true;}}if(b==0&&y>=262&&y<282){if(x>=10&&x<86)menu.page(-1);else if(x>=imageWidth-86&&x<imageWidth-10)menu.page(1);else return super.mouseClicked(mx,my,b);clickSound();return true;}return super.mouseClicked(mx,my,b);}
 private void clickSound(){net.minecraft.client.Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK,1f));}
 @Override public void render(GuiGraphics g,int mx,int my,float partial){super.render(g,mx,my,partial);int x=mx-leftPos,y=my-topPos;if(x>=imageWidth-42&&x<imageWidth-10&&y>=50&&y<250){int i=(y-50)/25;var rows=menu.entries();if(i<rows.size()&&!rows.get(i).header()){var r=rows.get(i);g.renderTooltip(font,Component.literal(r.dimension()+" ["+r.x()+", "+r.y()+", "+r.z()+"]"),mx,my);}}}
}
