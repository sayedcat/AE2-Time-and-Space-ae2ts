package org.ae2ts.ae2ts;
import net.minecraft.core.*;
import Item.ModItem;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.parity.*;
@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class ParityHelixGameTests {
 @GameTest(template="empty",timeoutTicks=160)
 public static void approvedGalaxyFormationAndRealScheduler(GameTestHelper h){
  var level=h.getLevel();var origin=h.absolutePos(new BlockPos(2,90,2));
  for(int x=(origin.getX()-70)>>4;x<=(origin.getX()+70)>>4;x++)for(int z=(origin.getZ()-70)>>4;z<=(origin.getZ()+70)>>4;z++){level.setChunkForced(x,z,true);level.getChunk(x,z);}
  h.assertTrue(ParityHelixStructure.cells().size()==26524,"Exact approved eight-arm blueprint count");
  h.assertTrue(ParityHelixStructure.cells().stream().noneMatch(c->c.offset().equals(BlockPos.ZERO)||Math.abs(c.offset().getX())<=1&&Math.abs(c.offset().getY())<=1&&Math.abs(c.offset().getZ())<=1),"No old 3x3 nucleus around single central controller");
  level.setBlock(origin,ParityLeftHelixHubRegistration.BLOCK.get().defaultBlockState(),3);
  var player=GameTestPlayers.create(h);player.setGameMode(GameType.CREATIVE);player.setPos(origin.getCenter());
  try{
   player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItem.STRUCTURE_SCHEDULER.get()));
   SchedulerSelection.save(player.getMainHandItem(),3,Direction.EAST);
   player.setShiftKeyDown(true);
   var context=new UseOnContext(player,InteractionHand.MAIN_HAND,new BlockHitResult(origin.getCenter(),Direction.UP,origin,false));
   h.assertTrue(player.getMainHandItem().useOn(context)==InteractionResult.CONSUME,"Real scheduler item route builds new multiblock");
   h.assertTrue(ParityHelixStructure.inspect(level,origin).formed(),"Real full eight-arm galaxy forms");
   var state=level.getBlockState(origin);
   h.assertTrue(state.getValue(ParityLeftHelixHubBlock.FACING)==Direction.NORTH,"Preplaced controller facing preserved");
   level.setBlock(origin,state.setValue(ParityLeftHelixHubBlock.FACING,Direction.EAST),3);
   h.assertTrue(ParityHelixStructure.inspect(level,origin).formed(),"Controller front orientation does not rotate world-axis blueprint");
   player.setGameMode(GameType.SURVIVAL);player.getInventory().clearContent();
   var cell=ParityHelixStructure.cells().getFirst();var missing=origin.offset(cell.offset());level.setBlock(missing,Blocks.AIR.defaultBlockState(),3);
   var broken=ParityHelixStructure.inspect(level,origin);
   h.assertTrue(!broken.formed()&&broken.matched()==26523&&missing.equals(broken.mismatch()),"Missing cell reports exact location and count");
   h.assertTrue(!ParityHelixScheduler.build(player,origin)&&level.getBlockState(missing).isAir(),"No materials refuses without free blocks");
   player.getInventory().setItem(0,new ItemStack(cell.block(),2));
   h.assertTrue(ParityHelixScheduler.build(player,origin)&&player.getInventory().getItem(0).getCount()==1&&ParityHelixStructure.inspect(level,origin).formed(),"Survival repairs one cell and consumes exactly one block");
   h.assertTrue(ParityHelixScheduler.build(player,origin)&&player.getInventory().getItem(0).getCount()==1,"Repeated build does not charge matching blocks");
   level.setBlock(missing,Blocks.DIRT.defaultBlockState(),3);
   h.assertTrue(!ParityHelixScheduler.build(player,origin)&&level.getBlockState(missing).is(Blocks.DIRT)&&player.getInventory().getItem(0).getCount()==1,"Obstruction is never overwritten or charged");
   player.setPos(origin.getCenter().add(20,0,0));h.assertTrue(!ParityHelixScheduler.build(player,origin),"Remote building rejected");
   h.assertTrue(!ParityHelixStructure.loaded(level,new BlockPos(25000000,100,25000000)),"Unloaded target rejected without chunk generation");
   h.succeed();
  }finally{player.discard();}
 }
}

