package org.ae2ts.ae2ts.spatial;

import java.util.*;
import appeng.api.inventories.InternalInventory;
import appeng.util.inv.CombinedInternalInventory;
import org.ae2ts.ae2ts.block.AccessPortBlockEntity;

public record SpatialPatternGroup(AccessPortBlockEntity controller,List<SpatialModuleBlockEntity> modules) {
    public SpatialPatternGroup{modules=List.copyOf(modules);}
    public InternalInventory inventory(){return new CombinedInternalInventory(modules.stream().map(m->m.patterns).toArray(InternalInventory[]::new));}
    public static SpatialPatternGroup find(SpatialModuleBlockEntity entry){
        var level=entry.getLevel();
        if(level!=null&&!level.isClientSide)for(var offset:SpatialStructure.patternOffsets()){
            var pos=entry.getBlockPos().subtract(offset);
            if(!level.hasChunkAt(pos)||!(level.getBlockEntity(pos) instanceof AccessPortBlockEntity port)||!port.isSpatialPort())continue;
            port.spatial().refresh();
            if(port.spatial().formed()){
                var members=members(port);
                if(members.contains(entry))return new SpatialPatternGroup(port,members);
            }
        }
        return new SpatialPatternGroup(null,List.of(entry));
    }
    private static List<SpatialModuleBlockEntity> members(AccessPortBlockEntity port){
        var result=new ArrayList<SpatialModuleBlockEntity>();var level=port.getLevel();
        for(var offset:SpatialStructure.patternOffsets()){
            var pos=port.getBlockPos().offset(offset);
            if(level.hasChunkAt(pos)&&level.getBlockEntity(pos) instanceof SpatialModuleBlockEntity be&&be.isPattern()&&!be.isRemoved())result.add(be);
        }
        return result;
    }
    public boolean intact(){
        if(controller==null)return false;
        var level=controller.getLevel();
        if(level==null||controller.isRemoved()||!level.hasChunkAt(controller.getBlockPos())||level.getBlockEntity(controller.getBlockPos())!=controller)return false;
        controller.spatial().refresh();
        return controller.spatial().formed()&&modules.equals(members(controller));
    }
}

