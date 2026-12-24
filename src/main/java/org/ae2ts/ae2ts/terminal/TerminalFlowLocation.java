package org.ae2ts.ae2ts.terminal;

import appeng.api.parts.PartHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import java.util.regex.Pattern;

/** Saved device address; checks only its loaded block/attachment, never loads chunks. */
public record TerminalFlowLocation(ResourceLocation dimension, BlockPos pos, Direction side) {
    private static final Pattern ADDRESS=Pattern.compile(
            "^([^ ]+) \\[(-?\\d+), (-?\\d+), (-?\\d+)\\](?: / ([a-z]+))?$");

    public static TerminalFlowLocation parse(String location){
        if(location==null)return null;
        var m=ADDRESS.matcher(location);if(!m.matches())return null;
        try{
            var dimension=ResourceLocation.tryParse(m.group(1));
            var side=m.group(5)==null?null:Direction.byName(m.group(5));
            if(dimension==null||m.group(5)!=null&&side==null)return null;
            return new TerminalFlowLocation(dimension,new BlockPos(Integer.parseInt(m.group(2)),
                    Integer.parseInt(m.group(3)),Integer.parseInt(m.group(4))),side);
        }catch(RuntimeException ignored){return null;}
    }
    public boolean loaded(Level level){return level.dimension().location().equals(dimension)&&level.hasChunkAt(pos);}
    public boolean matches(Level level,String icon){
        if(!loaded(level))return false;
        var item=level.getBlockState(pos).getBlock().asItem();
        if(side!=null){
            var host=PartHelper.getPartHost(level,pos);var part=host==null?null:host.getPart(side);
            item=part==null?Items.AIR:part.getPartItem().asItem();
        }
        if(side==null&&!icon.isEmpty()&&!BuiltInRegistries.ITEM.getKey(item).toString().equals(icon)){
            var host=PartHelper.getPartHost(level,pos);var cable=host==null?null:host.getPart(null);
            if(cable!=null)item=cable.getPartItem().asItem();
        }
        return item!=Items.AIR&&(icon.isEmpty()||BuiltInRegistries.ITEM.getKey(item).toString().equals(icon));
    }
}
