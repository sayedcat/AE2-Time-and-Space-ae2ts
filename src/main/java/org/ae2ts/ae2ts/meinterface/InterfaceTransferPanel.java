package org.ae2ts.ae2ts.meinterface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
public final class InterfaceTransferPanel {
 private final TimeTechInterfaceMenu menu;private boolean open;private int drag=-1,value;
 public InterfaceTransferPanel(TimeTechInterfaceMenu menu){this.menu=menu;}
 public boolean isOpen(){return open;}public void toggle(){open=!open;drag=-1;}
 private int x(int w){return Math.max(4,(w-210)/2);}private int y(int h){return Math.max(4,(h-68)/2);}
 public void render(GuiGraphics g,int w,int h){int x=x(w),y=y(h);g.pose().pushPose();g.pose().translate(0,0,450);g.fill(x,y,x+210,y+68,0xFF55576D);g.fill(x+2,y+2,x+208,y+66,0xFFE0E0EA);
  var font=Minecraft.getInstance().font;g.drawString(font,Component.translatable("gui.ae2ts.interface_toolbar.transfer"),x+8,y+7,0x303044,false);
  for(int i=0;i<1;i++){int n=drag==i?value:i==0?menu.inputTransferTenths:menu.outputTransferTenths;g.drawString(font,Component.translatable("gui.ae2ts.transfer.shared",String.format(java.util.Locale.ROOT,"%.1f",n/10d)),x+8,y+25+i*34,0x38394C,false);int yy=y+42+i*34;g.fill(x+10,yy,x+200,yy+7,0xFF777A90);g.fill(x+11,yy+1,x+199,yy+6,0xFF30364C);int thumb=x+10+(int)Math.round((n-1)/999d*182);g.fill(thumb,yy-2,thumb+8,yy+9,0xFFB8DBE8);g.fill(thumb+2,yy,thumb+6,yy+7,0xFFE9F1FA);}
  g.pose().popPose();
 }
 public boolean click(double mx,double my,int button,int w,int h){if(!open)return false;int x=x(w),y=y(h);if(mx<x||mx>x+210||my<y||my>y+68){open=false;return true;}if(button==0)for(int i=0;i<1;i++)if(my>=y+38+i*34&&my<=y+54+i*34){drag=i;move(mx,w);return true;}return true;}
 public void move(double mx,int w){if(drag<0)return;value=(int)Math.round(1+Math.clamp((mx-x(w)-14)/182d,0,1)*999);}
 public void release(){if(drag>=0){menu.setTransferInterval(drag==1,value);drag=-1;}}
}
