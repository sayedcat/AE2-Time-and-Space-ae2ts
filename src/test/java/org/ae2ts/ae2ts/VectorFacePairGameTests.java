package org.ae2ts.ae2ts;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.vector.*;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class VectorFacePairGameTests {
 @GameTest(template="empty") public static void sixSourceFacesAndContendingSelections(GameTestHelper h){
  var pos=new BlockPos(1,1,1);h.setBlock(pos,TimeTechInterfaceRegistration.TIME_BLOCK.get());
  var links=((TimeTechInterfaceBlockEntity)h.getBlockEntity(pos)).vectorConnections();
  int first=links.reserve(Direction.UP),second=links.reserve(Direction.UP);
  h.assertTrue(links.connect(first,h.absolutePos(new BlockPos(3,1,1)),Direction.UP),"First pending tool wins source face");
  h.assertTrue(!links.connect(second,h.absolutePos(new BlockPos(4,1,1)),Direction.UP),"Second pending tool cannot bypass face ownership");
  h.assertTrue(links.reserve(Direction.UP)==0,"Occupied face cannot create further ports");
  h.assertTrue(links.disconnect(first)&&links.connect(second,h.absolutePos(new BlockPos(4,1,1)),Direction.UP),"Disconnect releases source face for pending selection");
  for(var face:Direction.values())if(face!=Direction.UP){
   int n=links.reserve(face);
   h.assertTrue(n>0&&links.connect(n,h.absolutePos(new BlockPos(3,2,1)),face),"Each remaining face independently connects");
  }
  h.assertTrue(links.lines().size()==6,"Six simultaneous physical source faces, not one per interface");
  for(var face:Direction.values())h.assertTrue(links.reserve(face)==0,"Every occupied face rejects a seventh connection");
  h.assertTrue(links.faceMarks().stream().noneMatch(m->m.position().equals(h.absolutePos(pos))),"Source has no permanent overlay geometry");h.succeed();
 }
 @GameTest(template="empty") public static void legacyDuplicateSourceFacesKeepFirstAndNumbering(GameTestHelper h){
  var pos=new BlockPos(1,1,1);h.setBlock(pos,TimeTechInterfaceRegistration.TIME_BLOCK.get());
  var links=((TimeTechInterfaceBlockEntity)h.getBlockEntity(pos)).vectorConnections();
  var root=new CompoundTag();var data=new CompoundTag();var ports=new ListTag();
  for(int i=1;i<=3;i++){
   var port=new CompoundTag();port.putInt("Number",i);port.putByte("Face",(byte)(i<3?Direction.EAST:Direction.WEST).ordinal());
   port.putLong("Target",h.absolutePos(new BlockPos(2+i,1,1)).asLong());port.putByte("TargetFace",(byte)Direction.UP.ordinal());ports.add(port);
  }
  data.put("Ports",ports);data.putInt("NextNumber",9);root.put("Ae2tsVector",data);links.load(root);
  h.assertTrue(links.get(1).connected()&&!links.get(2).connected()&&links.get(3).connected(),"Legacy face retains first link; conflicting link becomes unpaired");
  h.assertTrue(links.ports().size()==3&&links.reserve(Direction.NORTH)==9,"Legacy IDs and monotonic next number preserved");
  var saved=new CompoundTag();links.save(saved);var copy=new VectorConnections((TimeTechInterfaceBlockEntity)h.getBlockEntity(pos));copy.load(saved);
  h.assertTrue(copy.ports().equals(links.ports()),"Migration is stable across subsequent reloads");h.succeed();
 }
}
