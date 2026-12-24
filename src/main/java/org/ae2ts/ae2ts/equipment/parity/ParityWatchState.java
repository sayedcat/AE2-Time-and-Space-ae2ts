package org.ae2ts.ae2ts.equipment.parity;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** One persistent control state shared by every dimension on this server. */
public final class ParityWatchState extends SavedData {
    public static final int[] TICK_RATES={5,10,20,40,80,160,320};
    private static final Factory<ParityWatchState> FACTORY=new Factory<>(ParityWatchState::new,ParityWatchState::load);
    private boolean daylight=true,entities=true,weather=true;
    private int tickPreset=-1;
    private boolean activated;
    private long revision;
    public static ParityWatchState get(ServerLevel level){return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY,"ae2ts_parity_watch");}
    public boolean daylight(){return daylight;}
    public boolean entities(){return entities;}
    public boolean weather(){return weather;}
    public int tickPreset(){return tickPreset;}
    public long revision(){return revision;}
    public void touch(){revision++;setDirty();}
    public boolean activated(){return activated;}
    public void activate(ServerLevel level){
        if(activated)return;
        daylight=level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DAYLIGHT);
        weather=level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_WEATHER_CYCLE);
        tickPreset=2;activated=true;revision++;setDirty();applyTickRate(level.getServer());
    }
    public int tickRate(){return tickPreset<0?20:TICK_RATES[tickPreset];}
    public void applyTickRate(net.minecraft.server.MinecraftServer server){
        if(activated&&tickPreset>=0&&server.tickRateManager().tickrate()!=tickRate())server.tickRateManager().setTickRate(tickRate());
    }
    public boolean configure(int control,int value){
        if(control<0||control>3||value<0||value>(control==3?6:1))return false;
        if(control==0)daylight=value==1;else if(control==1)entities=value==1;else if(control==2)weather=value==1;else tickPreset=value;
        revision++;setDirty();return true;
    }
    public static ParityWatchState load(CompoundTag tag,HolderLookup.Provider registries){
        var state=new ParityWatchState();
        state.daylight=!tag.contains("Daylight")||tag.getBoolean("Daylight");
        state.entities=!tag.contains("Entities")||tag.getBoolean("Entities");
        state.weather=!tag.contains("Weather")||tag.getBoolean("Weather");
        // Keep the selected multiplier when upgrading an existing watch save.
        int preset=tag.contains("TickPreset")?tag.getInt("TickPreset"):tag.contains("RandomPreset")?tag.getInt("RandomPreset"):-1;
        state.tickPreset=preset>=0&&preset<TICK_RATES.length?preset:-1;
        state.activated=tag.getBoolean("Activated");
        state.revision=Math.max(0,tag.getLong("Revision"));return state;
    }
    @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider registries){
        tag.putBoolean("Daylight",daylight);tag.putBoolean("Entities",entities);tag.putBoolean("Weather",weather);
        tag.putInt("TickPreset",tickPreset);tag.putLong("Revision",revision);tag.putBoolean("Activated",activated);
        return tag;
    }
}
