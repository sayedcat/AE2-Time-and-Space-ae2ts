package org.ae2ts.ae2ts.genesis;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class GenesisWaypoints {
    public static final String FILE="ae2ts-ftb-waypoints.dat";
    public static final int MAX_POINTS=8192;
    public record Point(String world,String dimension,BlockPos pos,String name,int color,boolean hidden){}
    public static void capture(Path world,List<Point> points)throws IOException {
        var root=new CompoundTag();var list=new ListTag();
        if(points.size()>MAX_POINTS)throw new IOException("Too many FTB waypoints for Genesis transfer");
        for(var point:points){var tag=new CompoundTag();tag.putString("Dimension",point.dimension);tag.putLong("Pos",point.pos.asLong());tag.putString("Name",point.name);tag.putInt("Color",point.color);tag.putBoolean("Hidden",point.hidden);list.add(tag);}
        root.put("Points",list);GenesisFiles.write(world.resolve(FILE),root);
    }
    public static List<Point> read(Path world)throws IOException {
        Path file=world.resolve(FILE);if(!Files.exists(file))return List.of();
        var list=GenesisFiles.read(file).getList("Points",Tag.TAG_COMPOUND);if(list.size()>MAX_POINTS)throw new IOException("Too many saved FTB waypoints");
        var result=new ArrayList<Point>();for(int i=0;i<list.size();i++){
            var tag=list.getCompound(i);String dim=tag.getString("Dimension");if(ResourceLocation.tryParse(dim)==null)throw new IOException("Invalid waypoint dimension");
            result.add(new Point(world.getFileName().toString(),dim,BlockPos.of(tag.getLong("Pos")),tag.getString("Name"),tag.getInt("Color"),tag.getBoolean("Hidden")));
        }return List.copyOf(result);
    }
    public static List<String> worlds(GenesisLedger ledger){
        var data=ledger.data();var result=new LinkedHashSet<String>();result.add(ledger.world.getFileName().toString());
        var list=data.getList("Worlds",Tag.TAG_STRING);for(int i=0;i<list.size();i++)result.add(list.getString(i));
        // Upgrade the first Genesis release, which only recorded active and wireless source worlds.
        if(data.contains("Active"))result.add(data.getString("Active"));
        var networks=data.getCompound("Networks");for(String id:networks.getAllKeys())result.add(networks.getCompound(id).getString("World"));
        if(!data.contains("Worlds"))try(var children=Files.list(ledger.saves)){
            for(var world:children.filter(Files::isDirectory).toList()){
                var marker=world.resolve(GenesisLedger.MARKER);if(!Files.isRegularFile(marker))continue;
                try{var tag=GenesisFiles.read(marker);if(tag.hasUUID("Lineage")&&tag.getUUID("Lineage").equals(ledger.id()))result.add(world.getFileName().toString());}catch(IOException ignored){}
            }
        }catch(IOException ignored){}
        return List.copyOf(result);
    }
    public static Path target(GenesisLedger ledger,String name)throws IOException {
        if(!worlds(ledger).contains(name)||name.equals(ledger.world.getFileName().toString()))throw new IOException("Waypoint save does not belong to this Genesis lineage");
        Path target=GenesisFiles.child(ledger.saves,name);
        if(!Files.isRegularFile(target.resolve("level.dat")))throw new IOException("Waypoint save is missing");
        var marker=GenesisFiles.read(target.resolve(GenesisLedger.MARKER));if(!marker.hasUUID("Lineage")||!marker.getUUID("Lineage").equals(ledger.id()))throw new IOException("Waypoint save lineage mismatch");
        return target;
    }
    public static void prepare(ServerPlayer p,Point point)throws IOException {
        var server=p.server;var ledger=GenesisLedger.get(server);
        if(ledger==null||!ledger.owns(p)||!server.isSingleplayer()||server.isPublished()||!server.isSingleplayerOwner(p.getGameProfile())||server.getPlayerCount()!=1||!p.isAlive()||p.isSpectator())throw new IOException("Waypoint crossing requires the private singleplayer owner");
        if(ledger.data().contains("Pending"))throw new IOException("Offline inventory recovery is pending");
        var target=target(ledger,point.world);
        if(read(target).stream().noneMatch(point::equals))throw new IOException("Waypoint no longer exists");
        p.closeContainer();ledger.snapshot(p);
        var next=ledger.data();var arrival=new CompoundTag();arrival.putString("World",point.world);next.put("WaypointArrival",arrival);ledger.update(next);
        // The following native disconnect flushes players and chunks; avoid a duplicate full-world save.
    }
    private GenesisWaypoints(){}
}
