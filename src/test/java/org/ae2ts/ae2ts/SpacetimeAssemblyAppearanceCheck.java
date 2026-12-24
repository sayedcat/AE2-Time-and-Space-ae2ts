package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import org.ae2ts.ae2ts.assembly.client.SpacetimeAssemblyAnimation;

/** Headless export of the actual installed chamber motion for preview parity. */
public final class SpacetimeAssemblyAppearanceCheck {
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        check(SpacetimeAssemblyAnimation.sample(0).equals(SpacetimeAssemblyAnimation.sample(6)),"Six-second loop");
        int max=0;
        for(double t=0;t<6;t+=.05){
            var quads=SpacetimeAssemblyAnimation.sample(t);max=Math.max(max,quads.size());
            for(var q:quads){
                check(q.alpha()>=0&&q.alpha()<=1,"Valid opacity");
                for(var p:new SpacetimeAssemblyAnimation.Point[]{q.a(),q.b(),q.c(),q.d()})
                    check(Double.isFinite(p.x())&&Double.isFinite(p.y())&&Double.isFinite(p.z())&&p.x()>=0&&p.x()<=16&&p.y()>=0&&p.y()<=16&&p.z()>=0&&p.z()<=16,"Effect stays inside block");
            }
        }
        for(int i=0;i<200;i++)SpacetimeAssemblyAnimation.sampleCached(i/30.0);
        check(SpacetimeAssemblyAnimation.cachedFrames()<=SpacetimeAssemblyAnimation.CACHE_LIMIT,"Bounded cache");
        var rows=new com.google.gson.JsonArray();
        for(double t:new double[]{0,.4,1.5,1.8,2,2.7,3.4,4,4.4,4.9,5.2,5.95,6}){
            var row=new com.google.gson.JsonObject();row.addProperty("time",t);var quads=new com.google.gson.JsonArray();
            for(var q:SpacetimeAssemblyAnimation.sample(t)){
                var item=new com.google.gson.JsonObject();item.addProperty("color",q.color());item.addProperty("alpha",q.alpha());
                var points=new com.google.gson.JsonArray();
                for(var p:new SpacetimeAssemblyAnimation.Point[]{q.a(),q.b(),q.c(),q.d()}){
                    var point=new com.google.gson.JsonArray();point.add(p.x());point.add(p.y());point.add(p.z());points.add(point);
                }
                item.add("points",points);quads.add(item);
            }
            row.add("quads",quads);rows.add(row);
        }
        if(args.length>0){var target=Path.of(args[0]);Files.createDirectories(target.getParent());Files.writeString(target,rows.toString());}
        System.out.println("PASS: installed six-second assembly effect, block bounds, opacity and bounded cache; max quads="+max);
    }
}
