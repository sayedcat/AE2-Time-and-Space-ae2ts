package org.ae2ts.ae2ts.spatial;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import org.ae2ts.ae2ts.block.*;

public final class SpatialScheduler {
    public static boolean build(ServerPlayer player,AccessPortBlockEntity port){
        if(!port.isSpatialPort()||!SpatialAccess.mayEdit(player,port.getBlockPos()))return false;
        BuildObstructionNetwork.clear(player);
        var level=player.serverLevel();var missing=new ArrayList<SpatialStructure.Cell>();var needs=new LinkedHashMap<Item,Integer>();
        for(var cell:SpatialStructure.constructionCells()) {
            var pos=port.getBlockPos().offset(cell.offset());String error=null;
            if(level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos))error="bounds";
            else if(!level.hasChunkAt(pos))error="unloaded";
            if(error!=null){player.displayClientMessage(Component.translatable("message.ae2ts.array."+error,pos.toShortString()),true);return false;}
            var state=level.getBlockState(pos);if(state.is(cell.block()))continue;
            if(!state.isAir()||!SpatialAccess.mayEdit(player,pos)){BuildObstructionNetwork.blocked(player,pos,cell.block());return false;}
            missing.add(cell);needs.merge(cell.block().asItem(),1,Integer::sum);
        }
        try(var materials=SchedulerMaterials.reserve(player,needs,false)){
            if(materials==null)return false;
            int placed=0;
            for(var cell:missing) {
                var pos=port.getBlockPos().offset(cell.offset());
                if(!level.getBlockState(pos).isAir()||!SpatialAccess.mayEdit(player,pos)||!level.setBlock(pos,cell.block().defaultBlockState(),3)||!level.getBlockState(pos).is(cell.block()))break;
                placed++;materials.placed(cell.block().asItem());
            }
            player.getInventory().setChanged();port.spatial().invalidate();port.spatial().refresh();
            player.displayClientMessage(Component.translatable("message.ae2ts.spatial.built",placed),false);
            return placed==missing.size();
        }
    }
    private SpatialScheduler(){}
}

