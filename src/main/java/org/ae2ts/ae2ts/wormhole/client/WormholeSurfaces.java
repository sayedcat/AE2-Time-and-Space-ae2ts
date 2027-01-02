package org.ae2ts.ae2ts.wormhole.client;

import java.util.List;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Compact per-state geometry for segmented machine faces, partial blocks and cutout overlays.
 * Four RGBA texels per rectangle, with 16-bit atlas UVs and the baked UV rotation. */
final class WormholeSurfaces implements AutoCloseable {
    private static final int LIMIT=96;
    private final DynamicTexture texture=new DynamicTexture(1024,64,true);
    private int count;
    record Geometry(int info, AABB bounds) {}

    void reset() { count=0; }
    void upload() { texture.upload(); }
    void bind() { RenderSystem.setShaderTexture(3,texture.getId()); }
    @Override public void close() { texture.close(); }

    // The alpha byte selects compact collision boxes when a procedural model has
    // too many faces or no axis-aligned quads. Avoid a full cube over the gaps.
    Geometry bake(List<BakedQuad> quads, VoxelShape shape, AABB bounds, boolean simpleCube) {
        if (simpleCube) return new Geometry(0,bounds);
        int start=count;
        if (!quads.isEmpty() && quads.size()<=LIMIT && count+quads.size()<=16384) {
            // Model faces can extend outside the selection shape (e.g. decorative parts).
            // Cull only against the actual vertices, using the same quantization as append().
            float[] min={1,1,1}, max={0,0,0};
            for (var q:quads) {
                if (!append(q,min,max)) { count=start; break; }
            }
            if (count!=start) return new Geometry(start|((count-start)<<16),
                    new AABB(min[0],min[1],min[2],max[0],max[1],max[2]));
        }
        if (shape==null || shape.isEmpty()) return new Geometry(0,bounds);
        var boxes=shape.toAabbs();
        if (boxes.size()<2 || boxes.size()>24 || count+boxes.size()>16384) return new Geometry(0,bounds);
        var tex=texture.getPixels();
        for (AABB box : boxes) {
            int x=(count&255)*4,y=count>>8;
            tex.setPixelRGBA(x,y,point(box.minX,box.minY,box.minZ));
            tex.setPixelRGBA(x+1,y,point(box.maxX,box.maxY,box.maxZ));
            count++;
        }
        return new Geometry(start|((count-start)<<16)|(1<<24),bounds);
    }

    private static int point(double x,double y,double z) {
        return component((float)x)|(component((float)y)<<8)|(component((float)z)<<16);
    }

    private boolean append(BakedQuad q, float[] min, float[] max) {
        var verts=q.getVertices();
        int step=verts.length/4;
        if (step<6) return false;
        int face=q.getDirection().ordinal();
        int axis=face<2?1:face<4?2:0;
        int u=axis==0?2:0, v=axis==1?2:1;
        float[] low={1,1,1}, high={0,0,0};
        for (int i=0;i<4;i++) for (int j=0;j<3;j++) {
            float x=Float.intBitsToFloat(verts[i*step+j]);
            if (!Float.isFinite(x) || x<-.005f || x>1.005f) return false;
            low[j]=Math.min(low[j],x); high[j]=Math.max(high[j],x);
        }
        if (high[axis]-low[axis]>.001f || high[u]-low[u]<.002f || high[v]-low[v]<.002f) return false;
        int a=-1,b=-1,c=-1;
        for(int i=0;i<4;i++){
            int k=i*step;
            boolean left=Math.abs(Float.intBitsToFloat(verts[k+u])-low[u])<.001f;
            boolean bottom=Math.abs(Float.intBitsToFloat(verts[k+v])-low[v])<.001f;
            if (left && bottom) a=k;
            if (!left && !bottom) b=k;
            if (!left && bottom) c=k;
        }
        if (a<0 || b<0 || c<0) return false;
        for (int j=0;j<3;j++) {
            min[j]=Math.min(min[j],low[j]);
            max[j]=Math.max(max[j],high[j]);
        }
        boolean swapped=verts[c+4]==verts[a+4];
        int flags=face|(swapped?8:0)|(q.isTinted()?16:0)|(!q.isShade()?32:0);
        int x=(count&255)*4,y=count>>8;
        var tex=texture.getPixels();
        tex.setPixelRGBA(x,y,point(low)|(flags<<24));
        tex.setPixelRGBA(x+1,y,point(high)|0xff000000);
        tex.setPixelRGBA(x+2,y,uv(verts,a));
        tex.setPixelRGBA(x+3,y,uv(verts,b));
        count++;
        return true;
    }

    private static int point(float[] p) {
        return component(p[0])|(component(p[1])<<8)|(component(p[2])<<16);
    }
    private static int component(float n) { return Math.round(Math.clamp(n,0,1)*255); }
    private static int uv(int[] vertices, int index) {
        return Math.round(Float.intBitsToFloat(vertices[index+4])*65535) |
                (Math.round(Float.intBitsToFloat(vertices[index+5])*65535)<<16);
    }
}
