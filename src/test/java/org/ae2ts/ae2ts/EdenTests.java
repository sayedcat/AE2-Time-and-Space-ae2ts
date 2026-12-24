package org.ae2ts.ae2ts;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.worldgen.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class EdenTests {
 @GameTest(template="empty",timeoutTicks=200)
 public static void gardenAndLoot(GameTestHelper h){
  int hits=0;for(int x=-100;x<100;x++)for(int z=-100;z<100;z++){
   var g=EdenStructure.garden(42,x*100,z*100);
   if(g==null)continue;hits++;
   h.assertTrue(g.y()>=80&&g.y()<=100,"height range");
   h.assertTrue(Math.floorDiv(g.x()-160,1600)==x&&Math.floorDiv(g.x()+159,1600)==x,"garden in region");
   h.assertTrue(g.equals(EdenStructure.garden(42,x*100+99,z*100+99)),"same region stable");
  }
  h.assertTrue(hits>19000&&hits<21000,"50 percent regions");
  h.assertTrue(EdenBlueprint.CHESTS.size()==21&&new java.util.HashSet<>(EdenBlueprint.CHESTS).size()==21,"21 unique chests");
  int min=999,max=-999;for(var b:EdenBlueprint.boxes()){
   min=Math.min(min,b.y());max=Math.max(max,b.Y()-1);
   h.assertTrue(b.x()>=-160&&b.X()<=160&&b.z()>=-160&&b.Z()<=160,"footprint");
  }h.assertTrue(min==-10&&max==149,"160 block full height");
  var root=new SimpleContainer(27);EdenLoot.fill(root,42,true);
  for(int i=0;i<27;i++)h.assertTrue(root.getItem(i).getCount()==1,"root single items");
  h.assertTrue(root.getItem(13).is(Item.ModItem.TRUTH_FRUIT.get()),"center truth fruit");
  for(int n=0;n<1000;n++){
   var chest=new SimpleContainer(27);EdenLoot.fill(chest,n,false);int stacks=0;
   for(int i=0;i<27;i++)if(!chest.getItem(i).isEmpty()){stacks++;h.assertTrue(chest.getItem(i).getCount()>=1&&chest.getItem(i).getCount()<=20,"reward count");}
   h.assertTrue(stacks>=2&&stacks<=8,"sparse chest");
  }
  var level=h.getLevel();var anchor=h.absolutePos(new BlockPos(8,8,8));
  var garden=new EdenStructure.Garden(anchor.getX(),90,anchor.getZ(),777);
  // Place the root-cache chunk, clipped to its actual chunk bounds.
  var rootPos=EdenBlueprint.CHESTS.get(20).offset(garden.x(),garden.y(),garden.z());
  int x=Math.floorDiv(rootPos.getX(),16)*16,z=Math.floorDiv(rootPos.getZ(),16)*16;
  var piece=new EdenPiece(garden,x,z);var bounds=new BoundingBox(x,80,z,x+15,239,z+15);
  var sentinel=new BlockPos(x-1,100,z);level.setBlock(sentinel,Blocks.DIAMOND_BLOCK.defaultBlockState(),2);
  piece.placeClipped(level,bounds);
  h.assertTrue(level.getBlockEntity(rootPos) instanceof ChestBlockEntity,"actual root chest");
  h.assertTrue(level.getBlockState(sentinel).is(Blocks.DIAMOND_BLOCK),"no out of chunk writes");
  var context=StructurePieceSerializationContext.fromLevel(level);
  var loaded=new EdenPiece(context,piece.createTag(context));
  h.assertTrue(loaded.getBoundingBox().equals(piece.getBoundingBox()),"saved bounds");
  h.succeed();
 }
}

