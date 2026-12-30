package org.ae2ts.ae2ts.lithography;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class LithographyScreen extends AbstractContainerScreen<LithographyMenu>{
 public LithographyScreen(LithographyMenu m,Inventory inv,Component title){super(m,inv,title);}
 @SubscribeEvent public static void screens(RegisterMenuScreensEvent e){e.register(LithographyRegistration.MENU.get(),LithographyScreen::new);}
 private net.minecraft.client.gui.components.Button runButton;
 private final net.minecraft.world.item.ItemStack rotor = Item.ModItem.SPIRAL_ROTOR.toStack();
 private final java.util.List<net.minecraft.client.gui.components.Button> controls = new java.util.ArrayList<>();
 @Override protected void init(){imageWidth=width;imageHeight=height;super.init();controls.clear();leftPos=0;topPos=0;
  int size=Math.max(1,Math.min(width-102,height-34)),x=(width-82-size)/2+size+12,y=Math.max(26,height/2-77);
  String[] labels={"顺旋转","逆旋转","▶","▲","▼","导出芯片"};
  for(int i=0;i<6;i++){final int id=i;var button=net.minecraft.client.gui.components.Button.builder(Component.literal(labels[i]),b->{if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}).bounds(x,y+i*26,68,22).build();controls.add(button);addRenderableWidget(button);if(i==2)runButton=button;}
 }
 @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
  g.fill(0,0,width,height,0xffcbccd4);g.fill(5,5,width-5,height-5,0xffadb0c4);
  g.drawString(font,title,10,10,0xff413f54,false);
  int size=Math.max(1,Math.min(width-102,height-34)),left=(width-82-size)/2,top=26+(height-34-size)/2;
  float elapsed=menu.progress()+(menu.running()?partial:0);
  int step=menu.rotorStep();
  var motion=menu.automatic()&&step>=0&&step<RotorProgram.size()?RotorProgram.motion(step,elapsed):null;
  float angle=motion==null?0:motion.offset();
  var pose=g.pose();
  pose.pushPose();
  pose.translate(left+size/2f,top+size/2f,0);
  // Keep the corners inside the working area throughout the quarter-turn.
  double radians=Math.toRadians(angle);
  float scale=(float)(size/256.0/(Math.abs(Math.cos(radians))+Math.abs(Math.sin(radians))));
  pose.scale(scale,scale,1);
  pose.pushPose();
  pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(angle));
  pose.translate(-128,-128,0);
  g.fill(0,0,256,256,0xffcccccc);
  for(int row=0;row<16;row++)for(int col=0;col<16;col++){
   int color=!menu.hasSilicon()||menu.cut(col,row)?0xffffffff:0xff000000;
   g.fill(col*16+1,row*16+1,col*16+16,row*16+16,color);
  }
  pose.popPose();
  pose.translate(-128,-128,0);
  float y=(motion==null?menu.row():motion.row())*16;
  pose.translate(0,y,0);
  g.fill(-3,0,259,2,0xffe4bb58);
  g.fill(-3,15,259,17,0xffe4bb58);
  g.fill(-6,0,-2,17,0xffffde80);
  g.fill(258,0,262,17,0xffffde80);
  float fraction=motion!=null?motion.beam():Math.min(1,elapsed/LithographyInputEntity.CELL_TICKS);
  if(menu.running()&&menu.column()>=0&&fraction>0){
   int beamX=(int)((menu.column()+1-fraction)*16);
   g.fill(beamX,2,256,14,0x55ffd873);
   if(menu.hasSilicon()&&beamX+1<(menu.column()+1)*16)g.fill(beamX+1,2,(menu.column()+1)*16,15,0xffeeeeee);
   g.fill(beamX-1,1,beamX+1,16,0xffffefbb);
   for(int i=0;i<4;i++){
    int dy=(int)((System.currentTimeMillis()/50+i*3)%13);
    g.fill(beamX-2-i%2,dy,beamX-i%2,dy+1,0xffffd15b);
   }
  }
  pose.popPose();
  if(menu.automatic())drawAutomatic(g,left+size+46,Math.max(26,height/2-77),elapsed);
 }

 private void label(GuiGraphics g,int cx,int y,String key,int color,Object... args){
  var text=Component.translatable("gui.ae2ts.lithography."+key,args);
  int width=font.width(text);
  float fit=Math.min(1f,66f/Math.max(1,width));
  g.pose().pushPose();
  g.pose().translate(cx,y,0);
  g.pose().scale(fit,fit,1);
  g.drawString(font,text,-width/2,0,color,false);
  g.pose().popPose();
 }

 private void drawAutomatic(GuiGraphics g,int cx,int y,float elapsed){
  int ink=0xff413f54,step=Math.max(0,menu.rotorStep());
  int total=RotorProgram.size();
  boolean blocked=menu.blocked();
  String status=blocked?"blocked":!menu.hasSilicon()?"wafer":!menu.powered()?"light":"auto";
  g.fill(cx-35,y,cx+35,y+153,0xff878fa5);
  g.fill(cx-34,y+1,cx+34,y+152,0xffcbccd4);
  g.fill(cx-34,y+1,cx+34,y+20,menu.running()?0xff385364:0xff68553b);
  label(g,cx,y+6,status,0xffffffff);
  var pose=g.pose();
  pose.pushPose();
  pose.translate(cx,y+43,0);
  if(menu.running())pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((step*RotorProgram.CELL_TICKS+elapsed)*6));
  pose.scale(1.65f,1.65f,1);
  g.renderItem(rotor,-8,-8);
  pose.popPose();
  label(g,cx,y+66,"rotors",ink,menu.rotors());
  label(g,cx,y+82,"speed",ink);
  label(g,cx,y+101,"row",ink,menu.row()+1);
  label(g,cx,y+117,"cells",ink,blocked?total:step,total);
  float done=blocked?1f:(step+elapsed/RotorProgram.CELL_TICKS)/total;
  g.fill(cx-29,y+134,cx+29,y+141,0xff787c91);
  g.fill(cx-28,y+135,cx-28+Math.round(56*done),y+140,0xffffd373);
 }

 @Override protected void renderLabels(GuiGraphics g,int mx,int my){}
 @Override public void render(GuiGraphics g,int mx,int my,float partial){
  renderBg(g,partial,mx,my);
  for(var button:controls)button.active=button.visible=!menu.automatic();
  if(!menu.automatic()&&runButton!=null){
   runButton.setMessage(Component.literal(menu.running()?"■":"▶"));
   runButton.active=menu.running()||(menu.hasSilicon()&&menu.powered());
  }
  for(var widget:renderables)widget.render(g,mx,my,partial);
 }
}
