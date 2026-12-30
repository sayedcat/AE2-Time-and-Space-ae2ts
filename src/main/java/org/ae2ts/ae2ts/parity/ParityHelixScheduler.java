package org.ae2ts.ae2ts.parity;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import org.ae2ts.ae2ts.block.*;

public final class ParityHelixScheduler {
    public static boolean build(ServerPlayer player,BlockPos origin){
        var level=player.serverLevel();
        if(!level.getBlockState(origin).is(ParityLeftHelixHubRegistration.BLOCK.get())||!SpatialAccess.mayEdit(player,origin)||player.distanceToSqr(origin.getCenter())>64)return false;
        BuildObstructionNetwork.clear(player);
        if (ParityHelixStructure.loaded(level, origin)) {
            var obstruction = ParityHelixStructure.hubObstruction(level, origin);
            if (obstruction != null) {
                BuildObstructionNetwork.blocked(player, obstruction, net.minecraft.world.level.block.Blocks.AIR);
                return false;
            }
        }
        var missing=new ArrayList<ParityHelixStructure.Cell>();var needs=new LinkedHashMap<Item,Integer>();
        for(var cell:ParityHelixStructure.cells()){
            var pos=origin.offset(cell.offset());String error=null;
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
            for(var cell:missing){
                var pos=origin.offset(cell.offset());
                if(!level.getBlockState(pos).isAir()||!SpatialAccess.mayEdit(player,pos)||!level.setBlock(pos,cell.block().defaultBlockState(),3)||!level.getBlockState(pos).is(cell.block()))break;
                placed++;materials.placed(cell.block().asItem());
            }
            player.getInventory().setChanged();player.displayClientMessage(Component.translatable("message.ae2ts.parity_helix.built",placed),false);
            return placed==missing.size();
        }
    }
    private ParityHelixScheduler(){}
}
