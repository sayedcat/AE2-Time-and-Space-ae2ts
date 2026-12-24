from pathlib import Path
p=Path('src/test/java/org/ae2ts/ae2ts/SpacetimeControllerGameTests.java');s=p.read_text();i=s.rfind('}');s=s[:i]+'''
 @GameTest(template="empty",timeoutTicks=180)
 public static void mixedControllerDenseTransit(GameTestHelper h){
  h.setBlock(1,1,1,AEBlocks.CONTROLLER.block());h.setBlock(1,2,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
  h.setBlock(3,1,1,Ae2ts.SPACETIME_CONTROLLER.get());
  var loads=new java.util.ArrayList<appeng.api.networking.IManagedGridNode>();
  h.runAtTickTime(30,()->{
   var a=(SpacetimeControllerEntity)h.getBlockEntity(new BlockPos(3,1,1));
   var vanilla=(appeng.blockentity.networking.ControllerBlockEntity)h.getBlockEntity(new BlockPos(1,1,1));
   var bridge=appeng.api.networking.GridHelper.createManagedNode(new Object(),new appeng.api.networking.IGridNodeListener<Object>(){public void onSaveChanges(Object o,appeng.api.networking.IGridNode n){}}).setFlags(appeng.api.networking.GridFlags.DENSE_CAPACITY);
   bridge.create(h.getLevel(),null);loads.add(bridge);
   appeng.api.networking.GridHelper.createConnection(vanilla.getGridNode(),bridge.getNode());appeng.api.networking.GridHelper.createConnection(bridge.getNode(),a.getGridNode());
   for(int k=0;k<33;k++){
    var n=appeng.api.networking.GridHelper.createManagedNode(new Object(),new appeng.api.networking.IGridNodeListener<Object>(){public void onSaveChanges(Object o,appeng.api.networking.IGridNode n){}}).setFlags(appeng.api.networking.GridFlags.REQUIRE_CHANNEL);
    n.create(h.getLevel(),null);appeng.api.networking.GridHelper.createConnection(a.getGridNode(),n.getNode());loads.add(n);
   }
   h.runAfterDelay(40,()->{
    h.assertTrue(a.fallback()&&a.getMainNode().getGrid().getPathingService().getControllerState()==ControllerState.CONTROLLER_ONLINE,"Vanilla remains controller while spacetime downgrades");
    h.assertTrue(loads.stream().skip(1).filter(n->n.getNode().isActive()).count()==32,"Dense fallback transmits exactly 32 actual channels");
    loads.forEach(appeng.api.networking.IManagedGridNode::destroy);h.succeed();
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=30)
 public static void energyConservationAndSave(GameTestHelper h){
  h.setBlock(1,1,1,Ae2ts.SPACETIME_CONTROLLER.get());var a=(SpacetimeControllerEntity)h.getBlockEntity(new BlockPos(1,1,1));
  double per=appeng.api.config.PowerUnit.FE.convertTo(appeng.api.config.PowerUnit.AE,1);
  a.setInternalCurrentPower(32_000_000);var e=a.getEnergyStorage(Direction.DOWN);e.receiveEnergy(16_000_000,false);a.tick();
  h.assertTrue(e.getEnergyStored()==16_000_000&&a.getAECurrentPower()==32_000_000,"Full AE retains all FE");
  a.setInternalCurrentPower(32_000_000-per*100);a.tick();h.assertTrue(e.getEnergyStored()==15_999_900&&a.getAECurrentPower()==32_000_000,"Exact conversion into available AE room");
  var tag=new net.minecraft.nbt.CompoundTag();a.saveAdditional(tag,h.getLevel().registryAccess());var b=new SpacetimeControllerEntity(a.getBlockPos(),a.getBlockState());b.loadTag(tag,h.getLevel().registryAccess());
  h.assertTrue(b.getEnergyStorage(null).getEnergyStored()==15_999_900&&b.getAECurrentPower()==32_000_000,"Both buffers persist");h.succeed();
 }
'''+s[i:];p.write_text(s)
