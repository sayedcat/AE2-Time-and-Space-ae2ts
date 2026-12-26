package org.ae2ts.ae2ts.block.client;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.ae2ts.ae2ts.block.*;
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class SchedulerOutline {
 @SubscribeEvent public static void render(RenderLevelStageEvent e){if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;var mc=Minecraft.getInstance();if(mc.player==null||!(mc.hitResult instanceof BlockHitResult hit))return;var s=mc.player.getMainHandItem();if(!(s.getItem() instanceof StructureSchedulerItem))s=mc.player.getOffhandItem();if(!(s.getItem() instanceof StructureSchedulerItem)||!SchedulerSelection.selected(s))return;int id=SchedulerSelection.entry(s);if(id<0||id>=SchedulerCatalog.entries().size())return;var f=SchedulerSelection.facing(s);var base=mc.level.getBlockState(hit.getBlockPos()).canBeReplaced()?hit.getBlockPos():hit.getBlockPos().relative(hit.getDirection());var bounds=SchedulerCatalog.entries().get(id).bounds();var a=SchedulerCatalog.orient(new BlockPos((int)bounds.minX,(int)bounds.minY,(int)bounds.minZ),f);var b=SchedulerCatalog.orient(new BlockPos((int)bounds.maxX-1,(int)bounds.maxY-1,(int)bounds.maxZ-1),f);var box=new AABB(Math.min(a.getX(),b.getX())+base.getX(),Math.min(a.getY(),b.getY())+base.getY(),Math.min(a.getZ(),b.getZ())+base.getZ(),Math.max(a.getX(),b.getX())+base.getX()+1,Math.max(a.getY(),b.getY())+base.getY()+1,Math.max(a.getZ(),b.getZ())+base.getZ()+1);var cam=e.getCamera().getPosition();var buffers=mc.renderBuffers().bufferSource();net.minecraft.client.renderer.LevelRenderer.renderLineBox(e.getPoseStack(),buffers.getBuffer(net.minecraft.client.renderer.RenderType.lines()),box.move(-cam.x,-cam.y,-cam.z),.5f,.9f,1f,1f);buffers.endBatch(net.minecraft.client.renderer.RenderType.lines());}
}
