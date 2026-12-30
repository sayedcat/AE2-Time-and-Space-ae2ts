package org.ae2ts.ae2ts.lens.client;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.ae2ts.ae2ts.block.client.SpatialShaderCompat;
import org.ae2ts.ae2ts.lens.LensBlockEntity;
import org.ae2ts.ae2ts.lens.LensRegistration;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class LensRenderer implements BlockEntityRenderer<LensBlockEntity> {
    private static final double[] GLOW_WIDTHS={-2.5,-1,-.35,.35,1,2.5};
    private static final float[] GLOW_OPACITY={0,.3F,1,1,.3F,0};
    private static final int[] GLOW_GREEN={218,237,252,252,237,218},GLOW_BLUE={132,195,233,233,195,132};
    public LensRenderer(BlockEntityRendererProvider.Context c){}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){e.registerBlockEntityRenderer(LensRegistration.ENTITY.get(),LensRenderer::new);}
    @Override public AABB getRenderBoundingBox(LensBlockEntity lens){
        var box=new AABB(lens.getBlockPos()).inflate(1,2,1);
        for(var d:net.minecraft.core.Direction.values())box=box.expandTowards(d.getStepX()*lens.length(d),d.getStepY()*lens.length(d),d.getStepZ()*lens.length(d));
        return box;
    }
    @Override public int getViewDistance(){return 96;}
    @Override public void render(LensBlockEntity lens,float partial,PoseStack poses,MultiBufferSource buffers,int light,int overlay){
        if(lens.brightness()==0||SpatialShaderCompat.shadowPass())return;
        poses.pushPose();
        var state=lens.getBlockState();
        if(state.getValue(org.ae2ts.ae2ts.lens.GravitationalLensBlock.MOUNTED)){
            if(state.getValue(org.ae2ts.ae2ts.lens.GravitationalLensBlock.AXIS)==net.minecraft.core.Direction.Axis.X)poses.translate(.5,0,0);
            else poses.translate(0,0,.5);
        }
        var out=buffers.getBuffer(LensMaterial.BEAM);var pose=poses.last();
        for(var direction:net.minecraft.core.Direction.values())if(lens.power(direction)>0)bundle(lens,direction,pose,out);
        poses.popPose();
    }
    public static Vec3 surfaceOffset(net.minecraft.world.level.block.state.BlockState state,Vec3 offset,Vec3 axis){
        if(!state.is(LensRegistration.SHIMMERING.get()))return offset;
        var n=org.ae2ts.ae2ts.lens.LensBeam.normal(state);double dot=axis.dot(n);
        return Math.abs(dot)<1e-8?offset:offset.subtract(axis.scale(offset.dot(n)/dot));
    }
    private static void bundle(LensBlockEntity lens,net.minecraft.core.Direction direction,PoseStack.Pose pose,VertexConsumer out){
        var state=lens.getBlockState();var axis=Vec3.atLowerCornerOf(direction.getNormal());
        var hinge=Vec3.atLowerCornerOf(net.minecraft.core.Direction.get(net.minecraft.core.Direction.AxisDirection.POSITIVE,state.getValue(org.ae2ts.ae2ts.lens.GravitationalLensBlock.AXIS)).getNormal());
        var across=axis.cross(hinge);if(across.lengthSqr()<.01)return;
        var center=new Vec3(.5,.5,.5);int length=lens.length(direction);
        net.minecraft.world.level.block.state.BlockState target=null;
        if(lens.relay(direction)&&lens.getLevel()!=null)target=lens.getLevel().getBlockState(lens.getBlockPos().relative(direction,length));
        var worldCenter=Vec3.atCenterOf(lens.getBlockPos());
        if(state.getValue(org.ae2ts.ae2ts.lens.GravitationalLensBlock.MOUNTED))
            worldCenter=worldCenter.add(hinge.scale(.5));
        var blocker=lens.getBlockPos().relative(direction,length+1);
        boolean contact=target==null&&length<org.ae2ts.ae2ts.lens.LensBeam.RANGE&&lens.power(direction)>length+1
                &&lens.getLevel()!=null&&lens.getLevel().hasChunkAt(blocker)
                &&!org.ae2ts.ae2ts.lens.LensBeam.pass(lens.getLevel(),blocker,state)
                &&!org.ae2ts.ae2ts.lens.LensBeam.sameLens(state,lens.getLevel().getBlockState(blocker));
        for(int strand=0;strand<8;strand++){
            double angle=strand*Math.PI/4;var offset=hinge.scale(Math.cos(angle)*.065).add(across.scale(Math.sin(angle)*.065));
            if(state.is(LensRegistration.LENS.get())&&lens.power(direction)==org.ae2ts.ae2ts.lens.LensBeam.INITIAL_STRENGTH)
                ray(out,pose,center.add(offset).add(0,2,0),center.add(offset),.014,120);
            for(int d=0;d<length;d++){
                var a=center.add(d==0?surfaceOffset(state,offset,axis):offset).add(axis.scale(d));
                var b=center.add(d+1==length&&target!=null?surfaceOffset(target,offset,axis):offset).add(axis.scale(d+1));
                ray(out,pose,a,b,.016,Math.max(12,(lens.power(direction)-d)*9));
            }
            if(contact){
                var from=worldCenter.add(length==0?surfaceOffset(state,offset,axis):offset).add(axis.scale(length));
                var hit=BeamContact.hit(lens.getLevel(),blocker,from,direction);
                if(state.getValue(org.ae2ts.ae2ts.lens.GravitationalLensBlock.MOUNTED)){
                    var other=BeamContact.hit(lens.getLevel(),org.ae2ts.ae2ts.lens.LensBeam.partner(blocker,state),from,direction);
                    if(other!=null&&(hit==null||from.distanceToSqr(other)<from.distanceToSqr(hit)))hit=other;
                }
                if(hit!=null)ray(out,pose,center.add(from.subtract(worldCenter)),center.add(hit.subtract(worldCenter)),.016,Math.max(12,(lens.power(direction)-length)*9));
            }
        }
    }
    public static void ray(VertexConsumer out,PoseStack.Pose pose,Vec3 a,Vec3 b,double w,int alpha){
        var axis=b.subtract(a).normalize();var u=axis.cross(new Vec3(0,0,1));
        if(u.lengthSqr()<.01)u=axis.cross(new Vec3(0,1,0));u=u.normalize();var v=axis.cross(u).normalize();
        // Warm-white core with a continuous pale-gold falloff, instead of a flat yellow bar.
        for(var n:new Vec3[]{u,v}){
            for(int i=0;i<GLOW_WIDTHS.length-1;i++){
                var left=n.scale(w*GLOW_WIDTHS[i]);var right=n.scale(w*GLOW_WIDTHS[i+1]);
                int la=Math.min(255,Math.round(alpha*1.6F*GLOW_OPACITY[i]));
                int ra=Math.min(255,Math.round(alpha*1.6F*GLOW_OPACITY[i+1]));
                glowVertex(out,pose,a.add(left),GLOW_GREEN[i],GLOW_BLUE[i],la);
                glowVertex(out,pose,b.add(left),GLOW_GREEN[i],GLOW_BLUE[i],la);
                glowVertex(out,pose,b.add(right),GLOW_GREEN[i+1],GLOW_BLUE[i+1],ra);
                glowVertex(out,pose,a.add(right),GLOW_GREEN[i+1],GLOW_BLUE[i+1],ra);
            }
        }
    }
    private static void glowVertex(VertexConsumer out,PoseStack.Pose pose,Vec3 p,int green,int blue,int alpha){
        out.addVertex(pose,(float)p.x,(float)p.y,(float)p.z).setColor(255,green,blue,alpha);
    }
}
