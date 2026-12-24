package org.ae2ts.ae2ts;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
import org.ae2ts.ae2ts.lens.*;
import org.ae2ts.ae2ts.lens.client.*;
import com.mojang.blaze3d.vertex.*;

public final class BeamContactClientChecks {
    public static void run(StringBuilder report){
        var level=Minecraft.getInstance().level;var origin=Minecraft.getInstance().player.blockPosition().above(20);
        for(var direction:Direction.values()){
            var axis=Vec3.atLowerCornerOf(direction.getNormal());var blocker=origin.relative(direction,3);
            var saved=level.getBlockState(blocker);level.setBlock(blocker,Blocks.STONE.defaultBlockState(),2);
            try{
                var state=LensRegistration.LENS.get().defaultBlockState().setValue(GravitationalLensBlock.LIGHT,15).setValue(GravitationalLensBlock.MOUNTED,false)
                        .setValue(GravitationalLensBlock.AXIS,direction.getAxis()==Direction.Axis.X?Direction.Axis.Z:Direction.Axis.X);
                var be=new LensBlockEntity(origin,state);be.setLevel(level);
                var tag=new net.minecraft.nbt.CompoundTag();var powers=new int[6];var lengths=new int[6];powers[direction.ordinal()]=15;lengths[direction.ordinal()]=2;
                tag.putIntArray("Powers",powers);tag.putIntArray("Lengths",lengths);be.loadWithComponents(tag,level.registryAccess());
                var vertices=new ArrayList<Vec3>();
                var consumer=(VertexConsumer)java.lang.reflect.Proxy.newProxyInstance(BeamContactClientChecks.class.getClassLoader(),new Class<?>[]{VertexConsumer.class},(proxy,method,args)->{
                    if(method.getName().equals("addVertex")&&args.length==4&&args[0] instanceof PoseStack.Pose)vertices.add(new Vec3(((Number)args[1]).doubleValue(),((Number)args[2]).doubleValue(),((Number)args[3]).doubleValue()));
                    return method.getReturnType()==VertexConsumer.class?proxy:null;
                });
                var renderer=new LensRenderer(null);
                renderer.render(be,0,new PoseStack(),type->consumer,15728880,0);
                double max=vertices.stream().mapToDouble(p->p.subtract(.5,.5,.5).dot(axis)).max().orElseThrow();
                if(Math.abs(max-2.5)>1e-5)throw new AssertionError("Beam does not meet actual face "+direction+": "+max);
                level.setBlock(blocker,Blocks.AIR.defaultBlockState(),2);vertices.clear();renderer.render(be,0,new PoseStack(),type->consumer,15728880,0);
                max=vertices.stream().mapToDouble(p->p.subtract(.5,.5,.5).dot(axis)).max().orElseThrow();
                if(Math.abs(max-2)>1e-5)throw new AssertionError("No blocker should not extend range "+direction+": "+max);
                report.append("PASS Actual emitted beam vertices meet opaque face, no-blocker range unchanged: ").append(direction).append('\n');
            }finally{level.setBlock(blocker,saved,2);}
        }
        var target=origin.below(3);var saved=level.getBlockState(target);
        try{
            level.setBlock(target,Blocks.STONE_SLAB.defaultBlockState(),2);
            var from=Vec3.atCenterOf(origin.below(2));var hit=BeamContact.hit(level,target,from,Direction.DOWN);
            if(hit==null||Math.abs(hit.y-(target.getY()+.5))>1e-6)throw new AssertionError("Slab contact must use half-height shape");
            level.setBlock(target,Blocks.STONE.defaultBlockState(),2);hit=BeamContact.hit(level,target,from,Direction.DOWN);
            if(hit==null||Math.abs(hit.y-(target.getY()+1))>1e-6)throw new AssertionError("Full cube contact");
            report.append("PASS Shared contact intersection uses actual slab and full-cube surfaces\n");
        }finally{level.setBlock(target,saved,2);}
    }
}
