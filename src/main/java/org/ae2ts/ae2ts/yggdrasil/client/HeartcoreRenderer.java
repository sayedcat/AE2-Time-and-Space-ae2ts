package org.ae2ts.ae2ts.yggdrasil.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.resources.model.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.*;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.yggdrasil.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class HeartcoreRenderer implements BlockEntityRenderer<YggdrasilHeartcoreBlockEntity> {
    private static long clock;
    private static net.minecraft.client.renderer.culling.Frustum frustum;
    @SubscribeEvent public static void stage(RenderLevelStageEvent event){frustum=event.getFrustum();}
    public HeartcoreRenderer(BlockEntityRendererProvider.Context context){}
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event){
        event.registerBlockEntityRenderer(YggdrasilRegistration.HEART_ENTITY.get(),HeartcoreRenderer::new);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){if(!Minecraft.getInstance().isPaused())clock++;}
    @SubscribeEvent public static void baked(ModelEvent.ModifyBakingResult event){
        var key=ModelResourceLocation.inventory(net.minecraft.resources.ResourceLocation.parse("ae2ts:yggdrasil_heartcore"));
        var original=event.getModels().get(key);
        if(original!=null)event.getModels().put(key,new ItemModel(original));
    }
    @SubscribeEvent public static void reload(ModelEvent.BakingCompleted event){clock=0;}
    @SubscribeEvent public static void items(RegisterClientExtensionsEvent event){
        event.registerItem(new IClientItemExtensions(){
            private BlockEntityWithoutLevelRenderer renderer;
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer(){
                if(renderer==null){var mc=Minecraft.getInstance();renderer=new ItemRenderer(mc);}
                return renderer;
            }
        },YggdrasilRegistration.HEARTCORE_ITEM.get());
    }
    public static double phase(float partial){return ((clock%40)+partial)/40.0;}
    public static void transform(PoseStack poses,double phase){
        poses.translate(.5+HeartcorePulse.shake(phase),.5,.5);
        float x=(float)HeartcorePulse.horizontal(phase),y=(float)HeartcorePulse.vertical(phase);
        poses.scale(x,y,x);poses.translate(-.5,-.5,-.5);
    }
    public static void draw(PoseStack poses,MultiBufferSource buffers,int light,int overlay,double phase){
        var mc=Minecraft.getInstance();var state=YggdrasilRegistration.HEARTCORE.get().defaultBlockState();
        var model=mc.getBlockRenderer().getBlockModel(state);
        poses.pushPose();transform(poses,phase);
        mc.getBlockRenderer().getModelRenderer().renderModel(poses.last(),buffers.getBuffer(RenderType.entitySolid(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS)),
                state,model,1,1,1,light,overlay,ModelData.EMPTY,RenderType.solid());
        poses.popPose();
    }
    @Override public void render(YggdrasilHeartcoreBlockEntity block,float partial,PoseStack poses,MultiBufferSource buffers,int light,int overlay){
        if(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(block.getBlockPos().getCenter())<64*64)draw(poses,buffers,light,overlay,phase(partial));
        if(block.formed())YggdrasilOriginRenderer.render(block,partial,poses);
    }
    @Override public AABB getRenderBoundingBox(YggdrasilHeartcoreBlockEntity block){
        if(!block.formed())return new AABB(block.getBlockPos()).inflate(.025);
        float s=block.visualScale();var p=block.getBlockPos();
        double x=p.getX()+.5+(s==3?4:2),y=p.getY()+.5-(s==3?95:32),z=p.getZ()+.5-(s==3?2:0);
        return new AABB(x-64*s,y-48*s,z-64*s,x+64*s,y+103*s,z+64*s);
    }
    // The heart sits inside the tree; do not depend on its hidden chunk-section visibility.
    @Override public boolean shouldRenderOffScreen(YggdrasilHeartcoreBlockEntity block){return block.formed();}
    @Override public boolean shouldRender(YggdrasilHeartcoreBlockEntity block,net.minecraft.world.phys.Vec3 camera){
        var bounds=getRenderBoundingBox(block);
        return bounds.distanceToSqr(camera)<192*192&&(frustum==null||frustum.isVisible(bounds));
    }
    @Override public int getViewDistance(){return 256;}
    private static final class ItemModel extends BakedModelWrapper<BakedModel> {
        ItemModel(BakedModel original){super(original);}
        @Override public boolean isCustomRenderer(){return true;}
        @Override public java.util.List<BakedModel> getRenderPasses(ItemStack stack,boolean fabulous){return java.util.List.of(this);}
        @Override public BakedModel applyTransform(ItemDisplayContext context,PoseStack poses,boolean left){originalModel.applyTransform(context,poses,left);return this;}
    }
    private static final class ItemRenderer extends BlockEntityWithoutLevelRenderer {
        ItemRenderer(Minecraft mc){super(mc.getBlockEntityRenderDispatcher(),mc.getEntityModels());}
        @Override public void renderByItem(ItemStack stack,ItemDisplayContext context,PoseStack poses,MultiBufferSource buffers,int light,int overlay){
            draw(poses,buffers,light,overlay,phase(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)));
        }
    }
}
