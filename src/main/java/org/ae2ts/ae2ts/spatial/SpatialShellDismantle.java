package org.ae2ts.ae2ts.spatial;

import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.ae2ts.ae2ts.block.AccessPortBlockEntity;
import org.ae2ts.ae2ts.block.SpatialAccess;

public final class SpatialShellDismantle {
    public static boolean dismantle(ServerPlayer player,AccessPortBlockEntity port){
        var level=player.serverLevel();var origin=port.getBlockPos();
        if(port.getLevel()!=level||!port.isSpatialPort()||port.isRemoved()||level.getBlockEntity(origin)!=port
                ||player.distanceToSqr(origin.getCenter())>64||!SpatialAccess.mayEdit(player,origin)) {
            player.displayClientMessage(Component.translatable("message.ae2ts.spatial.dismantle_unavailable"),true);
            return false;
        }
        boolean wholeAreaLoaded=SpatialStructure.loaded(level,origin);
        var targets=new ArrayList<SpatialStructure.Cell>();
        for(var cell:SpatialStructure.cells()){
            var offset=cell.offset();
            if(Math.abs(offset.getX())<=1&&Math.abs(offset.getY())<=1&&Math.abs(offset.getZ())<=1)continue;
            var pos=origin.offset(offset);
            // The array spans dozens of chunks. Never load the entire structure just
            // because its controller button was pressed. Work only with chunks that
            // are already available and let the player repeat the action from other
            // loaded areas.
            if(!level.hasChunkAt(pos))continue;
            var state=level.getBlockState(pos);
            if(!state.is(cell.block()))continue;
            // The click is authorized at the controller. Rechecking player range at
            // every distant shell cell makes this always fail on a large structure.
            // Protection mods receive the ordinary BreakEvent for each actual cell.
            if(state.getDestroySpeed(level,pos)<0
                    ||NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level,pos,state,player)).isCanceled()){
                player.displayClientMessage(Component.translatable("message.ae2ts.array.dismantle_denied",pos.toShortString()),true);return false;
            }
            targets.add(cell);
        }
        if(targets.isEmpty()){
            player.displayClientMessage(Component.translatable("message.ae2ts.array.dismantle_no_loaded"),true);
            return false;
        }
        var drops=new ArrayList<ItemStack>();var tool=new ItemStack(Items.NETHERITE_PICKAXE);int removed=0;
        for(var cell:targets){
            BlockPos pos=origin.offset(cell.offset());var state=level.getBlockState(pos);
            if(!state.is(cell.block()))continue;
            var loot=Block.getDrops(state,level,pos,level.getBlockEntity(pos),player,tool);
            if(!level.removeBlock(pos,false))continue;removed++;
            for(var stack:loot){
                if(stack.isEmpty())continue;
                var matching=drops.stream().filter(s->ItemStack.isSameItemSameComponents(s,stack)).findFirst();
                if(matching.isPresent())matching.get().grow(stack.getCount());else drops.add(stack.copy());
            }
        }
        for(var stack:drops)while(!stack.isEmpty())Block.popResource(level,origin.above(2),stack.split(stack.getMaxStackSize()));
        port.spatial().invalidate();port.spatial().tick();
        player.displayClientMessage(Component.translatable(wholeAreaLoaded
                ?"message.ae2ts.array.dismantled":"message.ae2ts.array.dismantled_loaded",removed),true);
        if(wholeAreaLoaded) player.closeContainer();
        return removed>0;
    }
    private SpatialShellDismantle(){}
}

