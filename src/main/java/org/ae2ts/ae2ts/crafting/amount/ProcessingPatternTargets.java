package org.ae2ts.ae2ts.crafting.amount;

import appeng.helpers.patternprovider.PatternContainer;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.*;

public final class ProcessingPatternTargets {
    public static boolean matches(PatternContainer container,List<ResourceLocation> catalysts){
        return machineName(container,catalysts)!=null;
    }
    public static net.minecraft.network.chat.Component machineName(PatternContainer container,List<ResourceLocation> catalysts){
        if(!(container instanceof PatternProviderLogicHost host)||catalysts.isEmpty())return null;
        var be=host.getBlockEntity();var level=be.getLevel();if(level==null)return null;
        var sides=((org.ae2ts.ae2ts.mixin.PatternProviderLogicAccessor)host.getLogic()).ae2ts$getActiveSides();
        for(var side:sides){var pos=be.getBlockPos().relative(side);if(!level.hasChunkAt(pos))continue;
            var id=BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
            if(catalysts.contains(id))return level.getBlockState(pos).getBlock().getName();
            if(id.getNamespace().equals("mekanism")){
                var neighbor=level.getBlockEntity(pos);
                if(neighbor!=null&&factoryMatches(neighbor,catalysts))return level.getBlockState(pos).getBlock().getName();
            }
        }
        return null;
    }
    private static boolean factoryMatches(BlockEntity machine,List<ResourceLocation> catalysts){
        try{
            Object type=machine.getClass().getMethod("getFactoryType").invoke(machine);
            Object holder=type.getClass().getMethod("getBaseBlock").invoke(type);
            Object block=holder.getClass().getMethod("get").invoke(holder);
            return block instanceof net.minecraft.world.level.block.Block b&&catalysts.contains(BuiltInRegistries.BLOCK.getKey(b));
        }catch(ReflectiveOperationException ignored){return false;}
    }
    private ProcessingPatternTargets(){}
}
