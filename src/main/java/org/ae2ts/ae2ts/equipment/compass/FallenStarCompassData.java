package org.ae2ts.ae2ts.equipment.compass;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.ae2ts.ae2ts.motherrock.TimeCrystalMotherRockRegistration;

public final class FallenStarCompassData extends SavedData {
    private static final Factory<FallenStarCompassData> FACTORY=new Factory<>(FallenStarCompassData::new,FallenStarCompassData::load);
    private final Set<Long> removed=new HashSet<>();
    private final Map<Long,BlockPos> known=new HashMap<>();
    public static FallenStarCompassData get(ServerLevel level){return level.getDataStorage().computeIfAbsent(FACTORY,"ae2ts_fallen_star_compass");}
    public boolean removed(BlockPos center){return removed.contains(center.asLong());}
    public void remember(BlockPos center){if(known.putIfAbsent(center.asLong(),center.immutable())==null)setDirty();}
    public void remove(BlockPos center){if(removed.add(center.asLong())){setDirty();FallenStarCompassSearch.invalidate();}}
    public void changed(BlockPos pos,net.minecraft.world.level.block.state.BlockState state){if(known.containsKey(pos.asLong())&&!isCore(state))remove(pos);}
    public static boolean isCore(net.minecraft.world.level.block.state.BlockState s){return s.is(org.ae2ts.ae2ts.block.AntiEntropyBlockRegistration.BLOCK.get())||s.is(TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_DAMAGED.get())||s.is(TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_CRACKED.get())||s.is(TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_FLAWED.get());}
    public static FallenStarCompassData load(CompoundTag tag,HolderLookup.Provider registries){var d=new FallenStarCompassData();for(long p:tag.getLongArray("Removed"))d.removed.add(p);for(long p:tag.getLongArray("Known"))d.known.put(p,BlockPos.of(p));return d;}
    @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider registries){tag.putLongArray("Removed",removed.stream().mapToLong(Long::longValue).toArray());tag.putLongArray("Known",known.keySet().stream().mapToLong(Long::longValue).toArray());return tag;}
}
