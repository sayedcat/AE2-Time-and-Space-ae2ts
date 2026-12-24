package org.ae2ts.ae2ts.spatial;

import appeng.api.networking.IGrid;
import appeng.menu.me.items.PatternEncodingTermMenu;
import appeng.helpers.IPatternTerminalMenuHost;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.block.SpatialAccess;

public final class SpatialPatternUpload {
    public record Target(SpatialModuleBlockEntity module,int slot){}
    public static Target find(ServerPlayer player,IGrid grid,ItemStack pattern){
        if(player==null||grid==null||!SpatialPatternRules.accepts(pattern))return null;
        var modules=new java.util.ArrayList<SpatialModuleBlockEntity>();
        for(var module:grid.getActiveMachines(SpatialModuleBlockEntity.class))
            if(module.isPattern()&&!module.isRemoved()&&module.getGrid()==grid)modules.add(module);
        modules.sort(java.util.Comparator.comparing((SpatialModuleBlockEntity m)->m.getLevel().dimension().location().toString())
                .thenComparingLong(m->m.getBlockPos().asLong()));
        for(var module:modules){
            if(module.getLevel()!=player.level()||!SpatialAccess.mayEdit(player,module.getBlockPos()))continue;
            var group=SpatialPatternGroup.find(module);var port=group.controller();
            if(port==null||port.mainNode().getGrid()!=grid||!port.spatial().online()||!SpatialAccess.mayEdit(player,port.getBlockPos()))continue;
            for(int slot=0;slot<module.patterns.size();slot++)
                if(module.patterns.getStackInSlot(slot).isEmpty()&&module.patterns.isItemValid(slot,pattern))return new Target(module,slot);
        }
        return null;
    }
    public static boolean fromMenu(ServerPlayer player,PatternEncodingTermMenu menu){
        if(player==null||player.containerMenu!=menu||!menu.stillValid(player)||!menu.getHost().getLinkStatus().connected())return false;
        var node=menu.getGridNode();if(node==null||!node.isActive())return false;
        var inventory=((IPatternTerminalMenuHost)menu.getHost()).getLogic().getEncodedPatternInv();
        var stack=inventory.getStackInSlot(0);var target=find(player,node.getGrid(),stack);if(target==null)return false;
        var remainder=target.module().patterns.insertItem(target.slot(),stack.copyWithCount(1),false);
        if(!remainder.isEmpty())return false;
        inventory.extractItem(0,1,false);menu.broadcastChanges();return true;
    }
    private SpatialPatternUpload(){}
}
