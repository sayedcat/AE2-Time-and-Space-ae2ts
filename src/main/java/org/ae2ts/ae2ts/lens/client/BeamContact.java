package org.ae2ts.ae2ts.lens.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class BeamContact {
    public static Vec3 hit(Level level,BlockPos target,Vec3 from,Direction direction){
        if(!level.hasChunkAt(target))return null;
        var state=level.getBlockState(target);
        if(state.isAir())return null;
        var axis=Vec3.atLowerCornerOf(direction.getNormal());
        var shape=state.getShape(level,target,CollisionContext.empty());
        var hit=shape.clip(from,from.add(axis.scale(2)),target);
        return hit==null?null:hit.getLocation();
    }
    private BeamContact(){}
}
