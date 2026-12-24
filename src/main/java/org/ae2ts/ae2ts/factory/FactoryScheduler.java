package org.ae2ts.ae2ts.factory;

import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import org.ae2ts.ae2ts.block.*;

public final class FactoryScheduler {
    public static boolean build(ServerPlayer player,FactoryBlockEntity factory){
        if(!SpatialAccess.mayEdit(player,factory.getBlockPos()))return false;
        BuildObstructionNetwork.clear(player);var level=player.serverLevel();
        var missing=new ArrayList<FactoryStructure.Cell>();var needs=new LinkedHashMap<Item,Integer>();
        for(var cell:FactoryStructure.buildCells(level,factory.getBlockPos(),factory.facing())){
            var pos=cell.at(factory.getBlockPos(),factory.facing());
            String error=level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos)?"bounds":!level.hasChunkAt(pos)?"unloaded":null;
            if(error!=null){player.displayClientMessage(Component.translatable("message.ae2ts.factory."+error,pos.toShortString()),true);return false;}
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
                var pos=cell.at(factory.getBlockPos(),factory.facing());
                if(!level.getBlockState(pos).isAir()){BuildObstructionNetwork.blocked(player,pos,cell.block());break;}
                if(!SpatialAccess.mayEdit(player,pos)||!level.setBlock(pos,cell.block().defaultBlockState(),3)||!level.getBlockState(pos).is(cell.block()))break;
                placed++;materials.placed(cell.block().asItem());
            }
            player.getInventory().setChanged();factory.invalidate();factory.formed();
            factory.refreshProviders();
            player.displayClientMessage(Component.translatable("message.ae2ts.factory.built",placed),false);
            return placed==missing.size();
        }
    }
    private FactoryScheduler(){}
}
