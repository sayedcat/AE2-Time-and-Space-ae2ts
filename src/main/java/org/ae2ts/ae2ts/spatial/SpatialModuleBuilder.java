package org.ae2ts.ae2ts.spatial;

import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import org.ae2ts.ae2ts.block.*;

public final class SpatialModuleBuilder {
    public static boolean build(ServerPlayer player,AccessPortBlockEntity port){
        var level=player.serverLevel();var origin=port.getBlockPos();
        if(port.getLevel()!=level||!port.isSpatialPort()||port.isRemoved()||level.getBlockEntity(origin)!=port
                ||player.distanceToSqr(origin.getCenter())>64||!SpatialAccess.mayEdit(player,origin))return false;
        var cells=new ArrayList<SpatialStructure.Cell>();
        for(var offset:SpatialStructure.patternOffsets())cells.add(new SpatialStructure.Cell(offset,AeUnitRegistration.SPACETIME_PATTERN.block().get()));
        cells.addAll(SpatialStructure.optionalCells());
        var missing=new ArrayList<SpatialStructure.Cell>();var needs=new LinkedHashMap<Item,Integer>();
        BuildObstructionNetwork.clear(player);
        for(var cell:cells){
            var pos=origin.offset(cell.offset());
            if(level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos)||!level.hasChunkAt(pos))return false;
            var state=level.getBlockState(pos);
            if(state.is(cell.block())||SpatialStructure.optionalCells().contains(cell)&&SpatialStructure.optionalMatches(cell,state.getBlock()))continue;
            if(!state.isAir()||!SpatialAccess.mayEdit(player,pos)){BuildObstructionNetwork.blocked(player,pos,cell.block());return false;}
            missing.add(cell);needs.merge(cell.block().asItem(),1,Integer::sum);
        }
        try(var materials=SchedulerMaterials.reserveInventory(player,needs)){
            if(materials==null)return false;
            int placed=0;
            for(var cell:missing){
                var pos=origin.offset(cell.offset());
                if(!level.getBlockState(pos).isAir()||!SpatialAccess.mayEdit(player,pos)
                        ||!level.setBlock(pos,cell.block().defaultBlockState(),3)||!level.getBlockState(pos).is(cell.block()))break;
                placed++;materials.placed(cell.block().asItem());
            }
            player.getInventory().setChanged();port.spatial().invalidate();port.spatial().refresh();
            player.displayClientMessage(Component.translatable("message.ae2ts.spatial.modules_built",placed),true);
            return placed==missing.size();
        }
    }
    private SpatialModuleBuilder(){}
}
