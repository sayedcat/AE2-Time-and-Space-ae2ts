package org.ae2ts.ae2ts.hollow;

import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import org.ae2ts.ae2ts.block.*;

public final class HollowScheduler {
    public static boolean build(ServerPlayer player,HollowBlockEntity hollow){
        if(!SpatialAccess.mayEdit(player,hollow.getBlockPos()))return false;
        BuildObstructionNetwork.clear(player);var level=player.serverLevel();
        if(!HollowStructure.loaded(level,hollow.getBlockPos(),hollow.facing())){
            player.displayClientMessage(Component.translatable("message.ae2ts.hollow.unloaded",hollow.getBlockPos().toShortString()),true);return false;
        }
        for(int y=0;y<49;y++)for(int d=0;d<49;d++)for(int x=-24;x<=24;x++){
            var checkedPos=new HollowStructure.Cell(x,y,d,Blocks.AIR).at(hollow.getBlockPos(),hollow.facing());
            if(!level.getWorldBorder().isWithinBounds(checkedPos)){player.displayClientMessage(Component.translatable("message.ae2ts.hollow.bounds",checkedPos.toShortString()),true);return false;}
            var expected=HollowStructure.expected(x,y,d);if(expected!=Blocks.AIR)continue;
            var pos=new HollowStructure.Cell(x,y,d,Blocks.AIR).at(hollow.getBlockPos(),hollow.facing());
            if(!level.getBlockState(pos).isAir()){BuildObstructionNetwork.blocked(player,pos,Blocks.AIR);return false;}
        }
        var missing=new ArrayList<HollowStructure.Cell>();var needs=new LinkedHashMap<Item,Integer>();
        for(var cell:HollowStructure.buildCells(level,hollow.getBlockPos(),hollow.facing())){
            var pos=cell.at(hollow.getBlockPos(),hollow.facing());
            String error=level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos)?"bounds":!level.hasChunkAt(pos)?"unloaded":null;
            if(error!=null){player.displayClientMessage(Component.translatable("message.ae2ts.hollow."+error,pos.toShortString()),true);return false;}
            var state=level.getBlockState(pos);
            if(cell.block()==Blocks.AIR?state.isAir():state.is(cell.block()))continue;
            if(!state.isAir()){BuildObstructionNetwork.blocked(player,pos,cell.block());return false;}
            if(!SpatialAccess.mayEdit(player,pos))return false;
            missing.add(cell);needs.merge(cell.block().asItem(),1,Integer::sum);
        }
        try(var materials=SchedulerMaterials.reserve(player,needs,false)){
            if(materials==null)return false;
            int placed=0;
            for(var cell:missing){
                var pos=cell.at(hollow.getBlockPos(),hollow.facing());
                if(!level.getBlockState(pos).isAir()){BuildObstructionNetwork.blocked(player,pos,cell.block());break;}
                if(!SpatialAccess.mayEdit(player,pos)||!level.setBlock(pos,cell.block().defaultBlockState(),3)||!level.getBlockState(pos).is(cell.block()))break;
                placed++;materials.placed(cell.block().asItem());
            }
            player.getInventory().setChanged();hollow.invalidate();hollow.formed();
            hollow.refreshProviders();
            player.displayClientMessage(Component.translatable("message.ae2ts.hollow.built",placed),false);
            return placed==missing.size();
        }
    }
    private HollowScheduler(){}
}
