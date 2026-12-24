package org.ae2ts.ae2ts;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TimeFusionAbsentGameTests {
 @GameTest(template="empty") public static void optionalIntegrationLoadsWithoutDraconicOrFlux(GameTestHelper h){
  h.assertFalse(net.neoforged.fml.ModList.get().isLoaded("draconicevolution"),"No DE in optional loading fixture");
  h.assertTrue(org.ae2ts.ae2ts.compat.draconic.TimeFusionRegistration.MENU.get()!=null,"Menu and registration load without DE or Flux");
  h.assertTrue(Item.ModItem.MOLECULAR_SCISSORS.get()!=null,"Scissors and normal mod remain available");h.succeed();
 }
}
