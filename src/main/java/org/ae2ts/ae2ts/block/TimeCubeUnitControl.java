package org.ae2ts.ae2ts.block;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.BlockEvent;

public final class TimeCubeUnitControl {
    private static final List<TimeUnitRegistration.Entry> UNITS=List.of(TimeUnitRegistration.MEMORY,
            new TimeUnitRegistration.Entry(AeUnitRegistration.INSTANT_EXECUTION.block(),AeUnitRegistration.INSTANT_EXECUTION.item()),
            TimeUnitRegistration.PARALLEL);
    public static List<TimeUnitRegistration.Entry> units() {
        return UNITS;
    }
    public static List<BlockPos> cells(BlockPos port) {
        var result=new ArrayList<BlockPos>(20);var center=TimeCoreAssembly.center(port);
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)
            if(Math.abs(x)+Math.abs(y)+Math.abs(z)>1)result.add(center.offset(x,y,z));
        return List.copyOf(result);
    }
    /** 1 inserted, 2 returned, 3 dropped, 4 no item, 5 no empty cell, 6 no matching unit,
     * 7 permission denied, 8 unavailable area/core, 9 world change failed, 10 instant core/count limit. */
    public static int change(ServerPlayer player,AccessPortBlockEntity port,int type,boolean insert) {
        if(type<0||type>=units().size()||port.getLevel()!=player.level()||!port.isShellComplete())return 8;
        var level=player.serverLevel();var cells=cells(port.getBlockPos());
        if(TimeCoreAssembly.recognized(level,port.getBlockPos())<0)return 8;
        for(var pos:cells)if(level.isOutsideBuildHeight(pos)||!level.hasChunkAt(pos)||!level.getWorldBorder().isWithinBounds(pos))return 8;
        var block=units().get(type).block().get();var item=new ItemStack(block);
        // The replacement UI column has the same restrictions as manually placed instant units.
        if(insert&&type==1&&(TimeCoreAssembly.recognized(level,port.getBlockPos())<2
                ||TimeCubeAssembly.instantUnits(level,port.getBlockPos())>=4))return 10;
        BlockPos target=null;
        for(var pos:cells)if(insert?level.getBlockState(pos).isAir():level.getBlockState(pos).is(block)){target=pos;break;}
        if(target==null)return insert?5:6;
        if(!level.mayInteract(player,target)||!player.mayUseItemAt(target,Direction.UP,item))return 7;
        if(insert){
            ItemStack source=ItemStack.EMPTY;
            for(var stack:player.getInventory().items)if(stack.is(block.asItem())){source=stack;break;}
            if(source.isEmpty())return 4;
            var snapshot=BlockSnapshot.create(level.dimension(),level,target);
            boolean committed=false;
            try {
                if(!level.setBlock(target,block.defaultBlockState(),2))return 9;
                if(EventHooks.onMultiBlockPlace(player,List.of(snapshot),Direction.UP))return 7;
                source.shrink(1);committed=true;
            } finally {if(!committed)snapshot.restore(2);}
            player.getInventory().setChanged();level.updateNeighborsAt(target,block);
            port.refreshCubeAnimation();return 1;
        }
        var state=level.getBlockState(target);
        if(NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level,target,state,player)).isCanceled())return 7;
        if(!level.getBlockState(target).equals(state)||!level.removeBlock(target,false))return 9;
        // Return exactly the removed unit, once, with normal inventory stacking and overflow.
        var inventory=player.getInventory();
        for(var stack:inventory.items)if(ItemStack.isSameItemSameComponents(stack,item)){
            int amount=Math.min(item.getCount(),Math.max(0,Math.min(stack.getMaxStackSize(),inventory.getMaxStackSize())-stack.getCount()));
            stack.grow(amount);item.shrink(amount);if(item.isEmpty())break;
        }
        if(!item.isEmpty())for(int slot=0;slot<inventory.items.size();slot++)if(inventory.items.get(slot).isEmpty()){
            inventory.items.set(slot,item.copy());item.setCount(0);break;
        }
        boolean dropped=!item.isEmpty();
        if(dropped){
            var p=port.getBlockPos();var entity=new ItemEntity(level,p.getX()+.5,p.getY()+1.1,p.getZ()+.5,item);
            entity.setDefaultPickUpDelay();entity.setNoGravity(false);level.addFreshEntity(entity);
        }
        player.getInventory().setChanged();port.refreshCubeAnimation();return dropped?3:2;
    }
    private TimeCubeUnitControl(){}
}
