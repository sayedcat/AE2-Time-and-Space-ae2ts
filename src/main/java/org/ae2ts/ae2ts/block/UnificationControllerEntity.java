package org.ae2ts.ae2ts.block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
public final class UnificationControllerEntity extends BlockEntity {
 private long checked=Long.MIN_VALUE;private boolean formed;
 public UnificationControllerEntity(BlockPos p,BlockState s){super(UnificationSquareControllerRegistration.ENTITY.get(),p,s);}
 public boolean refreshFormed(){checked=Long.MIN_VALUE;return formed();}
 public boolean formed(){
  if(level==null)return false;long now=level.getGameTime();if(checked!=Long.MIN_VALUE&&now>=checked&&now-checked<20)return formed;checked=now;
  formed=true;for(var c:UnificationStructure.cells())if(!c.core()){var p=worldPosition.offset(c.pos()).offset(0,-10,0);if(level.isOutsideBuildHeight(p)||!level.hasChunkAt(p)||!level.getBlockState(p).is(c.block())){formed=false;break;}}return formed;
 }
 public net.minecraft.world.phys.AABB getRenderBoundingBox(){return new net.minecraft.world.phys.AABB(worldPosition).inflate(40);}
}


