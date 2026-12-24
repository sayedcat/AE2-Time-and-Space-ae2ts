from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/block/SpacetimeControllerEntity.java');s=p.read_text().replace('double rejected=injectAEPower(offered,Actionable.MODULATE);fe-=count;','setInternalCurrentPower(getInternalCurrentPower()+offered);fe-=count;');s=s.replace('import appeng.api.networking.GridFlags;\n','');p.write_text(s)
p=Path('src/test/java/org/ae2ts/ae2ts/SpacetimeControllerGameTests.java');s=p.read_text();i=s.rfind('}');s=s[:i]+'''
 @GameTest(template="empty",timeoutTicks=140)
 public static void nativeSizeAndCrossRules(GameTestHelper h){
  for(int x=1;x<=8;x++)h.setBlock(x,1,1,Ae2ts.SPACETIME_CONTROLLER.get());
  h.setBlock(1,2,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
  var a=(SpacetimeControllerEntity)h.getBlockEntity(new BlockPos(1,1,1));
  h.runAtTickTime(35,()->{
   h.assertTrue(a.fallback(),"Eight-wide structure violates native seven-block bound");h.getLevel().removeBlock(h.absolutePos(new BlockPos(8,1,1)),false);
   h.runAfterDelay(25,()->{
    h.assertTrue(!a.fallback(),"Seven-wide controller remains valid");
    h.setBlock(4,1,0,Ae2ts.SPACETIME_CONTROLLER.get());h.setBlock(4,1,2,Ae2ts.SPACETIME_CONTROLLER.get());
    h.runAfterDelay(25,()->{h.assertTrue(a.fallback(),"Two-axis cross violates native controller shape");h.succeed();});
   });
  });
 }
'''+s[i:];p.write_text(s)
