package org.ae2ts.ae2ts.block;

import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

public final class TimeShellDismantle {
    public static boolean dismantle(ServerPlayer player, AccessPortBlockEntity port) {
        if(player.level()!=port.getLevel() || port.isSpatialPort() || port.isRemoved()
                || player.level().getBlockEntity(port.getBlockPos())!=port || port.switchedOn()
                || player.distanceToSqr(port.getBlockPos().getCenter())>64
                || !SpatialAccess.mayEdit(player,port.getBlockPos()))return false;
        var level=player.serverLevel();
        for(var cell:RecursiveTimeEntropyBlueprint.cells(port.getBlockState())) {
            if(RecursiveTimeEntropyBlueprint.rearOffset(cell.offset(),port.getBlockState()))continue;
            var pos=port.getBlockPos().offset(cell.offset());
            if(!level.hasChunkAt(pos))continue;
            var state=level.getBlockState(pos);
            if(!state.is(cell.block()))continue;
            if(state.getDestroySpeed(level,pos)<0
                    || NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level,pos,state,player)).isCanceled()) {
                player.displayClientMessage(Component.translatable("message.ae2ts.array.dismantle_denied",pos.toShortString()),true);
                return false;
            }
        }
        var drops=new ArrayList<ItemStack>();
        // A tool context allows normal block loot in both survival and creative mode.
        var tool=new ItemStack(Items.NETHERITE_PICKAXE);
        int removed=0;
        for(var cell:RecursiveTimeEntropyBlueprint.cells(port.getBlockState())) {
            if(RecursiveTimeEntropyBlueprint.rearOffset(cell.offset(),port.getBlockState()))continue;
            BlockPos pos=port.getBlockPos().offset(cell.offset());
            if(!level.hasChunkAt(pos))continue;
            var state=level.getBlockState(pos);
            if(!state.is(cell.block()))continue;
            var loot=Block.getDrops(state,level,pos,level.getBlockEntity(pos),player,tool);
            if(!level.removeBlock(pos,false))continue;
            removed++;
            for(var stack:loot) {
                if(stack.isEmpty())continue;
                var matching=drops.stream().filter(existing->ItemStack.isSameItemSameComponents(existing,stack)).findFirst();
                if(matching.isPresent())matching.get().grow(stack.getCount());else drops.add(stack.copy());
            }
        }
        // Consolidate into normal stacks beside the controller instead of 10,000 separate entities.
        var origin=port.getBlockPos().above();
        for(var stack:drops)while(!stack.isEmpty()) {
            var entity=new net.minecraft.world.entity.item.ItemEntity(level,
                    origin.getX()+.25+level.random.nextDouble()*.5,origin.getY()+.5,
                    origin.getZ()+.25+level.random.nextDouble()*.5,stack.split(stack.getMaxStackSize()));
            entity.setNoGravity(false);
            entity.setDefaultPickUpDelay();
            level.addFreshEntity(entity);
        }
        port.invalidateShell();
        if(removed==0){player.displayClientMessage(Component.translatable("message.ae2ts.array.dismantle_no_loaded"),true);return false;}
        player.displayClientMessage(Component.translatable("message.ae2ts.array.dismantled",removed),true);
        player.closeContainer();
        return true;
    }
    private TimeShellDismantle() { }
}
