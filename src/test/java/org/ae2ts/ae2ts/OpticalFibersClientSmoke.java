package org.ae2ts.ae2ts;

import Item.ModItem;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/** Disposable actual model bake/gallery check; not packaged. */
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class OpticalFibersClientSmoke {
    static boolean started,done;static int frames,stage;static long deadline;
    static List<ItemStack> stacks;
    static final List<String> names=List.of("光导纤维","包层光导纤维","致密光导纤维","致密包层光导纤维","智能光导纤维");
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void validate(){
        var mc=Minecraft.getInstance();
        stacks=List.of(ModItem.OPTICAL_FIBER.toStack(),ModItem.COVERED_OPTICAL_FIBER.toStack(),ModItem.DENSE_OPTICAL_FIBER.toStack(),ModItem.DENSE_COVERED_OPTICAL_FIBER.toStack(),ModItem.SMART_OPTICAL_FIBER.toStack());
        for(int i=0;i<stacks.size();i++){
            var stack=stacks.get(i);check(stack.getMaxStackSize()==64,"64 stack "+i);
            check(stack.getItem() instanceof appeng.api.parts.IPartItem<?>,"Native cable functionality "+i);
            check(stack.getHoverName().getString().equals(names.get(i)),"Chinese name "+stack.getHoverName());
            var model=mc.getItemRenderer().getModel(stack,mc.level,mc.player,0);
            check(model!=mc.getModelManager().getMissingModel()&&!model.isCustomRenderer(),"Native baked model "+i);
            var quads=new ArrayList<net.minecraft.client.renderer.block.model.BakedQuad>();
            quads.addAll(model.getQuads(null,null,net.minecraft.util.RandomSource.create(1)));
            for(var face:Direction.values())quads.addAll(model.getQuads(null,face,net.minecraft.util.RandomSource.create(1)));
            check(!quads.isEmpty(),"Real quads "+i);
            for(var q:quads){
                check(q.getSprite().contents().name().toString().startsWith("ae2ts:part/optical_fiber/"),"Own yellow texture "+q.getSprite().contents().name());
                check(!q.isTinted(),"No accidental tint "+i);
            }
        }
    }
    static final class Gallery extends Screen {
        Gallery(){super(Component.literal("Optical Fibers"));}
        @Override public void render(GuiGraphics g,int mx,int my,float dt){
            g.fill(0,0,width,height,0xff19222d);
            float scale=Math.min(width/640F,height/300F);g.pose().pushPose();g.pose().scale(scale,scale,1);
            g.drawString(font,"光导纤维 · 黄色材质",20,20,0xffffe8a5);
            for(int i=0;i<stacks.size();i++){
                int x=18+i*124;g.fill(x,55,x+112,215,0xff303a48);
                g.pose().pushPose();g.pose().translate(x+8,68,0);g.pose().scale(6,6,1);g.renderItem(stacks.get(i),0,0);g.pose().popPose();
                g.drawWordWrap(font,stacks.get(i).getHoverName(),x+8,178,100,0xfff4e6c2);
                g.renderItem(stacks.get(i),x+48,225);
            }
            g.drawString(font,"64 堆叠 / 细纤维4频道 / 致密纤维8频道",20,270,0xffbdc9d5);g.flush();g.pose().popPose();
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception {
        if(done||!Boolean.getBoolean("ae2ts.opticalFibersSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started)check(System.nanoTime()<deadline,"Timeout stage "+stage);
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(++frames<35)return;frames=0;
            if(stage==0){validate();mc.setScreen(new Gallery());stage=1;return;}
            if(stage==1){try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("optical-fibers-installed.png"));}stage=2;mc.reloadResourcePacks();return;}
            validate();Files.writeString(Path.of("optical-fibers-results.txt"),"PASSED: five real registered cable items, 64 stacks, Chinese names, actual baked native geometry with own yellow atlas sprites, no tint/missing models, gallery screenshot and resource reload.");done=true;mc.stop();
        }catch(Throwable error){error.printStackTrace();Files.writeString(Path.of("optical-fibers-results.txt"),"FAILED stage="+stage+" "+error);done=true;mc.stop();}
    }
}
