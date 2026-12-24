package org.ae2ts.ae2ts;

import Item.ModItem;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.equipment.parity.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class ParityWatchControlsGameTests {
    @GameTest(template="empty",timeoutTicks=100,batch="parity_controls")
    public static void controlsStopResumePersistAcrossDimensionsAndPreservePlayer(GameTestHelper h){
        var level=h.getLevel();var other=level.getServer().getLevel(Level.NETHER);
        var state=ParityWatchState.get(level);state.configure(3,2);var original=state.save(new CompoundTag(),level.registryAccess());
        var rules=level.getGameRules().createTag();var player=GameTestPlayers.create(h);
        var second=GameTestPlayers.create(h);player.setItemInHand(InteractionHand.MAIN_HAND,ModItem.PARITY_POCKET_WATCH.toStack());second.setItemInHand(InteractionHand.OFF_HAND,ModItem.PARITY_POCKET_WATCH.toStack());
        var dim=level.dimension().location();
        state.activate(level);h.assertTrue(state.tickRate()==20,"First watch activation establishes requested base 20");
        request(player,0,0);request(player,1,0);request(second,2,0);
        h.assertTrue(!state.daylight()&&!state.entities()&&!state.weather(),"Both players share one dimension state, including offhand");
        h.assertTrue(ParityWatchState.get(other)==state&&!ParityWatchNetwork.snapshot(other).entities()&&!ParityWatchNetwork.snapshot(other).daylight()&&!ParityWatchNetwork.snapshot(other).weather(),"Every dimension shares the same paused state");
        h.assertTrue(level.getGameRules().createTag().equals(rules),"Controls never modify server-wide gamerules");
        var pos=h.absolutePos(new BlockPos(4,5,4));var item=new ItemEntity(level,pos.getX(),pos.getY(),pos.getZ(),new ItemStack(Items.STONE));
        item.setNoGravity(true);item.setDeltaMovement(.1,0,0);level.addFreshEntity(item);
        var zombie=EntityType.ZOMBIE.create(level);zombie.setPos(pos.getCenter());level.addFreshEntity(zombie);
        var boat=EntityType.BOAT.create(level);boat.setPos(pos.getCenter().add(0,2,0));level.addFreshEntity(boat);
        var passenger=EntityType.CHICKEN.create(level);passenger.setPos(pos.getCenter());level.addFreshEntity(passenger);passenger.startRiding(boat,true);
        int itemAge=item.tickCount,mobAge=zombie.tickCount,passengerAge=passenger.tickCount,playerAge=player.tickCount;
        var position=item.position();level.tickNonPassenger(item);level.tickNonPassenger(zombie);level.tickNonPassenger(boat);level.tickNonPassenger(player);
        h.assertTrue(item.tickCount==itemAge&&item.position().equals(position)&&zombie.tickCount==mobAge&&passenger.tickCount==passengerAge,"Item movement/lifetime, mob and vehicle passengers actually frozen");
        h.assertTrue(player.tickCount==playerAge+1,"Players still tick normally");
        passenger.stopRiding();player.startRiding(boat,true);playerAge=player.tickCount;level.tickNonPassenger(boat);
        h.assertTrue(player.tickCount==playerAge+1,"Player riding frozen vehicle still ticks");player.stopRiding();
        var remoteItem=new ItemEntity(other,0,80,0,new ItemStack(Items.STONE));int remoteAge=remoteItem.tickCount;other.tickNonPassenger(remoteItem);
        h.assertTrue(remoteItem.tickCount==remoteAge,"Entity freeze reaches another actual ServerLevel");
        long day=level.getDayTime(),game=level.getGameTime();MachineReflection.call(level,"tickTime");
        h.assertTrue(level.getDayTime()==day&&level.getGameTime()==game+1,"Daylight pauses while game time and scheduling advance");
        h.assertTrue(other.getDayTime()==level.getDayTime(),"Shared vanilla dimension clock remains paused together");
        var data=(net.minecraft.world.level.storage.ServerLevelData)level.getLevelData();int rain=data.getRainTime(),thunder=data.getThunderTime(),clear=data.getClearWeatherTime();
        float rainLevel=level.getRainLevel(1),thunderLevel=level.getThunderLevel(1);
        MachineReflection.call(level,"advanceWeatherCycle");
        h.assertTrue(data.getRainTime()==rain&&data.getThunderTime()==thunder&&data.getClearWeatherTime()==clear
                &&level.getRainLevel(1)==rainLevel&&level.getThunderLevel(1)==thunderLevel,"Weather timers and levels frozen");
        var stale=state.revision()-1;ParityWatchNetwork.handle(player,new ParityWatchNetwork.Request(dim,1,1,stale));
        h.assertFalse(state.entities(),"Stale UI request cannot overwrite shared state");
        long revision=state.revision();ParityWatchNetwork.handle(player,new ParityWatchNetwork.Request(other.dimension().location(),0,1,revision));
        ParityWatchNetwork.handle(player,new ParityWatchNetwork.Request(dim,3,999,revision));
        h.assertTrue(state.revision()==revision,"Wrong dimension and invalid rate rejected");
        player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);ParityWatchNetwork.handle(player,new ParityWatchNetwork.Request(dim,0,1,revision));
        h.assertFalse(state.daylight(),"Player without watch cannot issue control");player.setItemInHand(InteractionHand.MAIN_HAND,ModItem.PARITY_POCKET_WATCH.toStack());
        for(int i=0;i<7;i++){
            request(player,3,i);h.assertTrue(level.getServer().tickRateManager().tickrate()==ParityWatchState.TICK_RATES[i],"Authoritative server scheduler uses requested TPS "+i);h.assertTrue(state.tickRate()==ParityWatchState.TICK_RATES[i],"Fixed base-20 game tick rate preset "+i);
            h.assertTrue(ParityWatchState.get(other).tickRate()==ParityWatchState.TICK_RATES[i],"Preset shared across dimensions "+i);
            var saved=state.save(new CompoundTag(),level.registryAccess());var restored=ParityWatchState.load(saved,level.registryAccess());
            h.assertTrue(restored.tickRate()==ParityWatchState.TICK_RATES[i]&&!restored.entities()&&!restored.daylight()&&!restored.weather()&&restored.activated(),"Dimension save/reload retains toggles and rate "+i);
        }
        request(player,0,1);request(player,1,1);request(player,2,1);request(player,3,2);
        level.tickNonPassenger(item);level.tickNonPassenger(zombie);
        other.tickNonPassenger(remoteItem);h.assertTrue(remoteItem.tickCount==remoteAge+1,"Remote entity resumes with shared switch");
        h.assertTrue(item.tickCount==itemAge+1&&zombie.tickCount==mobAge+1,"Entity updates resume on original entities");
        day=level.getDayTime();MachineReflection.call(level,"tickTime");h.assertTrue(level.getDayTime()>day,"Daylight resumes");
        rain=data.getRainTime();clear=data.getClearWeatherTime();thunder=data.getThunderTime();MachineReflection.call(level,"advanceWeatherCycle");h.assertTrue(data.getRainTime()!=rain||data.getClearWeatherTime()!=clear||data.getThunderTime()!=thunder,"Weather timers resume through rainy or clear-weather branch");
        h.assertTrue(state.tickRate()==20,"Restore symbol returns to 20");
        // Genuine packet round trips retain authoritative dimension and revision.
        var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),level.registryAccess());
        try{var update=ParityWatchNetwork.snapshot(level);ParityWatchNetwork.Update.CODEC.encode(buffer,update);h.assertTrue(update.equals(ParityWatchNetwork.Update.CODEC.decode(buffer)),"Server snapshot codec round trip");
            var request=new ParityWatchNetwork.Request(dim,3,4,state.revision());ParityWatchNetwork.Request.CODEC.encode(buffer,request);h.assertTrue(request.equals(ParityWatchNetwork.Request.CODEC.decode(buffer)),"Control request codec round trip");
        }finally{buffer.release();}
        item.discard();zombie.discard();passenger.discard();boat.discard();level.getServer().getPlayerList().remove(player);level.getServer().getPlayerList().remove(second);
        // Write actual SavedData and force a disk reload, rather than only exercising tag codecs.
        state.configure(1,0);state.configure(3,4);var storage=level.getServer().overworld().getDataStorage();storage.save();
        net.neoforged.neoforge.common.IOUtilities.waitUntilIOWorkerComplete();
        ((java.util.Map<?,?>)MachineReflection.get(storage,"cache")).remove("ae2ts_parity_watch");
        var disk=ParityWatchState.get(other);
        h.assertTrue(disk!=state&&!disk.entities()&&disk.tickRate()==80&&ParityWatchState.get(level)==disk,"Actual disk reload preserves global controls across dimensions");
        var legacy=new CompoundTag();legacy.putBoolean("Activated",true);legacy.putInt("RandomPreset",6);
        var migrated=ParityWatchState.load(legacy,level.registryAccess());h.assertTrue(migrated.tickRate()==320,"Legacy saved multiplier migrates to overall game tick rate");
        level.getServer().tickRateManager().setTickRate(20);
        ParityWatchEvents.started(new net.neoforged.neoforge.event.server.ServerStartedEvent(level.getServer()));
        h.assertTrue(level.getServer().tickRateManager().tickrate()==80,"Server startup event reapplies persisted TPS");
        disk.applyTickRate(level.getServer());h.assertTrue(level.getServer().tickRateManager().tickrate()==80,"Saved TPS reapplies to a fresh scheduler");restore(disk,original);disk.applyTickRate(level.getServer());h.succeed();
    }
    static void request(net.minecraft.server.level.ServerPlayer player,int control,int value){ParityWatchNetwork.handle(player,new ParityWatchNetwork.Request(player.level().dimension().location(),control,value,ParityWatchState.get(player.serverLevel()).revision()));}
    static void restore(ParityWatchState state,CompoundTag tag){
        state.configure(0,!tag.contains("Daylight")||tag.getBoolean("Daylight")?1:0);state.configure(1,!tag.contains("Entities")||tag.getBoolean("Entities")?1:0);state.configure(2,!tag.contains("Weather")||tag.getBoolean("Weather")?1:0);state.configure(3,2);
    }
    @GameTest(template="empty",timeoutTicks=100,batch="parity_random")
    public static void gameTickRatesLeaveRandomTickRuleUnchanged(GameTestHelper h){
        var level=h.getLevel();var state=ParityWatchState.get(level);state.activate(level);
        var sectionY=net.minecraft.core.SectionPos.blockToSectionCoord(h.absolutePos(new BlockPos(0,32,0)).getY());
        var chunk=level.getChunkAt(h.absolutePos(new BlockPos(0,32,0)));var section=chunk.getSection(chunk.getSectionIndexFromSectionY(sectionY));
        var original=new ArrayList<net.minecraft.world.level.block.state.BlockState>(4096);
        for(int y=0;y<16;y++)for(int z=0;z<16;z++)for(int x=0;x<16;x++){
            original.add(section.getBlockState(x,y,z));section.setBlockState(x,y,z,Blocks.GRASS_BLOCK.defaultBlockState());
        }
        h.assertTrue(section.isRandomlyTicking(),"Real chunk section contains random-ticking blocks");
        var oldRandom=level.random;var counted=new CountedRandom();MachineReflection.set(level,"random",counted);
        try {
            // Precipitation has one nextInt(48) per loop, proving the actual tickChunk rate argument.
            for(int i=0;i<7;i++){
                state.configure(3,i);state.applyTickRate(level.getServer());counted.calls48=0;level.tickChunk(chunk,3);
                h.assertTrue(counted.calls48==3,"Vanilla per-game-tick random loop remains 3 at TPS preset "+ParityWatchState.TICK_RATES[i]+" got "+counted.calls48);
            }
        }finally{
            MachineReflection.set(level,"random",oldRandom);int i=0;
            for(int y=0;y<16;y++)for(int z=0;z<16;z++)for(int x=0;x<16;x++)section.setBlockState(x,y,z,original.get(i++));state.configure(3,2);state.applyTickRate(level.getServer());
        }
        h.succeed();
    }
    static final class CountedRandom extends net.minecraft.world.level.levelgen.LegacyRandomSource {
        int calls48;CountedRandom(){super(42);}
        @Override public int nextInt(int bound){if(bound==48){calls48++;return 1;}return super.nextInt(bound);}
    }
}
