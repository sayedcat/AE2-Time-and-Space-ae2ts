package org.ae2ts.ae2ts;

import java.util.*;
import java.lang.reflect.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.level.block.Blocks;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.block.client.*;
import org.ae2ts.ae2ts.hollow.*;
import com.mojang.blaze3d.vertex.*;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Real GL uploads, exact old mesh index counts and allocation comparisons; no FPS claim. */
public final class RendererPerformanceChecks {
    static volatile long sink;
    static Object field(Class<?> type,String name,Object instance)throws Exception{var f=type.getDeclaredField(name);f.setAccessible(true);return f.get(instance);}
    static void check(boolean ok,String text,StringBuilder report){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
    public static void run(StringBuilder report)throws Exception{
        verifyTimeFrameBudget(report);verifySpatialVisibility(report);verifyHollow(report);benchmarkVisibility(report);benchmarkLinkPoses(report);
    }
    static void verifyTimeFrameBudget(StringBuilder report)throws Exception{
        var renderer=new TimeCubeAnimationRenderer(null);var prepare=TimeCubeAnimationRenderer.class.getDeclaredMethod("prepareRings");prepare.setAccessible(true);
        TimeCubeAnimationRenderer.beginFrame();prepare.invoke(renderer);
        Object pending=field(TimeCubeAnimationRenderer.class,"pendingRings",renderer);
        // Remaining elements cannot be consumed here; compare cached face totals before and after repeated calls.
        int before=((List<?>)field(TimeCubeAnimationRenderer.class,"upper",renderer)).size()+((List<?>)field(TimeCubeAnimationRenderer.class,"lower",renderer)).size();
        for(int i=0;i<20;i++)prepare.invoke(renderer);
        int after=((List<?>)field(TimeCubeAnimationRenderer.class,"upper",renderer)).size()+((List<?>)field(TimeCubeAnimationRenderer.class,"lower",renderer)).size();
        check(before==after&&pending==field(TimeCubeAnimationRenderer.class,"pendingRings",renderer),"Twenty same-frame time-array calls share one preparation budget",report);
    }
    static void verifySpatialVisibility(StringBuilder report){
        var mc=Minecraft.getInstance();var origin=new BlockPos(1200,150,1200);var state=AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState();
        var port=AccessPortRegistration.ENTITY.get().create(origin,state);port.setLevel(mc.level);var tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("SpatialVisualFormed",true);tag.putLong("SpatialVisualStart",0);port.loadWithComponents(tag,mc.level.registryAccess());
        SpatialMovingStructure.track(port,true);
        for(var cell:org.ae2ts.ae2ts.spatial.SpatialStructure.cells())if(!SpatialMovingStructure.hides(origin.offset(cell.offset()),cell.block().defaultBlockState()))throw new AssertionError("Spatial hidden geometry changed");
        check(SpatialMovingStructure.showsPort(origin)&&!SpatialMovingStructure.hides(origin,state),"Spatial primitive snapshot preserves every shell cell and visible port",report);
        SpatialMovingStructure.track(port,false);
        check(!SpatialMovingStructure.hides(origin.offset(org.ae2ts.ae2ts.spatial.SpatialStructure.cells().getFirst().offset()),org.ae2ts.ae2ts.spatial.SpatialStructure.cells().getFirst().block().defaultBlockState()),"Spatial unready snapshot restores shell",report);
    }
    static int oldIndices(HollowBlueprint plan,List<HollowStructure.Cell> cells){
        var states=new HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();for(var c:cells)states.put(new BlockPos(plan==HollowBlueprint.legacy()?c.x():-c.x(),c.y()-plan.centerY(),c.depth()-plan.centerDepth()),c.block().defaultBlockState());
        var view=new net.minecraft.world.level.BlockGetter(){
            public net.minecraft.world.level.block.state.BlockState getBlockState(BlockPos p){return states.getOrDefault(p,Blocks.AIR.defaultBlockState());}
            public net.minecraft.world.level.material.FluidState getFluidState(BlockPos p){return getBlockState(p).getFluidState();}
            public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos p){return null;}
            public int getMinBuildHeight(){return -plan.centerY();}public int getHeight(){return plan.height();}
        };
        int quads=0;var random=net.minecraft.util.RandomSource.create(42);
        for(var e:states.entrySet()){
            var p=e.getKey();var state=e.getValue();var model=Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
            var data=model instanceof ConstraintCubeClient.ConnectedModel c?c.connections(view,p,state,ModelData.EMPTY):ModelData.EMPTY;
            for(var face:Direction.values())if(!states.containsKey(p.relative(face))){random.setSeed(42);quads+=model.getQuads(state,face,random,data,HollowMaterial.TYPE).size();}
        }
        return quads*6;
    }
    static void verifyHollow(StringBuilder report)throws Exception{
        verifyHollow(HollowBlueprint.legacy(),report);
        verifyHollow(HollowBlueprint.open(),report);
    }
    static void verifyHollow(HollowBlueprint plan,StringBuilder report)throws Exception{
        var prepare=HollowRenderer.class.getDeclaredMethod("prepare",HollowBlueprint.class);prepare.setAccessible(true);
        var cache=prepare.invoke(null,plan);
        var meshes=(List<?>)field(cache.getClass(),"meshes",cache);int frames=0;long max=0,total=0;
        do{
            HollowRenderer.frame(null);int before=meshes.size();long start=System.nanoTime();prepare.invoke(null,plan);long elapsed=System.nanoTime()-start;max=Math.max(max,elapsed);total+=elapsed;
            check(meshes.size()-before<=1,"At most one hollow GPU upload per frame "+frames,report);
            int count=meshes.size();Object pending=field(cache.getClass(),"pending",cache);
            for(int i=0;i<10;i++)prepare.invoke(null,plan);
            if(meshes.size()!=count||pending!=field(cache.getClass(),"pending",cache))throw new AssertionError("Hollow same-frame budget multiplied");
            if(++frames>3000)throw new AssertionError("Hollow preparation stalled");
        }while(meshes.size()<plan.pieces().size());
        var pieces=plan.pieces();int indices=0;
        for(int i=0;i<pieces.size();i++){int actual=(int)field(VertexBuffer.class,"indexCount",meshes.get(i));int expected=oldIndices(plan,pieces.get(i));if(actual!=expected)throw new AssertionError("GPU geometry mismatch "+i+": "+actual+" != "+expected);indices+=actual;}
        check(indices>0,"All "+pieces.size()+" incremental GPU meshes match original face counts ("+indices+" indices)",report);
        report.append(String.format(Locale.ROOT,"MEASURE hollow preparation: %d frames, total %.3f ms, largest chunk %.3f ms (includes GL upload/JIT)\n",frames,total/1e6,max/1e6));
        var mc=Minecraft.getInstance();var renderer=new HollowRenderer(null);var origin=new BlockPos(1700,150,1700);
        for(var facing:Direction.Plane.HORIZONTAL){
            var state=GeometricDeconstructionCubeRegistration.BLOCK.get().defaultBlockState().setValue(HollowBlock.FACING,facing);var be=new HollowBlockEntity(origin,state);be.setLevel(mc.level);
            var tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("Formed",true);tag.putBoolean("LegacyCube",plan==HollowBlueprint.legacy());tag.putLong("VisualStart",0);be.handleUpdateTag(tag,mc.level.registryAccess());
            renderer.render(be,0,new PoseStack(),mc.renderBuffers().bufferSource(),15728880,0);
            for(var cells:pieces)for(var c:cells)if(!HollowRenderer.hides(c.at(origin,facing),c.block().defaultBlockState()))throw new AssertionError("Hollow visibility changed "+facing);
        }
        check(true,"All four hollow orientations render and retain exact hidden cells",report);
    }
    static void benchmarkVisibility(StringBuilder report){
        var bean=(com.sun.management.ThreadMXBean)java.lang.management.ManagementFactory.getThreadMXBean();bean.setThreadAllocatedMemoryEnabled(true);
        var positions=new BlockPos[8192];for(int i=0;i<positions.length;i++)positions[i]=new BlockPos(10000+i%128,130+i%16,12000+i/128);
        var state=Blocks.STONE.defaultBlockState();var boxed=new HashMap<Long,net.minecraft.world.level.block.state.BlockState>();var sections=new HashSet<Long>();
        var primitive=new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<net.minecraft.world.level.block.state.BlockState>();var primitiveSections=new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        for(int i=0;i<positions.length;i++)if(i%2==0){var p=positions[i];boxed.put(p.asLong(),state);sections.add(SectionPos.asLong(p));primitive.put(p.asLong(),state);primitiveSections.add(SectionPos.asLong(p));}
        // Same hot methods as terrain compilation, with allocation count covering two million queries.
        for(int mode=0;mode<3;mode++){
            for(int i=0;i<100000;i++){var p=positions[i&8191];if(mode==0){if(sections.contains(SectionPos.asLong(p))&&boxed.get(p.asLong())==state)sink++;}else if(mode==1){if(primitiveSections.contains(SectionPos.asLong(p))&&primitive.get(p.asLong())==state)sink++;}else if(TimeArrayMovingRings.hides(p,state)||SpatialMovingStructure.hides(p,state)||HollowRenderer.hides(p,state))sink++;}
            long thread=Thread.currentThread().threadId(),bytes=bean.getThreadAllocatedBytes(thread),start=System.nanoTime();
            for(int i=0;i<2000000;i++){var p=positions[i&8191];if(mode==0){if(sections.contains(SectionPos.asLong(p))&&boxed.get(p.asLong())==state)sink++;}else if(mode==1){if(primitiveSections.contains(SectionPos.asLong(p))&&primitive.get(p.asLong())==state)sink++;}else if(TimeArrayMovingRings.hides(p,state)||SpatialMovingStructure.hides(p,state)||HollowRenderer.hides(p,state))sink++;}
            report.append(String.format(Locale.ROOT,"MEASURE %s: %.3f ms, %.3f bytes/query\n",mode==0?"boxed reference lookup":mode==1?"primitive equivalent lookup, identical hit/miss data":"three production primitive visibility lookups, outside structures",(System.nanoTime()-start)/1e6,(bean.getThreadAllocatedBytes(thread)-bytes)/2000000.0));
        }
    }
    public static void afterReload(StringBuilder report)throws Exception{verifyHollow(report);}
    static void benchmarkLinkPoses(StringBuilder report){
        var links=HollowBlueprint.legacy().links();var cached=links.stream().map(HollowMotion.LinkPose::new).toList();
        var inner=new org.joml.Matrix4f();var old=new org.joml.Matrix4f();var next=new org.joml.Matrix4f();
        for(int t=0;t<=600;t++){
            HollowMotion.inner(t*.1,inner);
            for(int i=0;i<links.size();i++){
                HollowMotion.link(links.get(i),inner,old);cached.get(i).matrix(inner,next);
                if(!old.equals(next,0.0001f))throw new AssertionError("Link matrix changed at "+t+"/"+i);
            }
        }
        check(true,"Reusable link poses match original 601 cycle samples x 24 links",report);
        var bean=(com.sun.management.ThreadMXBean)java.lang.management.ManagementFactory.getThreadMXBean();bean.setThreadAllocatedMemoryEnabled(true);
        for(int mode=0;mode<2;mode++){
            for(int t=0;t<2000;t++){HollowMotion.inner(t*.013,inner);for(int i=0;i<links.size();i++){if(mode==0)HollowMotion.link(links.get(i),inner,next);else cached.get(i).matrix(inner,next);}sink+=(long)next.m00();}
            long thread=Thread.currentThread().threadId(),bytes=bean.getThreadAllocatedBytes(thread),start=System.nanoTime();
            for(int t=0;t<10000;t++){HollowMotion.inner(t*.013,inner);for(int i=0;i<links.size();i++){if(mode==0)HollowMotion.link(links.get(i),inner,next);else cached.get(i).matrix(inner,next);}sink+=(long)next.m00();}
            report.append(String.format(Locale.ROOT,"MEASURE %s 24-link transforms: %.3f ms/10000 frames, %.3f bytes/frame\n",mode==0?"original":"reused",(System.nanoTime()-start)/1e6,(bean.getThreadAllocatedBytes(thread)-bytes)/10000.0));
        }
    }
}
