package org.ae2ts.ae2ts.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import org.ae2ts.ae2ts.Ae2ts;

public final class ConveyorTransport {
    private static final String QUEUE="Ae2tsConveyorQueue";
    public static long count(ItemEntity item){return ((org.ae2ts.ae2ts.entity.LargeDrop)item).ae2ts$count();}
    public static boolean protectedFromMerge(ItemEntity item){return item.getPersistentData().contains(QUEUE)||contact(item)!=null;}
    private static boolean occupied(ItemEntity self,BlockPos pos){
        return !self.level().getEntitiesOfClass(ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(.001),
                e->e!=self&&e.isAlive()&&!e.getPersistentData().contains(QUEUE)&&contact(e)!=null&&BlockPos.containing(e.getX(),e.getY()-.02,e.getZ()).equals(pos)).isEmpty();
    }
    private static void waitAt(ItemEntity item,BlockPos target,Direction facing){
        item.getPersistentData().putLong(QUEUE,target.asLong());
        // Queue where the item arrived; moving it back to the entrance caused visible jumps.
        item.setDeltaMovement(0,0,0);item.hasImpulse=true;
    }
    public static Direction contact(ItemEntity item) {
        if (item.isRemoved() || item.isNoGravity()) return null;
        var pos = BlockPos.containing(item.getX(), item.getY() - .02, item.getZ());
        var level = item.level();
        if (!level.hasChunkAt(pos)) return null;
        var state = level.getBlockState(pos);
        if (!state.is(Ae2ts.CONVEYOR_BELT.get())) return null;
        double height = item.getY() - pos.getY();
        if (height < .10 || height > .19 || item.getDeltaMovement().y > .08) return null;
        return state.getValue(ConveyorBeltBlock.FACING);
    }
    public static void move(ItemEntity item) {
        // Server velocity packets drive client interpolation, including station pauses.
        if(item.level().isClientSide)return;
        if(!item.level().isClientSide&&item.getPersistentData().contains(QUEUE)){
            var target=BlockPos.of(item.getPersistentData().getLong(QUEUE));
            if(!item.level().hasChunkAt(target))return;
            var state=item.level().getBlockState(target);
            if(!state.is(Ae2ts.CONVEYOR_BELT.get())){item.getPersistentData().remove(QUEUE);return;}
            var dir=state.getValue(ConveyorBeltBlock.FACING);
            waitAt(item,target,dir);
            if(!occupied(item,target)){
                if(count(item)==1){item.getPersistentData().remove(QUEUE);}
                else if(count(item)>1){
                    var single=new ItemEntity(item.level(),target.getX()+.5,target.getY()+1.8/14.,target.getZ()+.5,item.getItem().copyWithCount(1));
                    single.setDeltaMovement(0,0,0);single.setTarget(item.getTarget());single.setPickUpDelay(((org.ae2ts.ae2ts.entity.LargeDrop)item).ae2ts$pickupDelay());
                    if(item.level().addFreshEntity(single))((org.ae2ts.ae2ts.entity.LargeDrop)item).ae2ts$count(count(item)-1);
                }
            }
            return;
        }
        var facing = contact(item);
        if (facing == null) return;
        var current=BlockPos.containing(item.getX(),item.getY()-.02,item.getZ());
        if(!item.level().isClientSide&&(count(item)>1||occupied(item,current)&&item.level().getEntitiesOfClass(ItemEntity.class,new net.minecraft.world.phys.AABB(current),e->e!=item&&e.isAlive()&&!e.getPersistentData().contains(QUEUE)&&contact(e)!=null&&e.getId()<item.getId()).size()>0)){
            waitAt(item,current,facing);return;
        }
        // Keep vanilla gravity/collisions, pickup, merging, age and stack ownership.
        if(!item.level().isClientSide&&LaserConveyorProcessing.hold(item,current))return;
        double cross = facing.getAxis() == Direction.Axis.Z
                ? (Math.floor(item.getX()) + .5 - item.getX())
                : (Math.floor(item.getZ()) + .5 - item.getZ());
        cross = Math.clamp(cross * .15, -.025, .025);
        var next=BlockPos.containing(item.getX()+facing.getStepX()*.24,item.getY()-.02,item.getZ()+facing.getStepZ()*.24);
        if(!next.equals(current)&&occupied(item,next)){
            item.setDeltaMovement(0,Math.min(0,item.getDeltaMovement().y),0);item.hasImpulse=true;return;
        }
        item.setDeltaMovement(facing.getStepX() * .10 + (facing.getAxis() == Direction.Axis.Z ? cross : 0),
                Math.min(0, item.getDeltaMovement().y),
                facing.getStepZ() * .10 + (facing.getAxis() == Direction.Axis.X ? cross : 0));
        item.hasImpulse = true;
    }
    public static void holdQueue(ItemEntity item){
        if(!item.level().isClientSide)LaserConveyorProcessing.pin(item);
        if(item.level().isClientSide||!item.getPersistentData().contains(QUEUE))return;
        var p=BlockPos.of(item.getPersistentData().getLong(QUEUE));
        if(item.level().hasChunkAt(p)&&item.level().getBlockState(p).is(Ae2ts.CONVEYOR_BELT.get()))waitAt(item,p,item.level().getBlockState(p).getValue(ConveyorBeltBlock.FACING));
    }
    private ConveyorTransport() {}
}
