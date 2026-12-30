package org.ae2ts.ae2ts;

import net.minecraft.core.*;
import Item.ModItem;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.SchedulerCatalog;
import org.ae2ts.ae2ts.lithography.*;

@GameTestHolder("ae2ts_molecular") @PrefixGameTestTemplate(false)
public final class LithographyGameTests {
 @GameTest(template="empty",timeoutTicks=200)
 public static void whiteLensStartsCutsAndStopsOnObstruction(GameTestHelper h){
  var l=h.getLevel();l.setDayTime(6000);var origin=h.absolutePos(new BlockPos(40,180,40));
  for(int cx=-1;cx<=1;cx++)for(int cz=-1;cz<=1;cz++)l.setChunkForced((origin.getX()>>4)+cx,(origin.getZ()>>4)+cz,true);
  for(var c:LithographyStructure.cells())l.setBlock(origin.offset(c.pos()),c.state(),3);
  var input=(LithographyInputEntity)l.getBlockEntity(origin.offset(3,0,0));
  h.assertTrue(input!=null,"Input block exists");
  input.inventory().insertItem(0,new ItemStack(ModItem.ULTRAPURE_MONOCRYSTALLINE_SILICON.get()),false);
  var receiver=origin.offset(2,3,1);var lens=receiver.above(3);
  for(int y=1;y<=20;y++)l.setBlock(receiver.above(y),Blocks.AIR.defaultBlockState(),3);
  l.setBlock(lens.east(),org.ae2ts.ae2ts.block.ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
  l.setBlock(lens.west(),org.ae2ts.ae2ts.block.ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
  l.setBlock(lens,org.ae2ts.ae2ts.lens.LensRegistration.LENS.get().defaultBlockState(),3);
  h.runAfterDelay(10,()->{
   h.assertTrue(org.ae2ts.ae2ts.lens.LensBeam.receiverStrength(l,receiver)==13,"White beam strength="+org.ae2ts.ae2ts.lens.LensBeam.receiverStrength(l,receiver)+", source="+org.ae2ts.ae2ts.lens.LensBeam.emitted(l,lens,Direction.DOWN)+", port="+l.getBlockState(receiver));
   h.assertTrue(input.hasCutPower()&&input.control(2)&&input.running(),"Real white light enables cutting");
   org.ae2ts.ae2ts.lens.SpectrumNetwork.recalculate(l);
   var whitePort=(org.ae2ts.ae2ts.lens.PhotosensitivePortEntity)l.getBlockEntity(receiver);
   h.assertTrue(whitePort.received()!=null&&whitePort.received().color()==org.ae2ts.ae2ts.lens.PrismSpectrum.WHITE&&whitePort.received().strength()==13,"White port receives actual strength");
   h.assertTrue(!whitePort.beams().isEmpty()&&whitePort.beams().getFirst().color()==org.ae2ts.ae2ts.lens.PrismSpectrum.WHITE,"White port emits from back");
   var twoWhite=org.ae2ts.ae2ts.lens.SpectrumNetwork.combine(java.util.List.of(new org.ae2ts.ae2ts.lens.PrismSpectrum.Hit(receiver,Direction.UP,5,13),new org.ae2ts.ae2ts.lens.PrismSpectrum.Hit(receiver,Direction.NORTH,5,11)));
   h.assertTrue(twoWhite.color()==5&&twoWhite.strength()==24,"White bundles merge without resetting intensity");
   for(int tick=0;tick<LithographyInputEntity.CELL_TICKS;tick++)input.tickCut();
   h.assertTrue((input.cutRow(0)&(1<<15))!=0&&(input.cutRow(0)&1)==0,"Cut begins on absolute right edge");
   h.assertTrue(input.control(2),"Pause the first row");
   input.inventory().extractItem(0,1,false);
   input.inventory().insertItem(0,ModItem.ULTRAPURE_MONOCRYSTALLINE_SILICON.toStack(2),false);
   var output=input.getBlockPos().below();
   l.setBlock(output,Blocks.BARREL.defaultBlockState(),3);
   for(var pass:java.util.List.of(ChipSubstratePattern.FIRST,ChipSubstratePattern.SECOND)){
    for(var cut:pass.cuts())for(int row=cut.firstRow();row<=cut.lastRow();row++){
     while(input.row()!=row-1)h.assertTrue(input.control(input.row()<row-1?4:3),"Select row "+row);
     h.assertTrue(input.control(2),"Start row "+row);
     for(int i=0;i<cut.length()*LithographyInputEntity.CELL_TICKS;i++)input.tickCut();
     if(input.running())h.assertTrue(input.control(2),"Pause row "+row);
    }
    for(int y=0;y<16;y++)for(int x=0;x<16;x++)
     h.assertTrue(pass.etched(x,y)==((input.cutRow(y)&(1<<x))!=0),"JEI preview matches the wafer");
    h.assertTrue(input.control(0),"Rotate clockwise once");
   }
   h.assertTrue(input.control(5)&&input.inventory().getStackInSlot(0).getCount()==1,"One silicon consumed");
   var barrel=(net.minecraft.world.level.block.entity.BarrelBlockEntity)l.getBlockEntity(output);
   h.assertTrue(ItemStack.matches(barrel.getItem(0),ModItem.CHIP_SUBSTRATE.toStack()),"JEI strokes export one clean substrate");
   h.assertTrue(input.control(2),"Start another wafer for obstruction test");
  });
  h.runAfterDelay(22,()->{
   l.setBlock(receiver.above(),Blocks.STONE.defaultBlockState(),3);
   input.tickCut();
  });
  h.runAfterDelay(32,()->{h.assertTrue(!input.running()&&!input.hasCutPower(),"Obstruction stops real cutting");h.succeed();});
 }
 @GameTest(template="empty",timeoutTicks=100)
 public static void savedStructureAllMembersAndPersistentInput(GameTestHelper h){
  var l=h.getLevel();var origin=h.absolutePos(new BlockPos(10,12,10));
  for(var facing:Direction.values()){
   for(var c:LithographyStructure.cells())l.setBlock(origin.offset(SchedulerCatalog.orient(c.pos(),facing)),SchedulerCatalog.orient(c.state(),facing),3);
   h.assertTrue(LithographyStructure.matches(l,origin,facing),"Saved structure forms "+facing);
   LithographyInputEntity input=null;
   for(var c:LithographyStructure.cells())if(!c.state().isAir()){
    var clicked=origin.offset(SchedulerCatalog.orient(c.pos(),facing));var formed=LithographyStructure.find(l,clicked);
    h.assertTrue(formed!=null&&formed.contains(clicked),"Every member finds machine "+clicked);
    input=(LithographyInputEntity)l.getBlockEntity(formed.input());
   }
   h.assertTrue(input!=null,"Unique input entity");
   var handler=input.input();
   h.assertTrue(handler.insertItem(0,new ItemStack(Items.DIAMOND,3),false).getCount()==3,"Other items rejected");
   h.assertTrue(handler.insertItem(0,new ItemStack(ModItem.ULTRAPURE_MONOCRYSTALLINE_SILICON.get(),17),true).isEmpty()&&input.inventory().getStackInSlot(0).isEmpty(),"Simulate never consumes");
   h.assertTrue(handler.insertItem(0,new ItemStack(ModItem.ULTRAPURE_MONOCRYSTALLINE_SILICON.get(),17),false).isEmpty(),"Formed input accepts");
   h.assertTrue(handler.extractItem(0,17,false).isEmpty(),"External input cannot extract");
   var saved=input.saveWithoutMetadata(l.registryAccess());input.inventory().setStackInSlot(0,ItemStack.EMPTY);input.loadWithComponents(saved,l.registryAccess());
   h.assertTrue(input.inventory().getStackInSlot(0).getCount()==17,"Buffer survives NBT reload");
   h.assertTrue(!input.control(2)&&!input.running(),"No light cannot start cutting");
   h.assertTrue(!input.control(3)&&input.row()==0,"Top boundary does not move");
   for(int move=0;move<15;move++)h.assertTrue(input.control(4),"Move one row down");
   h.assertTrue(!input.control(4)&&input.row()==15,"Bottom boundary does not move");
   var pattern=input.saveWithoutMetadata(l.registryAccess());int[] cutRows=new int[16];cutRows[0]=1<<15;pattern.putIntArray("CutRows",cutRows);input.loadWithComponents(pattern,l.registryAccess());
   h.assertTrue(input.control(0)&&input.cutRow(15)==(1<<15)&&input.cutRow(0)==0,"Clockwise rotates top right to bottom right");
   h.assertTrue(input.control(1)&&input.cutRow(0)==(1<<15)&&input.cutRow(15)==0,"Counterclockwise restores cut pattern");
   int beforeExport=input.inventory().getStackInSlot(0).getCount();
   h.assertTrue(!input.exportChip()&&!input.pendingExport().isEmpty(),"No receiver retains pending etched item");
   h.assertTrue(input.inventory().getStackInSlot(0).getCount()==beforeExport-1,"Export consumes exactly one silicon");
   var pending=input.saveWithoutMetadata(l.registryAccess());input.loadWithComponents(pending,l.registryAccess());
   var patternData=input.pendingExport().getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
   h.assertTrue(patternData.getIntArray("EtchRows")[0]==(1<<15),"Pending export preserves actual rotated pattern through save");
   h.assertTrue(!input.exportChip()&&input.inventory().getStackInSlot(0).getCount()==beforeExport-1,"Retry does not consume a second wafer");
   var formedForExport=LithographyStructure.find(l,input.getBlockPos());
   BlockPos containerPos=null;for(var side:Direction.values()){var candidate=input.getBlockPos().relative(side);if(!formedForExport.contains(candidate)){containerPos=candidate;break;}}
   h.assertTrue(containerPos!=null,"Input has exterior container face");l.setBlock(containerPos,Blocks.BARREL.defaultBlockState(),3);
   h.assertTrue(input.exportChip()&&input.pendingExport().isEmpty(),"Pending chip inserts into adjacent real barrel");
   var barrel=(net.minecraft.world.level.block.entity.BarrelBlockEntity)l.getBlockEntity(containerPos);
   h.assertTrue(barrel.getItem(0).is(ModItem.ETCHED_MONOCRYSTALLINE_SILICON.get())&&barrel.getItem(0).getCount()==1,"Container receives exactly one etched wafer");
   int[] substrate={0,0,0,65535,4097,4097,4097,4097,4097,4223,4160,4160,4160,4160,4160,4223};
   h.assertTrue(LithographyInputEntity.isChipSubstratePattern(substrate),"Screenshot pattern matches");
   for(int bit=0;bit<256;bit++){var wrong=substrate.clone();wrong[bit/16]^=1<<(bit%16);h.assertTrue(!LithographyInputEntity.isChipSubstratePattern(wrong),"One-cell mismatch rejects "+bit);}
   var substrateState=input.saveWithoutMetadata(l.registryAccess());substrateState.putIntArray("CutRows",substrate);input.loadWithComponents(substrateState,l.registryAccess());
   h.assertTrue(input.exportChip()&&barrel.getItem(1).is(ModItem.CHIP_SUBSTRATE.get()),"Exact screenshot exports chip substrate into real container");
   barrel.clearContent();l.setBlock(containerPos,Blocks.AIR.defaultBlockState(),3);
   var air=LithographyStructure.cells().stream().filter(c->c.state().isAir()).findFirst().orElseThrow();var pos=origin.offset(SchedulerCatalog.orient(air.pos(),facing));
   l.setBlock(pos,Blocks.STONE.defaultBlockState(),3);
   h.assertTrue(LithographyStructure.find(l,input.getBlockPos())==null,"Occupied internal space prevents opening");
   h.assertTrue(handler.insertItem(1,new ItemStack(ModItem.ULTRAPURE_MONOCRYSTALLINE_SILICON.get()),false).getCount()==1,"Invalid structure rejects external input");
   input.inventory().setStackInSlot(0,ItemStack.EMPTY);
   for(var c:LithographyStructure.cells())l.setBlock(origin.offset(SchedulerCatalog.orient(c.pos(),facing)),Blocks.AIR.defaultBlockState(),3);
  }
  h.succeed();
 }
}




