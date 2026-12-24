package org.ae2ts.ae2ts.equipment.parity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class ParityWatchAreaRenderer {
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null)return;
        var stack=mc.player.getMainHandItem();if(!stack.is(Item.ModItem.PARITY_POCKET_WATCH.get()))stack=mc.player.getOffhandItem();
        if(!stack.is(Item.ModItem.PARITY_POCKET_WATCH.get()))return;
        var tag=ParityWatchAreas.data(stack);var list=tag.getList("Areas",net.minecraft.nbt.Tag.TAG_COMPOUND);
        var camera=event.getCamera().getPosition();var buffers=mc.renderBuffers().bufferSource();
        for(int i=0;i<list.size();i++){
            var a=ParityWatchAreas.Area.read(list.getCompound(i));if(!a.dimension().equals(mc.level.dimension().location()))continue;
            var box=new AABB(a.min().getX(),a.min().getY(),a.min().getZ(),a.max().getX()+1,a.max().getY()+1,a.max().getZ()+1);
            if(box.distanceToSqr(camera)>256*256||!event.getFrustum().isVisible(box))continue;
            LevelRenderer.renderLineBox(event.getPoseStack(),buffers.getBuffer(RenderType.lines()),box.inflate(.005).move(camera.scale(-1)),.2f,.65f,1f,1f);
            LevelRenderer.renderLineBox(event.getPoseStack(),buffers.getBuffer(RenderType.lines()),box.inflate(.035).move(camera.scale(-1)),.9f,.97f,1f,1f);
        }
        if(tag.contains("First")&&tag.getString("FirstDimension").equals(mc.level.dimension().location().toString()))LevelRenderer.renderLineBox(event.getPoseStack(),buffers.getBuffer(RenderType.lines()),new AABB(net.minecraft.core.BlockPos.of(tag.getLong("First"))).inflate(.01).move(camera.scale(-1)),.4f,.8f,1f,1f);
        buffers.endBatch(RenderType.lines());
    }
}
