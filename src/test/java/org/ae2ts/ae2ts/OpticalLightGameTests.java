package org.ae2ts.ae2ts;

import Item.ModItem;
import java.util.*;
import appeng.api.parts.*;
import appeng.api.networking.*;
import appeng.api.config.*;
import appeng.api.stacks.AEItemKey;
import appeng.api.networking.security.IActionSource;
import appeng.core.definitions.*;
import appeng.parts.networking.CablePart;
import appeng.blockentity.storage.DriveBlockEntity;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.ae2ts.ae2ts.dimension.*;
import org.ae2ts.ae2ts.dimension.portal.*;
import org.ae2ts.ae2ts.fiber.*;
import org.ae2ts.ae2ts.lens.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class OpticalLightGameTests {
 static ServerLevel realm(GameTestHelper h){return h.getLevel().getServer().getLevel(TimeCollapseDimension.KEY);}
 static void clean(ServerLevel l){
  // All fifty-cell approaches must remain loaded for the whole asynchronous test.
  for(int x=-4;x<=3;x++)for(int z=-4;z<=1;z++){l.setChunkForced(x,z,true);l.getChunk(x,z);}
  for(var p:BlockPos.betweenClosed(new BlockPos(-51,0,-51),new BlockPos(51,6,16)))l.removeBlock(p,false);
 }
 static CablePart fiber(ServerLevel l,BlockPos p,boolean dense){return (CablePart)PartHelper.setPart(l,p,null,null,(IPartItem<?>)(dense?ModItem.DENSE_OPTICAL_FIBER.get():ModItem.SMART_OPTICAL_FIBER.get()));}
 static DriveBlockEntity drive(ServerLevel l,BlockPos p){l.setBlock(p,AEBlocks.DRIVE.block().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,Direction.SOUTH),3);return (DriveBlockEntity)l.getBlockEntity(p);}
 static void ray(ServerLevel l){CollapseLight.clientRays(l,List.of(new CollapseLight.Ray(Direction.SOUTH,9,-1)));}
 static void eq(GameTestHelper h,double actual,double expected,String name){h.assertTrue(Math.abs(actual-expected)<0.00001,name+" actual="+actual+" expected="+expected);}
 @GameTest(template="empty",batch="opticalLightAll",timeoutTicks=160)
 public static void allFiveKindsExactIntensityNotAmbientAndChannelCaps(GameTestHelper h){
  var l=realm(h);CrystalLightGameTests.force(l,BlockPos.ZERO);clean(l);variant(h,l,0);
 }
 static void variant(GameTestHelper h,ServerLevel l,int i){
  var items=List.of(ModItem.OPTICAL_FIBER.get(),ModItem.COVERED_OPTICAL_FIBER.get(),ModItem.SMART_OPTICAL_FIBER.get(),ModItem.DENSE_OPTICAL_FIBER.get(),ModItem.DENSE_COVERED_OPTICAL_FIBER.get());
  var p=new BlockPos(0,2,i*3);var part=(CablePart)PartHelper.setPart(l,p,null,null,(IPartItem<?>)items.get(i));
  h.runAfterDelay(15,()->{
    ray(l);int intensity=15-p.getZ();h.assertTrue(OpticalLightNetwork.generatedFE(part.getGridNode())==intensity*50_000L,"Every optical variant accepts actual strength "+intensity);
    var service=(appeng.me.service.PathingService)part.getGridNode().getGrid().getPathingService();service.setForcedChannelMode(appeng.api.networking.pathing.ChannelMode.X4);
    h.assertTrue(part.getGridNode().getMaxChannels()==(i<3?4:8),"Lit field keeps fixed thin/dense capacity under X4");
    CollapseLight.clientRays(l,List.of());l.setBlock(p.east(),Blocks.GLOWSTONE.defaultBlockState(),3);
    h.assertTrue(OpticalLightNetwork.generatedFE(part.getGridNode())==0,"Ambient glowstone is not a real beam source");l.removeBlock(p.east(),false);
    l.removeBlock(p,false);
    if(i+1<items.size())variant(h,l,i+1);else{clean(l);h.succeed();}
  });
 }
 @GameTest(template="empty",batch="opticalLightBudget",timeoutTicks=140)
 public static void exactPerTickBudgetSimulationShadowAndNoBanking(GameTestHelper h){
  var l=realm(h);var p=new BlockPos(0,2,4);CrystalLightGameTests.force(l,p);clean(l);var part=fiber(l,p,false);var shadow=fiber(l,p.south(),false);
  h.runAfterDelay(35,()->{
   ray(l);var node=part.getGridNode();var grid=node.getGrid();var energy=grid.getEnergyService();
   h.assertTrue(OpticalLightNetwork.illumination(node)==11,"Opaque first cable receives actual incoming strength eleven");
   h.assertTrue(OpticalLightNetwork.generatedFE(node)==550_000,"Eleven times fifty thousand FE-equivalent per tick");
   h.assertTrue(OpticalLightNetwork.illumination(shadow.getGridNode())==0,"Second cable behind opaque receiver is not independently irradiated");
   double budget=PowerUnit.FE.convertTo(PowerUnit.AE,550_000);long now=l.getGameTime();l.getServer().getWorldData().overworldData().setGameTime(now+10);
   try{
    eq(h,energy.extractAEPower(budget+1,Actionable.SIMULATE,PowerMultiplier.ONE),budget,"Simulation sees exact full optical budget");
    eq(h,energy.extractAEPower(budget+1,Actionable.SIMULATE,PowerMultiplier.ONE),budget,"Repeated simulation never debits");
    eq(h,energy.extractAEPower(budget/4,Actionable.MODULATE,PowerMultiplier.ONE),budget/4,"First draw consumes optical energy");
    eq(h,energy.extractAEPower(budget,Actionable.MODULATE,PowerMultiplier.ONE),budget*3/4,"Second draw limited to remaining same-tick energy");
    eq(h,energy.extractAEPower(1,Actionable.MODULATE,PowerMultiplier.ONE),0,"No repeat generation from multiple calls in one tick");
    l.getServer().getWorldData().overworldData().setGameTime(now+11);
    eq(h,energy.extractAEPower(budget*2,Actionable.SIMULATE,PowerMultiplier.ONE),budget,"Next tick regenerates one tick only");
    l.getServer().getWorldData().overworldData().setGameTime(now+1000);
    eq(h,energy.extractAEPower(budget*2,Actionable.SIMULATE,PowerMultiplier.ONE),budget,"No offline or idle accumulation");
    l.setBlock(new BlockPos(0,2,-10),Blocks.STONE.defaultBlockState(),3);
    eq(h,energy.extractAEPower(1,Actionable.SIMULATE,PowerMultiplier.ONE),0,"Approach obstruction immediately prevents generation");
    h.assertTrue(node.getMaxChannels()==0&&!node.meetsChannelRequirements(),"Dark network cannot carry channels");
    l.removeBlock(new BlockPos(0,2,-10),false);
    eq(h,energy.injectPower(100,Actionable.MODULATE),100,"No electrical energy enters optical budget");
    eq(h,energy.getStoredPower(),0,"Optical energy never becomes stored AE electricity");
   }finally{l.getServer().getWorldData().overworldData().setGameTime(now);CollapseLight.clientRays(l,List.of());clean(l);}
   h.succeed();
  });
 }
 @GameTest(template="empty",batch="opticalLightAdditive",timeoutTicks=130)
 public static void twoActualReceiversAddExactlyAndSplitCannotRegenerate(GameTestHelper h){
  var l=realm(h);CrystalLightGameTests.force(l,BlockPos.ZERO);CrystalLightGameTests.force(l,new BlockPos(-50,2,0));clean(l);var first=fiber(l,new BlockPos(0,2,4),true);var second=fiber(l,new BlockPos(4,2,0),true);
  fiber(l,new BlockPos(0,3,4),true);
  for(int x=1;x<=4;x++)fiber(l,new BlockPos(x,3,4),true);
  for(int z=0;z<4;z++)fiber(l,new BlockPos(4,3,z),true);
  h.runAfterDelay(35,()->{
   CollapseLight.clientRays(l,List.of(new CollapseLight.Ray(Direction.SOUTH,9,-1),new CollapseLight.Ray(Direction.EAST,9,-1)));
   var grid=first.getGridNode().getGrid();h.assertTrue(grid==second.getGridNode().getGrid(),"Two receivers share actual optical network");
   double budget=PowerUnit.FE.convertTo(PowerUnit.AE,1_100_000);long now=l.getGameTime();l.getServer().getWorldData().overworldData().setGameTime(now+10);
   try{
    eq(h,grid.getEnergyService().extractAEPower(budget*2,Actionable.MODULATE,PowerMultiplier.ONE),budget,"Both independent illuminated nodes contribute once");
    l.removeBlock(new BlockPos(4,3,2),false);
    eq(h,first.getGridNode().getGrid().getEnergyService().extractAEPower(100,Actionable.MODULATE,PowerMultiplier.ONE),0,"Grid split cannot recreate spent source budget");
    eq(h,second.getGridNode().getGrid().getEnergyService().extractAEPower(100,Actionable.MODULATE,PowerMultiplier.ONE),0,"Other split also retains source debt");
   }finally{l.getServer().getWorldData().overworldData().setGameTime(now);CollapseLight.clientRays(l,List.of());clean(l);}
   h.succeed();
  });
 }
 @GameTest(template="empty",batch="opticalLightIsolation",timeoutTicks=140)
 public static void ordinaryCableBatteryFeAndRemoteConnectionStayBlocked(GameTestHelper h){
  var l=realm(h);CrystalLightGameTests.force(l,BlockPos.ZERO);clean(l);var part=fiber(l,new BlockPos(0,2,4),false);
  var regular=(CablePart)PartHelper.setPart(l,new BlockPos(1,2,4),null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
  var local=drive(l,new BlockPos(0,2,5));var remote=drive(l,new BlockPos(2,2,4));
  l.setBlock(new BlockPos(-1,2,4),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
  l.setBlock(new BlockPos(-2,2,4),AEBlocks.ENERGY_ACCEPTOR.block().defaultBlockState(),3);
  h.runAfterDelay(40,()->{
   ray(l);h.assertTrue(part.getGridNode().getGrid()!=regular.getGridNode().getGrid(),"Field optical cable cannot connect to ordinary cable");
   h.assertTrue(!remote.getMainNode().getNode().meetsChannelRequirements()&&regular.getGridNode().getMaxChannels()==0,"Ordinary cable has no channels in field");
   h.assertTrue(OpticalLightNetwork.generatedFE(part.getGridNode())==550_000,"Lit optical node works without electric supply");
   var cell=(appeng.blockentity.networking.CreativeEnergyCellBlockEntity)l.getBlockEntity(new BlockPos(-1,2,4));eq(h,cell.extractAEPower(100,Actionable.MODULATE,PowerMultiplier.ONE),0,"Creative battery still cannot supply electricity");
   var fe=l.getCapability(Capabilities.EnergyStorage.BLOCK,new BlockPos(-2,2,4),Direction.UP);
   h.assertTrue(fe!=null&&fe.receiveEnergy(100,false)==0&&fe.extractEnergy(100,false)==0,"Actual FE capability remains sealed");
   var bridge=GridHelper.createConnection(part.getGridNode(),remote.getMainNode().getNode());
   eq(h,part.getGridNode().getGrid().getEnergyService().extractAEPower(1,Actionable.SIMULATE,PowerMultiplier.ONE),0,"Manual remote connection through ordinary cable cannot export light energy");
   bridge.destroy();CollapseLight.clientRays(l,List.of());clean(l);h.succeed();
  });
 }
 @GameTest(template="empty",batch="opticalLightReal",timeoutTicks=340)
 public static void actualImportedBeamPowersDriveChannelsDarkStopsAndRelightRecovers(GameTestHelper h){
  var l=realm(h);CrystalLightGameTests.force(l,BlockPos.ZERO);clean(l);
  var p=new BlockPos(0,2,4);var part=fiber(l,p,false);var second=fiber(l,p.south(),false);var drive=drive(l,p.south(2));drive.getInternalInventory().setItemDirect(0,AEItems.ITEM_CELL_1K.stack());
  var outer=h.getLevel();outer.setDayTime(6000);outer.updateSkyBrightness();outer.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false,outer.getServer());
  var center=h.absolutePos(new BlockPos(400,240,0));CrystalLightGameTests.force(outer,center);var mirror=center.north(7);var source=mirror.above(2);
  CrystalLightGameTests.mount(outer,source,false,Direction.SOUTH);CrystalLightGameTests.mount(outer,mirror,true,Direction.SOUTH);
  outer.setBlock(center,TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState(),3);var field=(TimeCollapsePortalBlockEntity)outer.getBlockEntity(center);var tag=field.saveWithoutMetadata(outer.registryAccess());tag.putInt("FormationTicks",160);field.loadWithComponents(tag,outer.registryAccess());
  h.runAfterDelay(100,()->{
   h.assertTrue(field.isExcited()&&OpticalLightNetwork.generatedFE(part.getGridNode())==550_000,"Real imported Y2 beam reaches optical receiver strength eleven");
   h.assertTrue(drive.getMainNode().isActive()&&second.isPowered(),"Actual light powers attached drive and carries channel along dark downstream fiber; safe="+OpticalLightNetwork.safe(part.getGridNode().getGrid())+", lit="+OpticalLightNetwork.of(part.getGridNode().getGrid()).illuminated(part.getGridNode().getGrid())+", powered="+drive.getMainNode().isPowered()+", booted="+drive.getMainNode().hasGridBooted()+", channels="+drive.getMainNode().getNode().getUsedChannels()+", max="+part.getGridNode().getMaxChannels()+", draw="+part.getGridNode().getGrid().getEnergyService().getIdlePowerUsage()+", extract="+part.getGridNode().getGrid().getEnergyService().extractAEPower(1,Actionable.SIMULATE,PowerMultiplier.ONE));
   var inv=part.getGridNode().getGrid().getStorageService().getInventory();h.assertTrue(inv.insert(AEItemKey.of(Items.DIAMOND),37,Actionable.MODULATE,IActionSource.empty())==37,"Optically powered actual disk accepts materials");
   l.setBlock(new BlockPos(0,2,-10),Blocks.STONE.defaultBlockState(),3);
   h.assertTrue(!drive.getMainNode().getNode().isActive()&&part.getGridNode().getMaxChannels()==0,"Beam obstruction stops light and channel availability immediately");
  });
  h.runAfterDelay(140,()->{h.assertTrue(!drive.getMainNode().isActive(),"No stored optical power keeps dark grid alive");l.removeBlock(new BlockPos(0,2,-10),false);});
  h.runAfterDelay(215,()->{
   h.assertTrue(drive.getMainNode().isActive(),"Relight automatically boots power and channels again");
   var inv=part.getGridNode().getGrid().getStorageService().getInventory();h.assertTrue(inv.extract(AEItemKey.of(Items.DIAMOND),99,Actionable.MODULATE,IActionSource.empty())==37,"Relight preserves exact physical disk inventory");
   outer.setDayTime(18000);outer.updateSkyBrightness();
  });
  h.runAfterDelay(245,()->{
   h.assertTrue(!field.isExcited()&&!drive.getMainNode().isActive(),"Real night removes imported source and channel power");
   outer.removeBlock(center,false);outer.removeBlock(source,false);outer.removeBlock(mirror,false);CollapseLight.clientRays(l,List.of());clean(l);h.succeed();
  });
 }
}
