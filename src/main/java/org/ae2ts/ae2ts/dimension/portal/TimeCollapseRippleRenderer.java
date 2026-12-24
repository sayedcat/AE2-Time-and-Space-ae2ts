package org.ae2ts.ae2ts.dimension.portal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Small cached mesh on existing exposed block tops; never creates particles or loads chunks. */
final class TimeCollapseRippleRenderer {
    private record Tile(double x,double y,double z,double width,double depth) {}
    private record Terrain(Level level,long tick,List<Tile> tiles) {}
    private static final Map<TimeCollapsePortalBlockEntity,Terrain> CACHE=new WeakHashMap<>();
    private static List<Tile> collect(TimeCollapsePortalBlockEntity field) {
        Level level=field.getLevel();long now=level.getGameTime();
        Terrain cached=CACHE.get(field);
        if(cached!=null && cached.level()==level && now>=cached.tick() && now-cached.tick()<20) return cached.tiles();
        var tiles=new ArrayList<Tile>();var origin=field.getBlockPos();
        for(int x=-3;x<=3;x++) for(int z=-3;z<=3;z++) for(int y=-8;y<0;y++) {
            BlockPos pos=origin.offset(x,y,z);
            if(!level.hasChunkAt(pos) || !TimeCollapseGroundRipples.eligible(origin,pos,TimeCollapsePortalBlockEntity.RADIUS)) continue;
            var state=level.getBlockState(pos);
            if(state.isAir() || level.getBlockState(pos.above()).isFaceSturdy(level,pos.above(),Direction.DOWN)) continue;
            for(AABB box:state.getCollisionShape(level,pos).toAabbs()) {
                // Clip the existing collision top to its own block footprint.
                double minX=Math.max(0,box.minX),maxX=Math.min(1,box.maxX);
                double minZ=Math.max(0,box.minZ),maxZ=Math.min(1,box.maxZ);
                if(maxX>minX && maxZ>minZ)
                    tiles.add(new Tile(x-.5+minX,y-.5+box.maxY+.003,z-.5+minZ,maxX-minX,maxZ-minZ));
            }
        }
        CACHE.put(field,new Terrain(level,now,List.copyOf(tiles)));
        return tiles;
    }
    static void render(TimeCollapsePortalBlockEntity field,double radius,float partial,PoseStack.Pose pose,VertexConsumer out) {
        double seconds=(field.getLevel().getGameTime()+partial)/20.0;
        for(Tile tile:collect(field)) {
            int nx=Math.max(1,(int)Math.ceil(tile.width()*8)), nz=Math.max(1,(int)Math.ceil(tile.depth()*8));
            double dx=tile.width()/nx,dz=tile.depth()/nz;
            for(int ix=0;ix<nx;ix++) for(int iz=0;iz<nz;iz++) {
                double x=tile.x()+ix*dx,z=tile.z()+iz*dz,y=tile.y();
                double a=TimeCollapseGroundRipples.strength(x,y,z,radius,seconds);
                double b=TimeCollapseGroundRipples.strength(x,y,z+dz,radius,seconds);
                double c=TimeCollapseGroundRipples.strength(x+dx,y,z+dz,radius,seconds);
                double d=TimeCollapseGroundRipples.strength(x+dx,y,z,radius,seconds);
                if(Math.max(Math.max(a,b),Math.max(c,d))<.008) continue;
                vertex(out,pose,x,y,z,a);vertex(out,pose,x,y,z+dz,b);
                vertex(out,pose,x+dx,y,z+dz,c);vertex(out,pose,x+dx,y,z,d);
            }
        }
    }
    private static void vertex(VertexConsumer out,PoseStack.Pose pose,double x,double y,double z,double strength) {
        out.addVertex(pose,(float)x,(float)y,(float)z).setColor(184,231,252,(int)(strength*220));
    }
    private TimeCollapseRippleRenderer() {}
}
