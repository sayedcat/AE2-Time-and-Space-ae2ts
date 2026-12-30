package org.ae2ts.ae2ts;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
@GameTestHolder("ae2ts_molecular") @PrefixGameTestTemplate(false)
public final class ConveyorTransportGameTests {
 @GameTest(template="empty",timeoutTicks=240)
 public static void queuedStackSplitsAndNeverMerges(GameTestHelper h){
  var p=h.absolutePos(new BlockPos(70,5,70));var level=h.getLevel();
  for(int i=0;i<8;i++){var q=p.east(i);level.setChunkForced(q.getX()>>4,q.getZ()>>4,true);level.setBlock(q,Ae2ts.CONVEYOR_BELT.get().defaultBlockState().setValue(ConveyorBeltBlock.FACING,Direction.EAST),3);}
  level.setBlock(p.east(8),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
  var source=new ItemEntity(level,p.getX()+.5,p.getY()+1.8/14.,p.getZ()+.5,new ItemStack(Items.DIAMOND,12));source.setDeltaMovement(0,0,0);h.runAfterDelay(40,()->level.addFreshEntity(source));
  for(int tick=60;tick<=160;tick+=10)h.runAfterDelay(tick,()->{
   var entities=level.getEntitiesOfClass(ItemEntity.class,new net.minecraft.world.phys.AABB(p).inflate(12),e->e.isAlive()&&e.getItem().is(Items.DIAMOND));
   long total=entities.stream().mapToLong(ConveyorTransport::count).sum();h.assertTrue(total==12,"Queue conserves complete stack total="+total+" entities="+entities.size()+" sourceAlive="+source.isAlive()+" sourceCount="+ConveyorTransport.count(source)+" sourcePos="+source.position());var occupied=new java.util.HashSet<BlockPos>();int active=0;
   for(var item:entities)if(!item.getPersistentData().contains("Ae2tsConveyorQueue")&&ConveyorTransport.contact(item)!=null){h.assertTrue(ConveyorTransport.count(item)==1,"Exactly one item per belt entity count="+ConveyorTransport.count(item)+" age="+item.getAge()+" pos="+item.position());h.assertTrue(occupied.add(BlockPos.containing(item.getX(),item.getY()-.02,item.getZ())),"One item per conveyor cell");active++;}
   h.assertTrue(active>0,"Queue emitted singles");
  });
  h.runAfterDelay(180,()->{h.assertTrue(source.isAlive()&&ConveyorTransport.count(source)>0,"Blocked line retains waiting remainder");h.succeed();});
 }
 @GameTest(template="empty",timeoutTicks=100)
 public static void fourDirectionsHandoffAndConservation(GameTestHelper h){
  var drops=new java.util.ArrayList<ItemEntity>();var starts=new java.util.ArrayList<net.minecraft.world.phys.Vec3>();
  int lane=0;for(var d:Direction.Plane.HORIZONTAL){
   var p=h.absolutePos(new BlockPos(5+lane*7,4,8));lane++;
   // At 0.1 blocks/tick the 45-tick check is right on the edge of the fifth belt.
   // Include the receiving belt so the contact assertion is independent of coordinate rounding.
   for(int i=0;i<6;i++){
    var q=p.relative(d,i);
    h.getLevel().setChunkForced(q.getX()>>4,q.getZ()>>4,true);
    h.getLevel().setBlock(q,Ae2ts.CONVEYOR_BELT.get().defaultBlockState().setValue(ConveyorBeltBlock.FACING,d),3);
   }
   var item=new ItemEntity(h.getLevel(),p.getX()+.5,p.getY()+1.8/14.0,p.getZ()+.5,new ItemStack(Items.IRON_INGOT,1));item.setDeltaMovement(0,0,0);drops.add(item);starts.add(item.position());
  }
  // Wait for the forced chunks to start ticking before measuring the 45 ticks of transport.
  h.runAfterDelay(40,()->drops.forEach(item->h.getLevel().addFreshEntity(item)));
  h.runAfterDelay(85,()->{for(int i=0;i<drops.size();i++){var item=drops.get(i);h.assertTrue(!item.isRemoved()&&item.getItem().getCount()==1,"Item count preserved");h.assertTrue(item.position().distanceTo(starts.get(i))>1.5,"Crossed onto next same-direction conveyor lane="+i+" start="+starts.get(i)+" now="+item.position()+" contact="+ConveyorTransport.contact(item)+" velocity="+item.getDeltaMovement());h.assertTrue(ConveyorTransport.contact(item)!=null,"Still contacting belt after handoff");}h.succeed();});
 }
}






