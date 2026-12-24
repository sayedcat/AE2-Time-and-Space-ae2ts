from pathlib import Path
p=Path('src/test/java/org/ae2ts/ae2ts/SpacetimeControllerGameTests.java');p.write_text('''package org.ae2ts.ae2ts;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import net.minecraft.core.*;
import appeng.core.definitions.*;
import appeng.api.parts.PartHelper;
import appeng.api.util.AEColor;
import appeng.api.networking.pathing.ControllerState;
import org.ae2ts.ae2ts.block.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public class SpacetimeControllerGameTests {
 @GameTest(template="empty",timeoutTicks=180)
 public static void energyAndFallback(GameTestHelper h){
  h.setBlock(1,1,1,Ae2ts.SPACETIME_CONTROLLER.get());h.setBlock(2,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
  var a=(SpacetimeControllerEntity)h.getBlockEntity(new BlockPos(1,1,1));
  var e=a.getEnergyStorage(Direction.UP);
  h.assertTrue(e.receiveEnergy(20_000_000,true)==16_000_000&&e.getEnergyStored()==0,"FE simulation cap");
  h.assertTrue(e.receiveEnergy(20_000_000,false)==16_000_000,"FE real cap");
  h.assertTrue(a.getAEMaxPower()==32_000_000,"AE cap");
  h.runAtTickTime(45,()->{
   h.assertTrue(a.getMainNode().getGrid().getPathingService().getControllerState()==ControllerState.CONTROLLER_ONLINE&&!a.fallback(),"Single controller online");
   h.assertTrue(e.getEnergyStored()<16_000_000&&a.getAECurrentPower()>0,"FE converted to AE");
   h.setBlock(1,1,2,Ae2ts.SPACETIME_CONTROLLER.get());
   h.runAfterDelay(25,()->{
    h.assertTrue(!a.fallback(),"Adjacent legal controllers remain controllers");
    PartHelper.setPart(h.getLevel(),h.absolutePos(new BlockPos(1,1,3)),null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
    h.setBlock(1,1,4,Ae2ts.SPACETIME_CONTROLLER.get());
    h.runAfterDelay(30,()->{
     h.assertTrue(a.fallback(),"Separated controller structures downgrade");
     h.assertTrue(a.getMainNode().getGrid().getPathingService().getControllerState()==ControllerState.NO_CONTROLLER,"Downgrade removes controller conflict");
     h.assertTrue(a.getMainNode().getNode().getMaxChannels()==32,"Fallback carries dense channels");
     h.assertTrue(e.receiveEnergy(1,false)==0,"Fallback refuses FE");
     h.getLevel().removeBlock(h.absolutePos(new BlockPos(1,1,4)),false);
     h.runAfterDelay(30,()->{h.assertTrue(!a.fallback()&&a.getMainNode().getGrid().getPathingService().getControllerState()==ControllerState.CONTROLLER_ONLINE,"Removing conflict restores controller");h.succeed();});
    });
   });
  });
 }
}
''')
p=Path('build/spacetime-controller-test.gradle');s=Path('build/spacetime-inventory-terminal-test.gradle').read_text();s=s.replace("'**/SpacetimeInventoryTerminalGameTests.java','**/GameTestPlayers.java'","'**/SpacetimeControllerGameTests.java'").replace('spacetime-inventory-terminal-gametest','spacetime-controller-gametest');p.write_text(s)
