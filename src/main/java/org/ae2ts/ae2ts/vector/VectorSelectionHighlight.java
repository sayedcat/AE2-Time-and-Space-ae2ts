package org.ae2ts.ae2ts.vector;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.GAME)
public final class VectorSelectionHighlight {
    private static BlockPos cachedPosition;
    private static Direction cachedFace;
    private static float[] blue,white;
    private static final CustomData[] cachedData=new CustomData[2];
    private static final boolean[] waiting=new boolean[2];
    /** Item components are immutable; inspect NBT only when that hand's component changes. */
    private static boolean waiting(ItemStack stack,int hand){
        if(!(stack.getItem() instanceof VectorItem))return false;
        var data=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY);
        if(cachedData[hand]!=data){
            cachedData[hand]=data;
            var selection=data.copyTag().getCompound("Ae2tsVectorPending");
            waiting[hand]=selection.hasUUID("Identity")&&selection.getInt("Port")>0;
        }
        return waiting[hand];
    }
    @SubscribeEvent public static void highlight(RenderHighlightEvent.Block event){
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null||mc.screen!=null
                ||!(waiting(mc.player.getMainHandItem(),0)||waiting(mc.player.getOffhandItem(),1)))return;
        var hit=event.getTarget();var pos=hit.getBlockPos();
        if(!mc.level.hasChunkAt(pos)||mc.level.getBlockState(pos).isAir())return;
        if(!pos.equals(cachedPosition)||hit.getDirection()!=cachedFace){
            cachedPosition=pos.immutable();cachedFace=hit.getDirection();
            blue=VectorFaceGeometry.frame(pos,pos,cachedFace,false);
            white=VectorFaceGeometry.frame(pos,pos,cachedFace,true);
        }
        var camera=event.getCamera().getPosition();var poses=event.getPoseStack();
        poses.pushPose();poses.translate(pos.getX()-camera.x,pos.getY()-camera.y,pos.getZ()-camera.z);
        var out=event.getMultiBufferSource().getBuffer(RenderType.debugQuads());
        for(int i=0;i<blue.length;i+=3)out.addVertex(poses.last(),blue[i],blue[i+1],blue[i+2]).setColor(0xD048E0E8);
        for(int i=0;i<white.length;i+=3)out.addVertex(poses.last(),white[i],white[i+1],white[i+2]).setColor(0xE0FFFFFF);
        poses.popPose();event.setCanceled(true);
    }
    private VectorSelectionHighlight(){}
}
