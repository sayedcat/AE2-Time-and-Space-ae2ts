package org.ae2ts.ae2ts.block;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;

/** Invalidates shared permission on real structure changes without scanning the world. */
@EventBusSubscriber(modid=org.ae2ts.ae2ts.Ae2ts.MOD_ID)
public final class TimeArrayImmediateInvalidation {
    private static final Map<Level,Set<AccessPortBlockEntity>> PORTS=new WeakHashMap<>();
    private static Set<BlockPos> offsets;
    private static final Map<BlockPos,RecursiveTimeEntropyBlueprint.Cell> CELLS=new HashMap<>();
    private static BlockPos minimum,maximum;
    private static final int SPAWN_PROTECTION_MARGIN = 30;
    public static boolean preventsMonsterSpawn(Level level,BlockPos pos){
        var ports=PORTS.get(level);if(ports==null)return false;
        if(minimum==null){
            var cells=offsets();
            minimum=new BlockPos(cells.stream().mapToInt(BlockPos::getX).min().orElse(0)-SPAWN_PROTECTION_MARGIN,cells.stream().mapToInt(BlockPos::getY).min().orElse(0)-SPAWN_PROTECTION_MARGIN,cells.stream().mapToInt(BlockPos::getZ).min().orElse(0)-SPAWN_PROTECTION_MARGIN);
            maximum=new BlockPos(cells.stream().mapToInt(BlockPos::getX).max().orElse(0)+SPAWN_PROTECTION_MARGIN,cells.stream().mapToInt(BlockPos::getY).max().orElse(0)+SPAWN_PROTECTION_MARGIN,cells.stream().mapToInt(BlockPos::getZ).max().orElse(0)+SPAWN_PROTECTION_MARGIN);
        }
        for(var port:ports){
            var relative=pos.subtract(port.getBlockPos());
            var front=port.getBlockState().getValue(AccessPortBlock.FACING);
            var at=RecursiveTimeEntropyBlueprint.local(relative,front);
            if(!port.isRemoved()&&port.getBlockState().is(AccessPortRegistration.TIME_CUBE.block().get())&&at.getX()>=minimum.getX()&&at.getX()<=maximum.getX()
                    &&at.getY()>=minimum.getY()&&at.getY()<=maximum.getY()&&at.getZ()>=minimum.getZ()&&at.getZ()<=maximum.getZ()
                    &&port.isShellComplete())return true;
        }
        return false;
    }
    public static void register(AccessPortBlockEntity port) {
        PORTS.computeIfAbsent(port.getLevel(),l->Collections.newSetFromMap(new WeakHashMap<>())).add(port);
    }
    public static void remove(AccessPortBlockEntity port) {
        var ports=PORTS.get(port.getLevel());if(ports!=null)ports.remove(port);
    }
    private static Set<BlockPos> offsets() {
        if(offsets==null) {
            var result=new HashSet<BlockPos>();
            for(var cell:RecursiveTimeEntropyBlueprint.cells()){result.add(cell.offset());CELLS.put(cell.offset(),cell);}
            result.add(BlockPos.ZERO);offsets=Set.copyOf(result);
        }
        return offsets;
    }
    public static void changed(Level level,BlockPos pos) {
        if(level.isClientSide)return;
        var ports=PORTS.get(level);if(ports==null||ports.isEmpty())return;
        for(var port:ports){
            var delta=pos.subtract(port.getBlockPos());var front=port.getBlockState().getValue(AccessPortBlock.FACING);
            var local=RecursiveTimeEntropyBlueprint.local(delta,front);
            if(offsets().contains(local)||pos.equals(port.getBlockPos().relative(front))){
                boolean wasFormed=port.cubeAnimationFormed();port.invalidateShell();
                if(wasFormed&&port.switchedOn()&&!pos.equals(port.getBlockPos())){
                    var actual=level.getBlockState(pos);var cell=CELLS.get(local);
                    boolean valid=pos.equals(port.getBlockPos().relative(front))?actual.isAir():cell!=null&&(local.equals(new BlockPos(0,-15,0))?TimeCoreAssembly.CORES.stream().anyMatch(e->actual.is(e.block().get())):actual.is(cell.block()));
                    if(!valid)port.setSwitchedOn(false);
                }
            }
        }
    }
    @SubscribeEvent public static void chunkLoaded(ChunkEvent.Load event){chunkChanged(event);}
    @SubscribeEvent public static void chunkUnloaded(ChunkEvent.Unload event){chunkChanged(event);}
    private static void chunkChanged(ChunkEvent event) {
        if(!(event.getLevel() instanceof Level level)||level.isClientSide)return;
        var ports=PORTS.get(level);if(ports==null)return;
        // Chunk transitions are rare; invalidate only registered controllers, never load neighbors.
        for(var port:ports)port.invalidateShell();
    }
    private TimeArrayImmediateInvalidation(){}
}
