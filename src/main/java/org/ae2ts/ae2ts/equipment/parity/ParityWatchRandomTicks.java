package org.ae2ts.ae2ts.equipment.parity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;

public final class ParityWatchRandomTicks {
    public static void tick(ServerLevel level,LevelChunk chunk,int speed){
        if(speed<=0)return;
        var control=ParityWatchAreas.get(level);var dim=level.dimension().location();
        // Targeted sampling stays separate from section-wide random acceleration.
        // Match vanilla's speed/4096 chance per block, without ticking unloaded chunks.
        for(var target:control.targets(dim,chunk.getPos()).entrySet()){
            var pos=target.getKey();if(level.getBlockEntity(pos)!=null)continue;
            int covered=control.randomRate(level,pos);
            for(int pass=covered;pass<target.getValue();pass++)for(int i=0;i<speed;i++){
                if(level.random.nextInt(4096)!=0)continue;
                var state=level.getBlockState(pos);
                if(state.isRandomlyTicking()){
                    if(state.getBlock() instanceof org.ae2ts.ae2ts.crystal.SpatialMotherRockBlock)org.ae2ts.ae2ts.crystal.SpatialMotherRockBlock.naturalTick(level,pos,()->state.randomTick(level,pos,level.random));
                    else state.randomTick(level,pos,level.random);
                }
            }
        }
        int globalRate=ParityWatchAreas.RANDOM_RATES[control.randomPreset()];
        var areas=control.areas(dim);if(globalRate==1&&areas.isEmpty())return;
        int x=chunk.getPos().getMinBlockX(),z=chunk.getPos().getMinBlockZ();
        for(int section=0;section<chunk.getSections().length;section++){
            var blocks=chunk.getSection(section);if(!blocks.isRandomlyTicking())continue;
            int y=chunk.getSectionYFromSectionIndex(section)<<4;
            var sectionAreas=new java.util.ArrayList<ParityWatchAreas.Area>();
            int max=globalRate;
            for(var area:areas)if(area.min().getX()<=x+15&&area.max().getX()>=x&&area.min().getZ()<=z+15&&area.max().getZ()>=z&&area.min().getY()<=y+15&&area.max().getY()>=y){max=Math.max(max,area.rate());sectionAreas.add(area);}
            for(int pass=1;pass<max;pass++)for(int i=0;i<speed;i++){
                BlockPos pos=level.getBlockRandomPos(x,y,z,15);
                int rate=globalRate;
                for(var area:sectionAreas)if(area.contains(pos))rate=Math.max(rate,area.rate());
                if(rate<=pass)continue;
                var state=level.getBlockState(pos);
                if(state.isRandomlyTicking()){
                    if(state.getBlock() instanceof org.ae2ts.ae2ts.crystal.SpatialMotherRockBlock)org.ae2ts.ae2ts.crystal.SpatialMotherRockBlock.naturalTick(level,pos,()->state.randomTick(level,pos,level.random));
                    else state.randomTick(level,pos,level.random);
                }
                var fluid=level.getFluidState(pos);if(fluid.isRandomlyTicking())fluid.randomTick(level,pos,level.random);
            }
        }
    }
    private ParityWatchRandomTicks(){}
}
