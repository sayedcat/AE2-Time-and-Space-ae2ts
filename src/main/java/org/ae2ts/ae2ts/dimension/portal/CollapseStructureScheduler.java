package org.ae2ts.ae2ts.dimension.portal;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import org.ae2ts.ae2ts.block.*;

public final class CollapseStructureScheduler {
    public static boolean build(ServerPlayer player,BlockPos center){
        var level=player.serverLevel();
        if(!level.hasChunkAt(center)||!level.getBlockState(center).is(LuxCrystalBlockRegistration.BLOCK.get())
                ||!SpatialAccess.mayEdit(player,center))return false;
        BuildObstructionNetwork.clear(player);
        var missing=new ArrayList<BlockPos>();var needs=new LinkedHashMap<Item,Integer>();
        for(var offset:TimeCollapsePortalStructure.OFFSETS){
            var pos=center.offset(offset);var expected=TimeCollapsePortalStructure.expected(offset);
            String error=level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos)?"bounds":!level.hasChunkAt(pos)?"unloaded":null;
            if(error!=null){player.displayClientMessage(Component.translatable("message.ae2ts.array."+error,pos.toShortString()),true);return false;}
            if(level.getBlockState(pos).equals(expected))continue;
            if(!level.getBlockState(pos).isAir()){BuildObstructionNetwork.blocked(player,pos,expected.getBlock());return false;}
            if(!SpatialAccess.mayEdit(player,pos))return false;
            missing.add(offset);needs.merge(expected.getBlock().asItem(),1,Integer::sum);
        }
        try(var materials=SchedulerMaterials.reserve(player,needs,false)){
            if(materials==null)return false;
            int placed=0;
            for(var offset:missing){
                var pos=center.offset(offset);var expected=TimeCollapsePortalStructure.expected(offset);
                if(!level.getBlockState(pos).isAir()){BuildObstructionNetwork.blocked(player,pos,expected.getBlock());break;}
                if(!SpatialAccess.mayEdit(player,center)||!level.getBlockState(center).is(LuxCrystalBlockRegistration.BLOCK.get())
                        ||!SpatialAccess.mayEdit(player,pos)||!level.setBlock(pos,expected,3)||!level.getBlockState(pos).equals(expected))break;
                placed++;materials.placed(expected.getBlock().asItem());
            }
            player.displayClientMessage(Component.translatable("message.ae2ts.scheduler.collapse_built",placed),false);
            return placed==missing.size();
        }
    }
    private CollapseStructureScheduler(){}
}
