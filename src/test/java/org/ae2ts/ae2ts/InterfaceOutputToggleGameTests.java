package org.ae2ts.ae2ts;

import appeng.api.stacks.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.vector.*;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class InterfaceOutputToggleGameTests {
 private static void run(GameTestHelper h,int tier){
  var pos=new BlockPos(2,1,1);h.setBlock(pos,switch(tier){case 0->TimeTechInterfaceRegistration.TIME_BLOCK.get();case 1->TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();default->TimeTechInterfaceRegistration.SURPASS_BLOCK.get();});
  h.setBlock(4,1,1,Blocks.FURNACE);h.setBlock(4,1,3,Blocks.CHEST);
  var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(pos);var links=host.vectorConnections();
  int a=links.reserve(Direction.EAST);links.connect(a,h.absolutePos(new BlockPos(4,1,1)),Direction.UP);
  int b=links.reserve(Direction.WEST);links.connect(b,h.absolutePos(new BlockPos(4,1,3)),Direction.UP);
  int highest=tier==0?0:tier==1?2:3;host.getConfig().setStack(0,new GenericStack(TimeKey.INSTANCE,400000));
  h.assertTrue(links.accelerationTier(links.get(a).target())==-1,"Default multiplier has no selected acceleration");
  h.assertTrue(links.togglePortAcceleration(a,highest)&&links.settings(a).output()==VectorResourceMode.TIME,"Selecting multiplier alone enables time without item output");
  h.assertTrue(links.accelerationTier(links.get(a).target())==highest&&!links.settings(b).outputEnabled(),"Only chosen target accelerates");
  links.cyclePortItems(a);h.assertTrue(links.settings(a).output()==VectorResourceMode.BOTH,"Item switch independent from time");
  h.assertTrue(links.togglePortAcceleration(a,highest)&&links.settings(a).output()==VectorResourceMode.ITEMS,"Second multiplier click cancels only time");
  links.togglePortAcceleration(a,0);links.cyclePortItems(a);h.assertTrue(links.settings(a).output()==VectorResourceMode.TIME,"Reject item output preserves acceleration");
  host.getConfig().clear();h.assertTrue(links.togglePortAcceleration(a,0)&&links.settings(a).output()==VectorResourceMode.REJECT,"Can cancel selected multiplier after configured time removed");
  h.assertTrue(!links.togglePortAcceleration(a,0)&&links.settings(a).output()==VectorResourceMode.REJECT,"Insufficient time cannot reenable");
  host.getConfig().setStack(0,new GenericStack(TimeKey.INSTANCE,400000));links.togglePortAcceleration(a,highest);links.cyclePortItems(b);
  var saved=new net.minecraft.nbt.CompoundTag();links.save(saved);var copy=new VectorConnections(host);copy.load(saved);
  h.assertTrue(copy.settings(a).equals(links.settings(a))&&copy.settings(b).equals(links.settings(b)),"Existing NBT represents independent toggles without data migration");
  var wire=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
  try{links.write(wire);copy.read(wire);h.assertTrue(copy.settings(a).equals(links.settings(a))&&copy.settings(b).equals(links.settings(b))&&wire.readableBytes()==0,"Wire sync preserves both toggles and multiplier");}finally{wire.release();}
  if(tier<2)h.assertTrue(!links.togglePortAcceleration(a,3),"Unsupported tier never enabled");
  h.succeed();
 }
 @GameTest(template="empty") public static void timeIndependentOutputAndAcceleration(GameTestHelper h){run(h,0);}
 @GameTest(template="empty") public static void catchupIndependentOutputAndAcceleration(GameTestHelper h){run(h,1);}
 @GameTest(template="empty") public static void surpassIndependentOutputAndAcceleration(GameTestHelper h){run(h,2);}
}
