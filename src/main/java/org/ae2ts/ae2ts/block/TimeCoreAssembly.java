package org.ae2ts.ae2ts.block;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

public final class TimeCoreAssembly {
    public static final int CENTER_Y = 26;
    public static final List<TimeCoreRegistration.Entry> CORES = List.of(TimeCoreRegistration.STABILITY,
            TimeCoreRegistration.COMPUTATION, TimeCoreRegistration.REVERSAL, TimeCoreRegistration.EULER);
    public static BlockPos center(BlockPos port) { return port.above(CENTER_Y); }
    public static int recognized(Level level, BlockPos port) {
        var center = center(port);
        if (!level.hasChunkAt(center) || level.isOutsideBuildHeight(center)) return -1;
        var state = level.getBlockState(center);
        for (int i=0;i<CORES.size();i++) if(state.is(CORES.get(i).block().get())) return i;
        return -1;
    }
    private record Placement(BlockPos pos, Block block) { }
    public static int build(ServerPlayer player, AccessPortBlockEntity port, int selected) {
        if (selected<0 || selected>=CORES.size() || port.getLevel()!=player.level()) return 5;
        var level=player.serverLevel();
        var center=center(port.getBlockPos());
        var plan=new ArrayList<Placement>();
        plan.add(new Placement(center,CORES.get(selected).block().get()));
        for(var direction:Direction.values()) plan.add(new Placement(center.relative(direction),TimeUnitRegistration.ENTROPY_REDUCTION.block().get()));
        for(int x=-TimeCubeAssembly.RADIUS;x<=TimeCubeAssembly.RADIUS;x++)
            for(int y=-TimeCubeAssembly.RADIUS;y<=TimeCubeAssembly.RADIUS;y++)
                for(int z=-TimeCubeAssembly.RADIUS;z<=TimeCubeAssembly.RADIUS;z++) {
                    var block=TimeCubeAssembly.enclosureBlock(x,y,z);
                    if(block!=null)plan.add(new Placement(center.offset(x,y,z),block));
                }
        var pending=new ArrayList<Placement>();
        var needs=new LinkedHashMap<Item,Integer>();
        for(var placement:plan) {
            var pos=placement.pos();
            if(level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos)||!level.hasChunkAt(pos)) return 4;
            var state=level.getBlockState(pos);
            if(state.is(placement.block()))continue;
            if(!state.canBeReplaced()||state.hasBlockEntity()||!state.getFluidState().isEmpty())return 3;
            if(!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,Direction.UP,new ItemStack(placement.block())))return 5;
            pending.add(placement);needs.merge(placement.block().asItem(),1,Integer::sum);
        }
        if(pending.isEmpty())return 6;
        if(!player.getAbilities().instabuild)for(var need:needs.entrySet()) {
            int available=0;
            for(var stack:player.getInventory().items)if(stack.is(need.getKey()))available+=stack.getCount();
            if(available<need.getValue())return 2;
        }
        var snapshots=new ArrayList<BlockSnapshot>();
        boolean committed=false;
        try {
            for(var placement:pending) {
                snapshots.add(BlockSnapshot.create(level.dimension(),level,placement.pos()));
                if(!level.setBlock(placement.pos(),placement.block().defaultBlockState(),2))return 3;
            }
            // Respect protection mods before committing inventory costs or neighbor updates.
            if(EventHooks.onMultiBlockPlace(player,snapshots,Direction.UP))return 5;
            if(!player.getAbilities().instabuild)for(var need:needs.entrySet()) {
                int remaining=need.getValue();
                for(var stack:player.getInventory().items)if(stack.is(need.getKey())&&remaining>0) {
                    int taken=Math.min(remaining,stack.getCount());stack.shrink(taken);remaining-=taken;
                }
            }
            committed=true;
        } finally {
            if(!committed)for(int i=snapshots.size()-1;i>=0;i--)snapshots.get(i).restore(2);
        }
        player.getInventory().setChanged();
        for(var placement:pending)level.updateNeighborsAt(placement.pos(),placement.block());
        return 1;
    }
    public static int placeRear(ServerPlayer player,AccessPortBlockEntity port,int selected){
        if(selected<0||selected>=CORES.size()||port.getLevel()!=player.level()||port.switchedOn())return 5;
        var level=player.serverLevel();var pos=RecursiveTimeEntropyBlueprint.rear(port);
        if(level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos)||!level.hasChunkAt(pos))return 4;
        var block=CORES.get(selected).block().get();
        if(level.getBlockState(pos).is(block))return 6;
        if(!level.getBlockState(pos).isAir())return 3;
        if(!SpatialAccess.mayEdit(player,pos)||!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,Direction.UP,new ItemStack(block)))return 5;
        var snapshot=BlockSnapshot.create(level.dimension(),level,pos);
        boolean committed=false;
        try(var materials=SchedulerMaterials.reserve(player,java.util.Map.of(block.asItem(),1),false)){
            if(materials==null)return 2;
            try{
                if(!level.setBlock(pos,block.defaultBlockState(),2))return 3;
                if(EventHooks.onMultiBlockPlace(player,java.util.List.of(snapshot),Direction.UP))return 5;
                materials.placed(block.asItem());committed=true;
            }finally{if(!committed)snapshot.restore(2);}
        }
        level.updateNeighborsAt(pos,block);port.invalidateShell();return 1;
    }
    private TimeCoreAssembly() { }
}
