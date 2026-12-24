package org.ae2ts.ae2ts;
import appeng.api.config.Actionable;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.motherrock.*;
import org.ae2ts.ae2ts.crystal.*;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.vector.work.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class MotherAccelerationGameTests {
 @GameTest(template="empty",timeoutTicks=160)
 public static void paidRealGrowthAndSpatialExclusion(GameTestHelper h){
  var l=h.getLevel();h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());var cable=h.absolutePos(new BlockPos(2,1,1));
  appeng.api.parts.PartHelper.setPart(l,cable,null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
  var part=appeng.api.parts.PartHelper.setPart(l,cable,Direction.UP,null,TimeTechInterfaceRegistration.SURPASS_PART.get());
  h.setBlock(3,1,1,AEBlocks.DRIVE.block());var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));drive.getInternalInventory().setItemDirect(0,Item.ModItem.TIME_STORAGE_CELL_256K.toStack());
  h.runAtTickTime(80,()->{
   var pos=cable.above();var inv=part.timeLogic().grid().getStorageService().getInventory();var source=part.timeLogic().source();
   part.toggleAcceleration(3);WorkTimeCollection.refresh(part);
   l.setBlock(pos,TimeCrystalMotherRockRegistration.ENTROPY_INCREASED_FLAWLESS.get().defaultBlockState(),3);
   inv.insert(TimeKey.INSTANCE,3999,Actionable.MODULATE,source);MotherRockAcceleration.tick(l,pos);
   h.assertTrue(inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,source)==3999,"Insufficient time leaves balance intact");
   for(var d:Direction.values())if(d!=Direction.DOWN)h.assertTrue(l.isEmptyBlock(pos.relative(d)),"No unpaid growth");
   inv.insert(TimeKey.INSTANCE,1,Actionable.MODULATE,source);MotherRockAcceleration.tick(l,pos);
   h.assertTrue(inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,source)==0,"1024x costs exactly 4 B");
   h.assertTrue(java.util.Arrays.stream(Direction.values()).anyMatch(d->l.getBlockState(pos.relative(d)).is(TimeCrystalGrowthRegistration.CLUSTER.get())),"Real time crystals mature from paid growth");
   inv.insert(TimeKey.INSTANCE,4000,Actionable.MODULATE,source);MotherRockAcceleration.tick(l,pos);
   h.assertTrue(inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,source)==4000,"Duplicate same tick costs nothing");
   h.runAfterDelay(1,()->{
    for(var d:Direction.values())if(d!=Direction.DOWN)l.removeBlock(pos.relative(d),false);
    l.setBlock(pos,SpatialCrystalRegistration.MOTHER_ROCK.get().defaultBlockState(),3);long before=inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,source);MotherRockAcceleration.tick(l,pos);
    h.assertTrue(inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,source)==before,"Spatial mother is excluded without charge");
    l.setDayTime(1000);l.setBlock(pos,LuxMotherRockRegistration.SPARKLING.block().get().defaultBlockState(),3);
    inv.insert(TimeKey.INSTANCE,4000,Actionable.MODULATE,source);MotherRockAcceleration.tick(l,pos);
    h.runAfterDelay(8,()->{
     inv.insert(TimeKey.INSTANCE,100000,Actionable.MODULATE,source);
     h.assertTrue(LuxMotherRockBlock.environmentalLight(l,pos)>12,"Actual Lux surface illuminated");
     MotherRockAcceleration.tick(l,pos);
     h.runAfterDelay(3,()->{h.assertTrue(java.util.Arrays.stream(Direction.values()).anyMatch(d->l.getBlockState(pos.relative(d)).is(LuxCrystalGrowthRegistration.CLUSTER.block().get())),"Real Lux crystals mature under daylight");h.succeed();});
    });
   });
  });
 }
}
