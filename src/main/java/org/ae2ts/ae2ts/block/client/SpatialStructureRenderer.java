package org.ae2ts.ae2ts.block.client;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.world.phys.AABB;
import org.ae2ts.ae2ts.block.AccessPortBlockEntity;
import org.ae2ts.ae2ts.spatial.SpatialFoldGeometry;
import org.joml.Vector3f;
import org.joml.Matrix4f;

public final class SpatialStructureRenderer {
    private static final double[][] OUTER=SpatialFoldGeometry.points(),INNER=SpatialFoldGeometry.points(),RING=new double[8][3];
    private static final Vector3f CAMERA=new Vector3f(),SIDE=new Vector3f(),DIRECTION=new Vector3f();
    private static final java.util.WeakHashMap<AccessPortBlockEntity,TimeArrayVisualClock> CLOCKS=new java.util.WeakHashMap<>();
    private static double sampled=Double.NaN;
    public static AABB bounds(AccessPortBlockEntity port){var p=port.getBlockPos();return new AABB(p.getX()-47,p.getY()-47,p.getZ()-34,p.getX()+48,p.getY()+48,p.getZ()+35);}
    public static void beginFrame(){}
    public static void render(AccessPortBlockEntity port,float partial,PoseStack poses,MultiBufferSource buffers){
        if(port.getLevel()==null||!port.spatialVisualFormed()||port.spatialVisualStart()<0)return;
        double server=Math.max(0,(port.getLevel().getGameTime()-port.spatialVisualStart()+partial)/20.0);
        double time=CLOCKS.computeIfAbsent(port,p->new TimeArrayVisualClock()).sample(port.spatialVisualStart(),server,System.nanoTime(),Minecraft.getInstance().isPaused());
        if(time!=sampled){SpatialFoldGeometry.sample(time,false,OUTER);SpatialFoldGeometry.sample(time,true,INNER);sampled=time;}
        var camera=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();var origin=port.getBlockPos();
        CAMERA.set((float)(camera.x-origin.getX()-.5),(float)(camera.y-origin.getY()-.5),(float)(camera.z-origin.getZ()-.5));
        var vertex=buffers.getBuffer(Material.TYPE);poses.pushPose();poses.translate(.5,.5,.5);
        draw(OUTER,vertex,poses.last().pose(),.038f,245);draw(INNER,vertex,poses.last().pose(),.025f,185);
        double phase=(time%72)*.08;
        for(int j=0;j<4;j++){
            double r=10+j*4.3,turn=phase+j*.39,c=Math.cos(turn),s=Math.sin(turn);
            for(int i=0;i<8;i++){
                double x=(i&1)==0?-r:r,y=(i&2)==0?-r:r,z=(i&4)==0?-r:r;
                var a=RING[i];a[0]=x*c-z*s;a[1]=y;a[2]=x*s+z*c;
            }
            for(int i=0;i<8;i++)for(int bit=0;bit<3;bit++){int k=i^(1<<bit);if(k>i)edge(RING[i],RING[k],vertex,poses.last().pose(),.018f,120);}
        }
        poses.popPose();
    }
    private static void draw(double[][] points,VertexConsumer v,Matrix4f matrix,float width,int alpha){for(int i=0;i<32;i++)for(int bit=0;bit<5;bit++){int j=i^(1<<bit);if(j>i)edge(points[i],points[j],v,matrix,width,alpha);}}
    private static void edge(double[] a,double[] b,VertexConsumer v,Matrix4f matrix,float width,int alpha){
        DIRECTION.set((float)(b[0]-a[0]),(float)(b[1]-a[1]),(float)(b[2]-a[2]));
        SIDE.set(CAMERA).sub((float)((a[0]+b[0])*.5),(float)((a[1]+b[1])*.5),(float)((a[2]+b[2])*.5)).cross(DIRECTION);
        if(SIDE.lengthSquared()<1e-10f)return;SIDE.normalize(width);
        point(v,matrix,a,SIDE,1,alpha);point(v,matrix,b,SIDE,1,alpha);point(v,matrix,b,SIDE,-1,alpha);point(v,matrix,a,SIDE,-1,alpha);
    }
    private static void point(VertexConsumer v,Matrix4f matrix,double[] p,Vector3f side,int sign,int alpha){v.addVertex(matrix,(float)p[0]+side.x*sign,(float)p[1]+side.y*sign,(float)p[2]+side.z*sign).setColor(210,166,255,alpha);}
    private static final class Material extends RenderType{
        static final RenderType TYPE=create("ae2ts_spatial_fold",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,16384,false,true,
            CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setDepthTestState(LEQUAL_DEPTH_TEST).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        private Material(){super("unused",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,16384,false,true,()->{},()->{});}
    }
    private SpatialStructureRenderer(){}
}



