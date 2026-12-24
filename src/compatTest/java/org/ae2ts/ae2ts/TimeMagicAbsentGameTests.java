package org.ae2ts.ae2ts;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TimeMagicAbsentGameTests {
 @GameTest(template="empty") public static void optionalMagicLoadsWithoutNativeMods(GameTestHelper h){
  for(var mod:java.util.List.of("ars_nouveau","malum","occultism","naturesaura","roots"))h.assertFalse(net.neoforged.fml.ModList.get().isLoaded(mod),"Native mod absent "+mod);
  h.assertTrue(org.ae2ts.ae2ts.compat.magic.TimeMagicRegistration.MENU.get()!=null,"Pattern menu safe without native magic classes");
  h.assertTrue(Item.ModItem.MOLECULAR_SCISSORS.get()!=null,"Scissors remain available");h.succeed();
 }
}
