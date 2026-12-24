package org.ae2ts.ae2ts.cosmiceye;

import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import org.ae2ts.ae2ts.block.*;

public final class CosmicEyeOperations {
    public static boolean build(ServerPlayer player,CosmicEyeBlockEntity eye){
        var level=player.serverLevel();var origin=eye.getBlockPos();
        if(eye.getLevel()!=level||eye.isRemoved()||!SpatialAccess.mayEdit(player,origin)||!CosmicEyeStructure.loaded(level,origin))return false;
        BuildObstructionNetwork.clear(player);
        if(eye.getBlockState().getValue(CosmicEyeBlock.FACING)!=net.minecraft.core.Direction.UP){
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("gui.ae2ts.cosmic_eye.up"),true);return false;
        }
        var missing=new ArrayList<CosmicEyeStructure.Cell>();var needs=new LinkedHashMap<Item,Integer>();
        for(var c:CosmicEyeStructure.cells()){
            var pos=c.at(origin);
            if(!level.getWorldBorder().isWithinBounds(pos)||!SpatialAccess.mayEdit(player,pos))return false;
            var state=level.getBlockState(pos);if(state.is(c.block()))continue;
            if(!state.isAir()){BuildObstructionNetwork.blocked(player,pos,c.block());return false;}
            missing.add(c);needs.merge(c.block().asItem(),1,Integer::sum);
        }
        try(var materials=SchedulerMaterials.reserve(player,needs,true)){
            if(materials==null)return false;
            int placed=0;
            for(var c:missing){
                var item=c.block().asItem();
                if(materials.available(item)<=0)continue;
                var pos=c.at(origin);
                if(!level.getBlockState(pos).isAir()||!SpatialAccess.mayEdit(player,pos)||!level.setBlock(pos,c.state(),3)||!level.getBlockState(pos).is(c.block()))break;
                placed++;materials.placed(c.block().asItem());
            }
            player.getInventory().setChanged();eye.invalidate();
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.ae2ts.cosmic_eye.built",placed),false);
            return placed>0||missing.isEmpty();
        }
    }
    public static boolean dismantle(ServerPlayer player,CosmicEyeBlockEntity eye){
        if(eye==null||eye.isRemoved()||eye.getLevel()!=player.level()||!SpatialAccess.mayEdit(player,eye.getBlockPos())||!CosmicEyeStructure.loaded(player.level(),eye.getBlockPos()))return false;
        var level=player.serverLevel();var targets=new ArrayList<net.minecraft.core.BlockPos>();
        for(var c:CosmicEyeStructure.cells()){
            if(c.core())continue;var pos=c.at(eye.getBlockPos());
            if(!level.getBlockState(pos).is(c.block()))continue;
            if(!SpatialAccess.mayEdit(player,pos))return false;targets.add(pos);
        }
        eye.invalidate();
        for(var pos:targets)level.destroyBlock(pos,true,player);
        return true;
    }
    private CosmicEyeOperations(){}
}
