package org.ae2ts.ae2ts.block.client;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.Component;
import net.minecraft.core.*;
import net.minecraft.world.*;
import org.ae2ts.ae2ts.block.*;
public final class SchedulerScreen extends Screen {
 private final InteractionHand hand;private int selected,page;private Direction facing;private final Direction view;
 public static void open(InteractionHand hand){Minecraft.getInstance().setScreen(new SchedulerScreen(hand));}
 private SchedulerScreen(InteractionHand h){super(Component.literal("多方块结构调度器"));hand=h;var p=Minecraft.getInstance().player;var s=p==null?net.minecraft.world.item.ItemStack.EMPTY:p.getItemInHand(h);selected=Math.clamp(SchedulerSelection.entry(s),0,SchedulerCatalog.entries().size()-1);view=p==null?Direction.NORTH:p.getDirection().getOpposite();facing=SchedulerSelection.selected(s)?SchedulerSelection.facing(s):view;page=selected/6;}
 @Override protected void init(){clearWidgets();int left=width/2-220,top=height/2-135;var entries=SchedulerCatalog.entries();
 for(int i=page*6;i<Math.min(entries.size(),page*6+6);i++){final int id=i;int slot=i%6;addRenderableWidget(Button.builder(Component.literal(entries.get(i).name()),b->{selected=id;init();}).bounds(left+slot%3*145,top+slot/3*95+65,140,20).build());}
 addRenderableWidget(Button.builder(Component.literal("上一页"),b->{page=Math.max(0,page-1);init();}).bounds(left,top+194,80,20).build());addRenderableWidget(Button.builder(Component.literal("下一页"),b->{page=Math.min((entries.size()-1)/6,page+1);init();}).bounds(left+355,top+194,80,20).build());
 if(!SchedulerCatalog.supports(selected,facing))facing=view;
 if(SchedulerCatalog.hasFacing(selected)){
  Direction[] directions={view,view.getOpposite(),view.getClockWise(),view.getCounterClockWise(),Direction.UP,Direction.DOWN};
  String[] names={"朝向我","背向我","左面","右面","上面","下面"};
  for(int i=0;i<6;i++){
   final Direction d=directions[i];
   addRenderableWidget(Button.builder(Component.literal((facing==d?"✓ ":"")+names[i]),b->{facing=d;init();})
       .bounds(left+i*73,top+221,70,20).build()).active=SchedulerCatalog.supports(selected,d);
  }
 }
 addRenderableWidget(Button.builder(Component.literal("选择并显示范围"),b->{net.neoforged.neoforge.network.PacketDistributor.sendToServer(new SchedulerSelection.Select(selected,facing.ordinal(),hand==InteractionHand.OFF_HAND));onClose();}).bounds(left+130,top+250,180,20).build());}
 @Override public void render(GuiGraphics g,int mx,int my,float pt){g.fill(0,0,width,height,0xFF252532);int left=width/2-220,top=height/2-135;g.drawString(font,title,left,top-24,0xEEEEEE);var all=SchedulerCatalog.entries();
 for(int i=page*6;i<Math.min(all.size(),page*6+6);i++){int slot=i%6,x=left+slot%3*145,y=top+slot/3*95;g.fill(x,y,x+140,y+64,i==selected?0xFF777087:0xFF3B3B4D);preview(g,all.get(i),x+70,y+33);}
 if(!SchedulerCatalog.hasFacing(selected))g.drawCenteredString(font,"空间阵列无朝向，可直接对准已有空间端口补建",width/2,top+227,0xB8DFFF);
 for(var widget:renderables)widget.render(g,mx,my,pt);}
 private void preview(GuiGraphics g,SchedulerCatalog.Entry e,int x,int y){var box=e.bounds();double size=Math.max(box.getXsize(),Math.max(box.getYsize(),box.getZsize()));g.enableScissor(x-68,y-31,x+68,y+30);var p=g.pose();p.pushPose();p.translate(x,y,180);com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();float scale=(float)(41/size);p.scale(scale,-scale,scale);p.mulPose(com.mojang.math.Axis.XP.rotationDegrees(25));p.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-35));p.translate(-box.getCenter().x,-box.getCenter().y,-box.getCenter().z);int step=Math.max(1,(e.cells().size()+2399)/2400);for(int i=0;i<e.cells().size();i+=step){var c=e.cells().get(i);if(c.state().isAir())continue;p.pushPose();p.translate(c.pos().getX(),c.pos().getY(),c.pos().getZ());minecraft.getBlockRenderer().renderSingleBlock(c.state(),p,g.bufferSource(),15728880,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);p.popPose();}g.flush();p.popPose();g.disableScissor();}
 @Override public boolean isPauseScreen(){return false;}
}



