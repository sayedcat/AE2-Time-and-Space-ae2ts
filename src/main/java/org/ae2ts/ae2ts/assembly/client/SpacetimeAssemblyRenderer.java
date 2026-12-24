package org.ae2ts.ae2ts.assembly.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity;
import org.ae2ts.ae2ts.assembly.client.SpacetimeAssemblyAnimation.Point;
import org.ae2ts.ae2ts.assembly.client.SpacetimeAssemblyAnimation.Quad;

public final class SpacetimeAssemblyRenderer implements BlockEntityRenderer<SpacetimeAssemblyBlockEntity> {
    private static final ResourceLocation WHITE=ResourceLocation.parse("ae2ts:textures/block/spacetime_assembly_unit/light.png");
    public SpacetimeAssemblyRenderer(BlockEntityRendererProvider.Context context){}
    @Override public int getViewDistance(){return 64;}
    @Override public void render(SpacetimeAssemblyBlockEntity be,float partial,PoseStack poses,MultiBufferSource buffers,int light,int overlay){
        if(!be.working()||be.getLevel()==null)return;
        var out=buffers.getBuffer(RenderType.beaconBeam(WHITE,true));
        double seconds=((be.getLevel().getGameTime()%120)+partial)/20;
        for(var q:SpacetimeAssemblyAnimation.sampleCached(seconds)){
            if(q.alpha()<=0)continue;
            emit(out,poses.last(),q.a(),q);emit(out,poses.last(),q.b(),q);emit(out,poses.last(),q.c(),q);emit(out,poses.last(),q.d(),q);
            emit(out,poses.last(),q.d(),q);emit(out,poses.last(),q.c(),q);emit(out,poses.last(),q.b(),q);emit(out,poses.last(),q.a(),q);
        }
    }
    private static void emit(VertexConsumer out,PoseStack.Pose pose,Point p,Quad q){
        out.addVertex(pose,(float)p.x()/16,(float)p.y()/16,(float)p.z()/16)
                .setColor((q.color()>>16&255)/255f,(q.color()>>8&255)/255f,(q.color()&255)/255f,q.alpha())
                .setUv(.5f,.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose,0,1,0);
    }
}
