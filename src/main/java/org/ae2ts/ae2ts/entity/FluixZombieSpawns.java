package org.ae2ts.ae2ts.entity;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.biome.*;
import net.neoforged.neoforge.common.world.*;
import java.util.List;

public final class FluixZombieSpawns implements BiomeModifier {
    public static final FluixZombieSpawns INSTANCE=new FluixZombieSpawns();
    @Override public void modify(Holder<Biome> biome,Phase phase,ModifiableBiomeInfo.BiomeInfo.Builder builder){
        if(phase!=Phase.AFTER_EVERYTHING)return;
        var spawns=builder.getMobSpawnSettings();var entries=spawns.getSpawner(MobCategory.MONSTER);
        if(entries.stream().anyMatch(e->e.type==FluixZombieRegistration.ZOMBIE.get()))return;
        for(var entry:List.copyOf(entries))if(entry.type==EntityType.ZOMBIE)
            spawns.addSpawn(MobCategory.MONSTER,new MobSpawnSettings.SpawnerData(FluixZombieRegistration.ZOMBIE.get(),entry.getWeight().asInt(),entry.minCount,entry.maxCount));
        var cost=spawns.getCost(EntityType.ZOMBIE);
        if(cost!=null&&entries.stream().anyMatch(e->e.type==EntityType.ZOMBIE))spawns.addMobCharge(FluixZombieRegistration.ZOMBIE.get(),cost.charge(),cost.energyBudget());
    }
    @Override public MapCodec<? extends BiomeModifier> codec(){return FluixZombieRegistration.SPAWNS.get();}
    private FluixZombieSpawns(){}
}
