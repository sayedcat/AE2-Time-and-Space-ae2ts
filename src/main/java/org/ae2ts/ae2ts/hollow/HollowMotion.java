package org.ae2ts.ae2ts.hollow;

import org.joml.*;

public final class HollowMotion {
    /** One render-thread workspace per fixed link; its rest direction never changes. */
    public static final class LinkPose {
        private final Vector3f start,moved=new Vector3f();
        private final Quaternionf inverseRest,rotation=new Quaternionf();
        private final float length;
        private final Vector3f end;
        public LinkPose(HollowStructure.Link link){
            start=new Vector3f(link.start());end=new Vector3f(link.end());
            var direction=new Vector3f(end).sub(start);length=direction.length();
            inverseRest=new Quaternionf().rotationTo(new Vector3f(0,0,1),direction.normalize()).conjugate();
        }
        public Matrix4f matrix(Matrix4f inner,Matrix4f out){
            inner.transformPosition(moved.set(end)).sub(start);float next=moved.length();
            rotation.rotationTo(0,0,1,moved.x/next,moved.y/next,moved.z/next);
            return out.identity().translate(start).rotate(rotation).scale(1,1,next/length).rotate(inverseRest).translate(-start.x,-start.y,-start.z);
        }
    }
    private static double ease(double x){x=java.lang.Math.clamp(x,0,1);return x*x*x*(x*(x*6-15)+10);}
    public static Matrix4f inner(double seconds,Matrix4f out){
        double u=(seconds%60)/60,k=ease((u-.03)/.20)*(1-ease((u-.77)/.20));
        double a=2*java.lang.Math.PI*ease((u-.12)/.76);
        return out.identity().rotate((float)-a,1/(float)java.lang.Math.sqrt(2),-1/(float)java.lang.Math.sqrt(2),0).rotateY((float)(2*a)).rotateZ((float)(.65*java.lang.Math.sin(2*java.lang.Math.PI*u)*k));
    }
    public static Matrix4f link(HollowStructure.Link link,Matrix4f inner,Matrix4f out){
        var direction=new Vector3f(link.end()).sub(link.start());float length=direction.length();
        var moved=inner.transformPosition(new Vector3f(link.end())).sub(link.start());float next=moved.length();
        var rest=new Quaternionf().rotationTo(new Vector3f(0,0,1),direction.normalize());
        var rotation=new Quaternionf().rotationTo(new Vector3f(0,0,1),moved.normalize());
        return out.identity().translate(link.start()).rotate(rotation).scale(1,1,next/length).rotate(rest.conjugate()).translate(-link.start().x,-link.start().y,-link.start().z);
    }
    private HollowMotion(){}
}
