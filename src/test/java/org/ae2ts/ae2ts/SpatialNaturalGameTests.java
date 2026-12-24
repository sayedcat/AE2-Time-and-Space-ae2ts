package org.ae2ts.ae2ts;
import Item.ModItem;
import java.util.*;
import appeng.api.ids.AETags;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crystal.*;
import org.ae2ts.ae2ts.dimension.*;
import org.ae2ts.ae2ts.meinterface.TimePartAttachedProduction;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class SpatialNaturalGameTests {
 private static class Rolls extends LegacyRandomSource {final int[] values;int index;Rolls(int... v){super(1);values=v;}@Override public int nextInt(int b){if(index>=values.length)throw new AssertionError("Unexpected roll "+b);return values[index++];}}
 private static ServerLevel realm(GameTestHelper h){return h.getLevel().getServer().getLevel(TimeCollapseDimension.KEY);}
 private static final BlockPos POS=new BlockPos(60,40,60);
 private static void setup(ServerLevel l){l.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0,l.getServer());l.setChunkForced(POS.getX()>>4,POS.getZ()>>4,true);l.setBlock(POS,SpatialCrystalRegistration.MOTHER_ROCK.get().defaultBlockState(),3);clear(l);}
 private static void clear(ServerLevel l){for(var d:Direction.values())l.setBlock(POS.relative(d),Blocks.AIR.defaultBlockState(),3);}
 private static void natural(ServerLevel l,BlockPos p,int... rolls){SpatialMotherRockBlock.naturalTick(l,p,()->l.getBlockState(p).randomTick(l,p,new Rolls(rolls)));}
 @GameTest(template="empty",batch="spatialNatural") public static void sameCertusChanceFacesStagesWaterAndFlawlessStability(GameTestHelper h){
  var l=realm(h);setup(l);
  var stages=List.of(SpatialCrystalRegistration.BUD.get(),SpatialCrystalRegistration.SEEDLING.get(),SpatialCrystalRegistration.PLANT.get(),SpatialCrystalRegistration.CLUSTER.get());
  for(var face:Direction.values())for(boolean water:new boolean[]{false,true}){
   clear(l);var target=POS.relative(face);if(water)l.setBlock(target,Blocks.WATER.defaultBlockState(),3);
   for(var stage:stages){natural(l,POS,0,face.ordinal());var state=l.getBlockState(target);h.assertTrue(state.is(stage)&&state.getValue(AmethystClusterBlock.FACING)==face&&state.getValue(AmethystClusterBlock.WATERLOGGED)==water,"Four exact Certus growth steps and water/facing "+face);h.assertTrue(l.getBlockState(POS).is(SpatialCrystalRegistration.MOTHER_ROCK.get()),"Flawless mother never decays");}
   natural(l,POS,0,face.ordinal());h.assertTrue(l.getBlockState(target).is(SpatialCrystalRegistration.CLUSTER.get()),"Mature cluster never grows again");
  }
  clear(l);for(int roll=1;roll<5;roll++)natural(l,POS,roll);h.assertTrue(l.getBlockState(POS.above()).isAir(),"Four nonzero rolls do not grow");
  l.setBlock(POS.above(),Blocks.STONE.defaultBlockState(),3);natural(l,POS,0,Direction.UP.ordinal());h.assertTrue(l.getBlockState(POS.above()).is(Blocks.STONE),"Solid obstruction retained");
  l.setBlock(POS.above(),SpatialCrystalRegistration.BUD.get().defaultBlockState().setValue(AmethystClusterBlock.FACING,Direction.EAST),3);natural(l,POS,0,Direction.UP.ordinal());h.assertTrue(l.getBlockState(POS.above()).is(SpatialCrystalRegistration.BUD.get()),"Wrong-facing bud does not advance");
  clear(l);l.removeBlock(POS,false);h.succeed();
 }
 @GameTest(template="empty",batch="spatialAccelerator") public static void directAcceleratorsOtherDimensionsDeniedButInterfaceProductionAllowed(GameTestHelper h){
  var l=realm(h);setup(l);var state=l.getBlockState(POS);
  h.assertTrue(!state.is(AETags.GROWTH_ACCELERATABLE),"AE growth accelerator tag excluded");
  for(int i=0;i<100;i++)state.randomTick(l,POS,new Rolls());
  for(var d:Direction.values())h.assertTrue(l.getBlockState(POS.relative(d)).isAir(),"Direct random-tick acceleration cannot grow "+d);
  var p=h.absolutePos(new BlockPos(3,3,3));h.getLevel().setBlock(p,state,3);
  SpatialMotherRockBlock.naturalTick(h.getLevel(),p,()->state.randomTick(h.getLevel(),p,new Rolls()));
  for(var d:Direction.values())h.assertTrue(!h.getLevel().getBlockState(p.relative(d)).is(SpatialCrystalRegistration.BUD.get()),"Overworld never grows even from natural scope");
  h.assertTrue(TimePartAttachedProduction.motherProduct(l,state).equals(appeng.api.stacks.AEItemKey.of(SpatialCrystalRegistration.CRYSTAL.get())),"User-authorized interface production is independent from forbidden growth acceleration");
  h.assertTrue(!state.hasBlockEntity(),"No ticker to accelerate");
  natural(l,POS,0,Direction.UP.ordinal());h.assertTrue(l.getBlockState(POS.above()).is(SpatialCrystalRegistration.BUD.get()),"Denied accelerated calls cannot poison later natural growth");
  clear(l);l.removeBlock(POS,false);h.succeed();
 }
 @GameTest(template="empty",batch="spatialChunk",timeoutTicks=100) public static void actualServerChunkSelectionGrowsButDirectTicksDoNot(GameTestHelper h){
  var l=realm(h);setup(l);var chunk=l.getChunkAt(POS);
  for(int i=0;i<24;i++)l.tickChunk(chunk,4096);
  int grown=0;for(var d:Direction.values()){var s=l.getBlockState(POS.relative(d));if(s.is(SpatialCrystalRegistration.BUD.get())||s.is(SpatialCrystalRegistration.SEEDLING.get())||s.is(SpatialCrystalRegistration.PLANT.get())||s.is(SpatialCrystalRegistration.CLUSTER.get()))grown++;}
  h.assertTrue(grown>0,"Actual ServerLevel.tickChunk random selection invokes scoped natural growth");
  clear(l);for(int i=0;i<500;i++)l.getBlockState(POS).randomTick(l,POS,l.random);
  for(var d:Direction.values())h.assertTrue(l.getBlockState(POS.relative(d)).isAir(),"Ordinary accelerator calls cannot use expired native scope");
  l.removeBlock(POS,false);h.succeed();
 }
 @GameTest(template="empty",batch="spatialLoot") public static void fixedCrystalDustDropsAllFortuneLevelsAndSilk(GameTestHelper h){
  var l=h.getLevel();var p=h.absolutePos(new BlockPos(3,3,3));
  var blocks=List.of(SpatialCrystalRegistration.BUD.get(),SpatialCrystalRegistration.SEEDLING.get(),SpatialCrystalRegistration.PLANT.get(),SpatialCrystalRegistration.CLUSTER.get());
  for(int i=0;i<4;i++)for(int fortune:new int[]{0,1,3,10,255})for(int trial=0;trial<12;trial++){
   var pick=new ItemStack(Items.IRON_PICKAXE);if(fortune>0)pick.enchant(l.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE),fortune);
   var drops=Block.getDrops(blocks.get(i).defaultBlockState(),l,p,null,null,pick);
   h.assertTrue(drops.size()==1&&drops.getFirst().is(i==3?SpatialCrystalRegistration.CRYSTAL.get():SpatialCrystalRegistration.SPATIAL_DUST.get())&&drops.getFirst().getCount()==(i==3?4:1),"Fortune never changes fixed mature4/immature1 yield "+fortune);
  }
  for(var b:blocks){var silk=new ItemStack(Items.IRON_PICKAXE);silk.enchant(l.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH),1);var loot=Block.getDrops(b.defaultBlockState(),l,p,null,null,silk);h.assertTrue(loot.size()==1&&loot.getFirst().is(b.asItem())&&loot.getFirst().getCount()==1,"Silk returns stage itself");}
  h.succeed();
 }
 @GameTest(template="empty",batch="spatialActualAccelerator",timeoutTicks=160) public static void actualPoweredAeAcceleratorLeavesSpatialUntouched(GameTestHelper h){
  var l=h.getLevel();l.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0,l.getServer());
  var accelerator=h.absolutePos(new BlockPos(3,3,3));
  l.setBlock(accelerator,AEBlocks.GROWTH_ACCELERATOR.block().defaultBlockState(),3);
  var be=(appeng.blockentity.misc.GrowthAcceleratorBlockEntity)l.getBlockEntity(accelerator);
  var spatial=accelerator.east();var certus=accelerator.west();
  l.setBlock(spatial,SpatialCrystalRegistration.MOTHER_ROCK.get().defaultBlockState(),3);
  l.setBlock(certus,AEBlocks.FLAWLESS_BUDDING_QUARTZ.block().defaultBlockState(),3);
  h.runAfterDelay(50,()->{
   try{
    var tick=appeng.blockentity.misc.GrowthAcceleratorBlockEntity.class.getDeclaredMethod("onTick",int.class);tick.setAccessible(true);
    for(int i=0;i<250;i++){be.injectAEPower(10000,appeng.api.config.Actionable.MODULATE);tick.invoke(be,1);}
    int grown=0;for(var d:Direction.values()){
     var s=l.getBlockState(certus.relative(d));if(s.is(AEBlocks.SMALL_QUARTZ_BUD.block())||s.is(AEBlocks.MEDIUM_QUARTZ_BUD.block())||s.is(AEBlocks.LARGE_QUARTZ_BUD.block())||s.is(AEBlocks.QUARTZ_CLUSTER.block()))grown++;
     h.assertTrue(!l.getBlockState(spatial.relative(d)).is(SpatialCrystalRegistration.BUD.get()),"Real powered accelerator cannot create a spatial bud");
    }
    h.assertTrue(grown>0,"Same powered accelerator actually grows control Certus mother");
    h.succeed();
   }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
  });
 }

}
