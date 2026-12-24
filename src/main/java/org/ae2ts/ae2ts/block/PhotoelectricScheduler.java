package org.ae2ts.ae2ts.block;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import org.ae2ts.ae2ts.block.*;

public final class PhotoelectricScheduler {
    public static boolean build(ServerPlayer player,BlockPos core){
        var level=player.serverLevel();var state=level.getBlockState(core);
        if(!state.is(org.ae2ts.ae2ts.Ae2ts.PHOTOELECTRIC_IRRADIATION_CONTROLLER.get())||!SpatialAccess.mayEdit(player,core))return false;
        var facing=state.getValue(PhotoelectricIrradiationControllerBlock.FACING);BuildObstructionNetwork.clear(player);
        if(!PhotoelectricStructure.loaded(level,core,facing)){
            player.displayClientMessage(Component.translatable("message.ae2ts.photoelectric.space"),true);return false;
        }
        for(var pos:PhotoelectricStructure.aperture(core,facing))if(!level.getBlockState(pos).isAir()){
            BuildObstructionNetwork.blocked(player,pos,Blocks.AIR);return false;
        }
        var missing=new ArrayList<PhotoelectricStructure.Cell>();var needs=new LinkedHashMap<Item,Integer>();
        for(var cell:PhotoelectricStructure.cells()){
            var pos=cell.at(core,facing);var current=level.getBlockState(pos);
            if(current.is(cell.block()))continue;
            if(!current.isAir()){BuildObstructionNetwork.blocked(player,pos,cell.block());return false;}
            if(!SpatialAccess.mayEdit(player,pos))return false;
            missing.add(cell);needs.merge(cell.block().asItem(),1,Integer::sum);
        }
        try(var materials=SchedulerMaterials.reserve(player,needs,false)){
            if(materials==null)return false;
            // Extraction callbacks may change the world. Recheck the core and opening before any placement.
            if(!level.getBlockState(core).equals(state)||!PhotoelectricStructure.loaded(level,core,facing))return false;
            for(var pos:PhotoelectricStructure.aperture(core,facing))if(!level.getBlockState(pos).isAir()){
                BuildObstructionNetwork.blocked(player,pos,Blocks.AIR);return false;
            }
            int placed=0;
            for(var cell:missing){
                var pos=cell.at(core,facing);
                if(!level.getBlockState(pos).isAir()){BuildObstructionNetwork.blocked(player,pos,cell.block());break;}
                if(!SpatialAccess.mayEdit(player,pos)||!level.setBlock(pos,cell.block().defaultBlockState(),3)||!level.getBlockState(pos).is(cell.block()))break;
                placed++;materials.placed(cell.block().asItem());
            }
            player.getInventory().setChanged();
            boolean formed=PhotoelectricStructure.matches(level,core,facing);
            player.displayClientMessage(Component.translatable("message.ae2ts.photoelectric.built",placed,Component.translatable("message.ae2ts.photoelectric."+(formed?"formed":"incomplete"))),false);
            return formed;
        }
    }
    private PhotoelectricScheduler(){}
}
