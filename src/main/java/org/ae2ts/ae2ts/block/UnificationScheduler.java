package org.ae2ts.ae2ts.block;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import org.ae2ts.ae2ts.block.*;

public final class UnificationScheduler {
    public static boolean build(ServerPlayer player,BlockPos core){
        var level=player.serverLevel();var state=level.getBlockState(core);
        if(!state.is(UnificationSquareControllerRegistration.BLOCK.get())||!SpatialAccess.mayEdit(player,core))return false;
        var facing=net.minecraft.core.Direction.NORTH;BuildObstructionNetwork.clear(player);
        if(!loaded(level,core)){
            player.displayClientMessage(Component.translatable("message.ae2ts.photoelectric.space"),true);return false;
        }
        for(var pos:java.util.List.<BlockPos>of())if(!level.getBlockState(pos).isAir()){
            BuildObstructionNetwork.blocked(player,pos,Blocks.AIR);return false;
        }
        var missing=new ArrayList<UnificationStructure.Cell>();var needs=new LinkedHashMap<Item,Integer>();
        for(var cell:UnificationStructure.cells().stream().filter(c->!c.core()).toList()){
            var pos=core.offset(cell.pos()).offset(0,-10,0);var current=level.getBlockState(pos);
            if(current.is(cell.block()))continue;
            if(!current.isAir()){BuildObstructionNetwork.blocked(player,pos,cell.block());return false;}
            if(!SpatialAccess.mayEdit(player,pos))return false;
            missing.add(cell);needs.merge(cell.block().asItem(),1,Integer::sum);
        }
        try(var materials=SchedulerMaterials.reserve(player,needs,false)){
            if(materials==null)return false;
            // Extraction callbacks may change the world. Recheck the core and opening before any placement.
            if(!level.getBlockState(core).equals(state)||!loaded(level,core))return false;
            for(var pos:java.util.List.<BlockPos>of())if(!level.getBlockState(pos).isAir()){
                BuildObstructionNetwork.blocked(player,pos,Blocks.AIR);return false;
            }
            int placed=0;
            for(var cell:missing){
                var pos=core.offset(cell.pos()).offset(0,-10,0);
                if(!level.getBlockState(pos).isAir()){BuildObstructionNetwork.blocked(player,pos,cell.block());break;}
                if(!SpatialAccess.mayEdit(player,pos)||!level.setBlock(pos,cell.block().defaultBlockState(),3)||!level.getBlockState(pos).is(cell.block()))break;
                placed++;materials.placed(cell.block().asItem());
            }
            player.getInventory().setChanged();
            boolean formed=level.getBlockEntity(core) instanceof UnificationControllerEntity entity && entity.refreshFormed();
            player.displayClientMessage(Component.literal("万物归一心结构：补建 "+placed+" 格，"+(formed?"基座完整":"基座未完成")),false);
            return formed;
        }
    }
    private static boolean loaded(net.minecraft.world.level.Level level,BlockPos core){for(var c:UnificationStructure.cells())if(!c.core()){var p=core.offset(c.pos()).offset(0,-10,0);if(level.isOutsideBuildHeight(p)||!level.getWorldBorder().isWithinBounds(p)||!level.hasChunkAt(p))return false;}return true;}
    private UnificationScheduler(){}
}


