package org.ae2ts.ae2ts.genesis;

import java.io.IOException;
import java.nio.channels.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

public final class GenesisLedger implements AutoCloseable {
    public static final String MARKER="ae2ts-genesis.dat";
    private static final Map<MinecraftServer,GenesisLedger> OPEN=Collections.synchronizedMap(new WeakHashMap<>());
    public final Path saves,world,file;
    private final FileChannel channel;private final FileLock lock;
    private CompoundTag data;
    private long revision;
    private boolean applying;
    public static GenesisLedger get(MinecraftServer server){return OPEN.get(server);}
    public static Path world(MinecraftServer server){return server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();}
    private GenesisLedger(Path world,UUID id)throws IOException {
        this.world=world;this.saves=world.getParent();
        Path dir=saves.resolve(".ae2ts-genesis");Files.createDirectories(dir);
        file=dir.resolve(id+".dat");channel=FileChannel.open(dir.resolve(id+".lock"),StandardOpenOption.CREATE,StandardOpenOption.WRITE);
        try{lock=channel.tryLock();if(lock==null)throw new IOException("This Genesis lineage is already open");}
        catch(Exception e){channel.close();throw new IOException("Cannot lock Genesis lineage",e);}
        try{data=Files.exists(file)?GenesisFiles.read(file):new CompoundTag();}
        catch(Exception e){close();throw e;}
    }
    public static GenesisLedger open(MinecraftServer server,boolean create)throws IOException {
        var existing=get(server);if(existing!=null)return existing;
        Path world=world(server),marker=world.resolve(MARKER);
        if(!Files.exists(marker)&&!create)return null;
        UUID id=Files.exists(marker)?GenesisFiles.read(marker).getUUID("Lineage"):UUID.randomUUID();
        if(Files.exists(marker)&&!Files.isRegularFile(world.getParent().resolve(".ae2ts-genesis").resolve(id+".dat")))throw new IOException("Missing Genesis lineage ledger; refusing stale player data");
        var ledger=new GenesisLedger(world,id);
        try {
            if(!Files.exists(marker)){
                var tag=new CompoundTag();tag.putUUID("Lineage",id);ledger.data.putUUID("Lineage",id);
                var worlds=new ListTag();worlds.add(StringTag.valueOf(world.getFileName().toString()));ledger.data.put("Worlds",worlds);
                ledger.save();GenesisFiles.write(marker,tag);
            }
            if(!ledger.data.hasUUID("Lineage")||!ledger.data.getUUID("Lineage").equals(id))throw new IOException("Invalid Genesis ledger");
            OPEN.put(server,ledger);return ledger;
        }catch(Exception e){ledger.close();throw e;}
    }
    public CompoundTag data(){return data.copy();}
    public void update(CompoundTag next)throws IOException {GenesisFiles.write(file,next);data=next;revision++;}
    public long revision(){return revision;}
    public void save()throws IOException {GenesisFiles.write(file,data);}
    public UUID id(){return data.getUUID("Lineage");}
    public boolean owns(ServerPlayer p){return !data.hasUUID("PlayerId")||data.getUUID("PlayerId").equals(p.getUUID());}
    public void snapshot(ServerPlayer p)throws IOException {
        if(applying||!owns(p)||data.contains("Pending"))return;
        var next=data.copy();next.putUUID("PlayerId",p.getUUID());next.putString("Active",world.getFileName().toString());
        next.put("Player",p.saveWithoutId(new CompoundTag()));
        next.put("Carried",p.containerMenu.getCarried().saveOptional(p.registryAccess()));
        GenesisQuests.capture(p,next);
        update(next);
    }
    public CompoundTag load(ServerPlayer p)throws IOException {
        if(!owns(p))throw new IOException("Genesis player identity does not match this profile");
        if(!data.contains("Player",Tag.TAG_COMPOUND))return null;
        var tag=data.getCompound("Player").copy();
        boolean entering=!data.getString("Active").equals(world.getFileName().toString());
        var arrival=data.getCompound("WaypointArrival");boolean waypoint=arrival.getString("World").equals(world.getFileName().toString());
        if(entering||waypoint){
            var spawn=p.server.overworld().getSharedSpawnPos();
            tag.putString("Dimension",Level.OVERWORLD.location().toString());
            var pos=new ListTag();pos.add(DoubleTag.valueOf(spawn.getX()+0.5));pos.add(DoubleTag.valueOf(spawn.getY()));pos.add(DoubleTag.valueOf(spawn.getZ()+0.5));tag.put("Pos",pos);
            var zero=new ListTag();for(int i=0;i<3;i++)zero.add(DoubleTag.valueOf(0));tag.put("Motion",zero);
            tag.putFloat("FallDistance",0);tag.remove("RootVehicle");tag.remove("PortalCooldown");
            var abilities=tag.getCompound("abilities");abilities.putBoolean("flying",false);
        }
        applying=true;try{p.load(tag);}finally{applying=false;}
        var next=data.copy();if(waypoint)next.remove("WaypointArrival");next.putString("Active",world.getFileName().toString());next.put("Player",tag.copy());update(next);
        return tag;
    }
    public void restoreCursor(ServerPlayer p){
        if(owns(p))p.inventoryMenu.setCarried(ItemStack.parseOptional(p.registryAccess(),data.getCompound("Carried")));
    }
    public Path activeWorld()throws IOException {return GenesisFiles.child(saves,data.getString("Active"));}
    public void addDestination(String name)throws IOException {
        var next=data.copy();var worlds=new ListTag();for(String value:GenesisWaypoints.worlds(this))worlds.add(StringTag.valueOf(value));
        if(!worlds.contains(StringTag.valueOf(name)))worlds.add(StringTag.valueOf(name));next.put("Worlds",worlds);update(next);
        var marker=new CompoundTag();marker.putUUID("Lineage",id());
        GenesisFiles.write(GenesisFiles.child(saves,name).resolve(MARKER),marker);
    }
    public static void stopped(MinecraftServer server){var l=OPEN.remove(server);if(l!=null)try{l.close();}catch(IOException e){throw new IllegalStateException(e);}}
    @Override public void close()throws IOException {try{if(lock!=null&&lock.isValid())lock.release();}finally{channel.close();}}
}
