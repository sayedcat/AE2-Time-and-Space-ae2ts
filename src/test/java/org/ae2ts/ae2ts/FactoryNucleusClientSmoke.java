package org.ae2ts.ae2ts;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.SpacetimeFactoryNucleusBlock;
import org.ae2ts.ae2ts.block.SpacetimeFactoryNucleusRegistration;

/** Resource baking and one actual rendering preview, excluded from the release. */
@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class FactoryNucleusClientSmoke {
    private static boolean done;
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (done || !Boolean.getBoolean("ae2ts.factoryNucleusSmoke") || mc.getOverlay()!=null || mc.screen==null) return;
        done = true;
        try {
            var block=SpacetimeFactoryNucleusRegistration.BLOCK.get();
            for(var direction:Direction.Plane.HORIZONTAL) {
                var state=block.defaultBlockState().setValue(SpacetimeFactoryNucleusBlock.FACING,direction);
                var model=mc.getBlockRenderer().getBlockModel(state);
                if(model==mc.getModelManager().getMissingModel())throw new AssertionError("Missing model "+direction);
                for(var face:Direction.values()) {
                    var quads=model.getQuads(state,face,RandomSource.create(1));
                    if(quads.isEmpty())throw new AssertionError("Missing face "+direction+" "+face);
                    String expected=face==direction?"front":face==direction.getOpposite()?"back":
                            face==Direction.UP?"top":face==Direction.DOWN?"bottom":"side";
                    for(var quad:quads) if(!quad.getSprite().contents().name().getPath().equals("block/spacetime_factory_nucleus_"+expected))
                        throw new AssertionError("Wrong rotated texture "+direction+" "+face);
                }
            }
            if(mc.getItemRenderer().getModel(SpacetimeFactoryNucleusRegistration.ITEM.toStack(),null,null,0)
                    ==mc.getModelManager().getMissingModel())throw new AssertionError("Missing item model");
            for(String face:new String[]{"front","side","top","back","bottom"}) {
                try(var stream=mc.getResourceManager().open(ResourceLocation.parse("ae2ts:textures/block/spacetime_factory_nucleus_"+face+".png"));
                    var pixels=NativeImage.read(stream)) {
                    if(pixels.getWidth()!=16||pixels.getHeight()!=16)throw new AssertionError("Wrong texture size "+face);
                }
            }
            String name="block.ae2ts.spacetime_factory_nucleus";
            if(Component.translatable(name).getString().equals(name))throw new AssertionError("Untranslated block");
            mc.setScreen(new Preview());
        } catch(Throwable error) {
            error.printStackTrace();
            write("FAILED: "+error);
            mc.stop();
        }
    }

    private static void write(String result) {
        try { java.nio.file.Files.writeString(java.nio.file.Path.of("factory-nucleus-smoke-result.txt"),result); }
        catch(java.io.IOException e){throw new RuntimeException(e);}
    }

    private static final class Preview extends net.minecraft.client.gui.screens.Screen {
        private int frames;
        Preview(){super(Component.literal("Factory nucleus appearance"));}
        @Override public void render(net.minecraft.client.gui.GuiGraphics graphics,int mouseX,int mouseY,float partialTick) {
            graphics.fill(0,0,width,height,0xffe1e5e9);
            graphics.drawCenteredString(font,"SPACETIME CREATION FACTORY NUCLEUS",width/2,18,0x344354);
            graphics.drawCenteredString(font,"APPROVED V3 / STATIC 16px",width/2,34,0x657586);
            var pose=graphics.pose();
            pose.pushPose();
            pose.translate(width/2f,height/2f+20,150);
            float scale=Math.min(width/2.2f,height/2.2f);
            pose.scale(scale,-scale,scale);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(30));
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(135));
            pose.translate(-.5,-.5,-.5);
            com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
            minecraft.getBlockRenderer().renderSingleBlock(SpacetimeFactoryNucleusRegistration.BLOCK.get().defaultBlockState(),
                    pose,minecraft.renderBuffers().bufferSource(),15728880,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            graphics.flush();pose.popPose();
            if(++frames==30) {
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(minecraft.getMainRenderTarget())) {
                    image.writeToFile(java.nio.file.Path.of("factory-nucleus-preview.png"));
                    write("PASSED: four horizontal orientations, six face sprites, item model, 16px textures, translation and actual render");
                    System.out.println("AE2TS_FACTORY_NUCLEUS_CLIENT_SMOKE_PASSED");
                }catch(Throwable e){write("FAILED: "+e);throw new RuntimeException(e);}
                minecraft.stop();
            }
        }
    }
}
