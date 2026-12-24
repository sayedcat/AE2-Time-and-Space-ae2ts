package org.ae2ts.ae2ts.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

public final class SpatialAccess {
    public static boolean mayEdit(Player player,BlockPos pos){
        return !player.isSpectator()&&player.mayBuild()&&player.level().mayInteract(player,pos)
                &&player.mayUseItemAt(pos,net.minecraft.core.Direction.UP,player.getMainHandItem());
    }
    private SpatialAccess(){}
}
