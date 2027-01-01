package org.ae2ts.ae2ts.mixin;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.ae2ts.ae2ts.wormhole.WormholePose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Scope the position used by vanilla reach checks, UseOnContext, placement direction and
 * protection events to a synchronous interaction. No movement callback or chunk transfer. */
@Mixin(Entity.class)
public abstract class WormholePoseMixin implements WormholePose {
    @Shadow private Level level;
    @Shadow private Vec3 position;
    @Shadow private BlockPos blockPosition;
    @Shadow private ChunkPos chunkPosition;
    @Shadow private AABB bb;
    @Shadow private BlockState inBlockState;
    @Shadow private float xRot;
    @Shadow private float yRot;
    @Shadow public double xo;
    @Shadow public double yo;
    @Shadow public double zo;
    @Shadow public float xRotO;
    @Shadow public float yRotO;

    @Override public <T> T ae2ts$atExit(ServerLevel dest, Vec3 eye, Vec3 dir, Supplier<T> action) {
        ServerPlayer player=(ServerPlayer)(Object)this;
        var original=(ServerLevel)level;
        var pos=position;
        var block=blockPosition;
        var chunk=chunkPosition;
        var bounds=bb;
        var state=inBlockState;
        double ox=xo,oy=yo,oz=zo;
        float pitch=xRot,yaw=yRot,op=xRotO,oyaw=yRotO;
        try {
            position=eye.subtract(0,player.getEyeHeight(),0);
            blockPosition=BlockPos.containing(position);
            chunkPosition=new ChunkPos(blockPosition);
            bb=bb.move(position.subtract(pos));
            inBlockState=null;
            xo=position.x; yo=position.y; zo=position.z;
            xRot=xRotO=(float)-Math.toDegrees(Math.asin(Math.clamp(dir.y,-1,1)));
            yRot=yRotO=(float)Math.toDegrees(Math.atan2(-dir.x,dir.z));
            level=dest;
            player.gameMode.setLevel(dest);
            return action.get();
        } finally {
            level=original;
            player.gameMode.setLevel(original);
            position=pos;
            blockPosition=block;
            chunkPosition=chunk;
            bb=bounds;
            inBlockState=state;
            xo=ox; yo=oy; zo=oz;
            xRot=pitch; yRot=yaw; xRotO=op; yRotO=oyaw;
        }
    }
}
