package org.ae2ts.ae2ts.genesis;

import dev.ftb.mods.ftbchunks.client.map.*;
import dev.ftb.mods.ftblibrary.ui.*;
import dev.ftb.mods.ftblibrary.ui.misc.AbstractGroupedButtonListScreen;
import dev.ftb.mods.ftblibrary.ui.misc.AbstractGroupedButtonListScreen.GroupData;
import dev.ftb.mods.ftblibrary.icon.*;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.world.level.Level;
import java.nio.file.*;
import java.io.IOException;
import java.util.*;

public final class GenesisFtbWaypoints {
    public static final class ForeignPoint extends WaypointImpl {
        public final GenesisWaypoints.Point source;
        public ForeignPoint(GenesisWaypoints.Point source,MapDimension dimension){
            super(WaypointType.DEFAULT,dimension,source.pos());this.source=source;
            setName(source.name()+" ["+source.world()+"]");setColor(source.color());setHidden(source.hidden());setTransient(true);
        }
    }
    public static void capture(Path world)throws IOException {
        var manager=MapManager.getInstance().orElse(null);if(manager==null)return;
        var points=new ArrayList<GenesisWaypoints.Point>();
        for(var dim:manager.getDimensions().values())for(var wp:dim.getWaypointManager()){
            if(wp instanceof ForeignPoint||wp.isTransient())continue;
            points.add(new GenesisWaypoints.Point(world.getFileName().toString(),wp.getDimension().location().toString(),wp.getPos(),wp.getName(),wp.getColor(),wp.isHidden()));
        }
        GenesisWaypoints.capture(world,points);
    }
    public static List<ForeignPoint> foreignPoints(){
        var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();var manager=MapManager.getInstance().orElse(null);
        if(server==null||server.isPublished()||manager==null)return List.of();var ledger=GenesisLedger.get(server);if(ledger==null)return List.of();
        var result=new ArrayList<ForeignPoint>();
        for(String name:GenesisWaypoints.worlds(ledger)){
            if(name.equals(ledger.world.getFileName().toString()))continue;
            try{
                var path=GenesisWaypoints.target(ledger,name);
                for(var point:GenesisWaypoints.read(path)){
                    var key=ResourceKey.create(Registries.DIMENSION,ResourceLocation.parse(point.dimension()));
                    result.add(new ForeignPoint(point,manager.getDimension(key)));
                }
            }catch(IOException e){com.mojang.logging.LogUtils.getLogger().warn("Cannot read Genesis waypoints in {}",name,e);}
        }return List.copyOf(result);
    }
    public static void groups(List<GroupData<ResourceKey<Level>,WaypointImpl>> groups){
        var points=foreignPoints();var byWorld=new LinkedHashMap<String,List<WaypointImpl>>();
        for(var p:points)byWorld.computeIfAbsent(p.source.world(),k->new ArrayList<>()).add(p);
        int index=0;for(var entry:byWorld.entrySet()){
            var key=ResourceKey.create(Registries.DIMENSION,ResourceLocation.fromNamespaceAndPath("ae2ts","genesis_waypoints/"+index++));
            groups.add(new GroupData<>(key,false,Component.translatable("ae2ts.genesis.waypoints_group",entry.getKey()),entry.getValue()));
        }
    }
    public static ForeignPoint rowPoint(Object row){
        for(Class<?> type=row.getClass();type!=null;type=type.getSuperclass())try{
            var field=type.getDeclaredField("value");field.setAccessible(true);return field.get(row) instanceof ForeignPoint point?point:null;
        }catch(NoSuchFieldException ignored){}catch(IllegalAccessException e){throw new IllegalStateException(e);}
        return null;
    }
    public static boolean addRow(Panel row){
        var point=rowPoint(row);if(point==null)return false;
        row.add(new TextField(row).setText(point.getName()+" ↩").setTrim().showTooltipForLongText().setColor(Color4I.rgb(point.getColor())));
        return true;
    }
    public static boolean alignRow(Panel row){
        if(rowPoint(row)==null)return false;
        if(!row.getWidgets().isEmpty()){var label=(TextField)row.getWidgets().getFirst();label.setMaxWidth(Math.max(16,row.width-10));label.setPosAndSize(5,4,Math.max(16,row.width-10),Math.max(12,row.height-4));}
        return true;
    }
    private GenesisFtbWaypoints(){}
}
