package org.ae2ts.ae2ts;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.ae2ts.ae2ts.block.client.TimePolyhedronAnimation;
import org.ae2ts.ae2ts.block.client.TimePolyhedronAnimation.Point;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Candidate only: contour-aligned symmetric material, never loaded in production. */
final class TimePolyhedronSymmetricMaterialPreview {
    private static final double[] INSETS={1,.984,.970,.952,.915,.898,0};
    private static final int[] COLORS={0xf0f7fc,0xe5c67b,0xfffcf2,0xe4f4fc,0x75dce7,0xf8fcff};
    private static final Vector3f KEY=new Vector3f(-.7f,1,.55f).normalize();
    static void render(TimePolyhedronAnimation.Frame frame,Quaternionf rotation,PoseStack poses,MultiBufferSource buffers){
        var out=buffers.getBuffer(RenderType.beaconBeam(ResourceLocation.parse("ae2ts:textures/entity/time_polyhedron_surface.png"),false));
        for(var face:frame.faces()){
            var n=new Vector3f((float)face.normal().x(),(float)face.normal().y(),(float)face.normal().z()).rotate(rotation);
            // Proposed bright material response: retain face depth without grey shadows.
            float shade=.82f+Math.max(0,n.dot(KEY))*.18f;
            for(int band=0;band<COLORS.length;band++)for(int j=0;j<face.points().size();j++){
                var a=face.points().get(j).sub(face.center());
                var b=face.points().get((j+1)%face.points().size()).sub(face.center());
                var p=face.center().add(a.mul(INSETS[band]));
                var q=face.center().add(b.mul(INSETS[band]));
                var r=face.center().add(b.mul(INSETS[band+1]));
                var s=face.center().add(a.mul(INSETS[band+1]));
                for(var v:new Point[]{p,q,r,s}){
                    int c=COLORS[band];
                    out.addVertex(poses.last(),(float)v.x(),(float)v.y(),(float)v.z())
                        .setColor(((c>>16)&255)/255f*shade,((c>>8)&255)/255f*shade,(c&255)/255f*shade,1)
                        .setUv(.5f,.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880)
                        .setNormal(poses.last(),(float)face.normal().x(),(float)face.normal().y(),(float)face.normal().z());
                }
            }
        }
    }
}
