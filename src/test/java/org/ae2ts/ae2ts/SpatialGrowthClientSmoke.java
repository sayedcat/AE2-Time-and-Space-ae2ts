package org.ae2ts.ae2ts;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration;
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class SpatialGrowthClientSmoke {
 static boolean started,done,reloading;static int stage;static long next,deadline;static java.util.concurrent.CompletableFuture<Void> reload;
 static final String[] ids={"spatial_crystal_bud","spatial_crystal_seedling","spatial_crystal_plant"};
 static final String[] names={"空间水晶嫩苗","空间水晶苗簇","空间水晶成苗"};
 static List<ItemStack> stacks;static final StringBuilder report=new StringBuilder();
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);report.append("PASS ").append(s).append('\n');}
 static void validate(){var mc=Minecraft.getInstance();
  var blocks=List.of(SpatialCrystalRegistration.BUD.get(),SpatialCrystalRegistration.SEEDLING.get(),SpatialCrystalRegistration.PLANT.get());
  stacks=blocks.stream().map(b->new ItemStack(b)).toList();
  for(int i=0;i<3;i++){
   check(stacks.get(i).getHoverName().getString().equals(names[i]),"Chinese name "+ids[i]);
   var sprite=mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.parse("ae2ts:block/"+ids[i]));var c=sprite.contents();
   check(c.name().equals(ResourceLocation.parse("ae2ts:block/"+ids[i]))&&c.width()==16&&c.height()==16&&c.getUniqueFrames().count()==64,"Native atlas has 64 frames of 16px "+ids[i]);
   var ticker=c.createTicker();check(ticker!=null,"Actual native animation ticker created "+ids[i]);ticker.close();
   var model=mc.getItemRenderer().getModel(stacks.get(i),mc.level,mc.player,0);
   check(model!=mc.getModelManager().getMissingModel()&&!model.getQuads(null,null,net.minecraft.util.RandomSource.create()).isEmpty(),"Actual animated inventory model "+ids[i]);
   for(var face:Direction.values()){
    var s=blocks.get(i).defaultBlockState().setValue(BlockStateProperties.FACING,face);
    var baked=mc.getBlockRenderer().getBlockModel(s);var quads=baked.getQuads(s,null,net.minecraft.util.RandomSource.create());
    check(quads.size()==4&&quads.stream().allMatch(q->q.getSprite().contents()==c),"Real cross-plane model uses animated sprite for "+face+" "+ids[i]);
   }
  }
 }
 static final class Gallery extends Screen {
  Gallery(){super(Component.literal("空间水晶生长阶段"));}
  @Override public void render(GuiGraphics g,int mx,int my,float dt){
   g.fill(0,0,width,height,0xff202432);float scale=Math.min(width/660F,height/310F);g.pose().pushPose();g.pose().scale(scale,scale,1);
   g.drawString(font,"空间水晶 · 晶面微光",24,18,0xffe5e9f6);
   for(int i=0;i<3;i++){int x=24+i*212;g.fill(x,54,x+188,244,0xff30374a);g.pose().pushPose();g.pose().translate(x+30,70,0);g.pose().scale(8,8,1);g.renderItem(stacks.get(i),0,0);g.pose().popPose();g.drawString(font,names[i],x+30,221,0xffe5e9f6);g.renderItem(stacks.get(i),x+82,262);}
   g.drawString(font,"64帧 / 4秒循环 / 原生动态贴图",24,292,0xffb3bed8);g.flush();g.pose().popPose();
  }
 }
 static void shot(String s)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(s+".png"));}}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.spatialGrowthSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.level==null||mc.player==null||mc.getOverlay()!=null||System.nanoTime()<next)return;
   if(stage==0){validate();mc.setScreen(new Gallery());next=System.nanoTime()+1_000_000_000L;stage=1;return;}
   if(stage==1){shot("spatial-growth-animation-a");next=System.nanoTime()+1_100_000_000L;stage=2;return;}
   if(stage==2){shot("spatial-growth-animation-b");reload=mc.reloadResourcePacks();stage=3;return;}
   if(reload!=null&&!reload.isDone())return;
   validate();report.append("PASS Resource reload retains all three animations and models\n");Files.writeString(Path.of("spatial-growth-client-results.txt"),report.toString());done=true;mc.stop();
  }catch(Throwable ex){ex.printStackTrace();report.append("FAILED ").append(ex);Files.writeString(Path.of("spatial-growth-client-results.txt"),report.toString());done=true;mc.stop();}
 }
}
