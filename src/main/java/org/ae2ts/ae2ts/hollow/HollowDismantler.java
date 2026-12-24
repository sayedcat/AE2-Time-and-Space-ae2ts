package org.ae2ts.ae2ts.hollow;

import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.ae2ts.ae2ts.block.GeometricDeconstructionCubeRegistration;
import org.ae2ts.ae2ts.block.SpatialAccess;

public final class HollowDismantler {
    public static boolean dismantle(ServerPlayer player,HollowBlockEntity host){
        var level=host.getLevel();
        if(level==null||level.isClientSide||player.level()!=level||host.isRemoved()
                ||level.getBlockEntity(host.getBlockPos())!=host||!SpatialAccess.mayEdit(player,host.getBlockPos())
                ||!HollowStructure.loaded(level,host.getBlockPos(),host.facing()))return false;
        var targets=new ArrayList<BlockPos>();
        for(var cell:HollowStructure.allCells()){
            var pos=cell.at(host.getBlockPos(),host.facing());var state=level.getBlockState(pos);
            // Keep the one front-bottom controller; the central crystal drops normally.
            if(state.isAir()||state.is(GeometricDeconstructionCubeRegistration.BLOCK.get()))continue;
            if(!HollowStructure.matchesCell(level,host.getBlockPos(),host.facing(),cell))continue;
            if(!SpatialAccess.mayEdit(player,pos))return false;
            targets.add(pos);
        }
        if(targets.isEmpty())return false;
        host.dropPacked();
        for(var pos:targets)level.destroyBlock(pos,true,player);
        host.invalidate();host.formed();host.refreshProviders();
        return true;
    }
    private HollowDismantler(){}
}
