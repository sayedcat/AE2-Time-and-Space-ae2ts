package org.ae2ts.ae2ts;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TimeAltarAbsentGameTests {
 @GameTest(template="empty") public static void optionalAltarsLoadWithoutMysticalAgriculture(GameTestHelper h){
  h.assertFalse(net.neoforged.fml.ModList.get().isLoaded("mysticalagriculture"),"No optional altar mod installed");
  h.assertTrue(org.ae2ts.ae2ts.compat.mystical.TimeAltarRegistration.MENU.get()!=null,"Altar menu registration remains safe without native libraries");
  h.assertTrue(Item.ModItem.MOLECULAR_SCISSORS.get()!=null,"Scissors and base mod remain available");h.succeed();
 }
}
