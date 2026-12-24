package org.ae2ts.ae2ts;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class BrainStarterGiftGameTests {
 @GameTest(template="empty",timeoutTicks=30)
 public static void onceAndFullInventoryRetry(GameTestHelper h){
  var p=GameTestPlayers.create(h);p.getInventory().clearContent();p.getPersistentData().remove("Ae2tsBrainStarterGift");
  for(int i=0;i<36;i++)p.getInventory().setItem(i,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,64));
  BrainInterfaceStarterGift.grant(p);h.assertFalse(BrainInterfaceStarterGift.claimed(p),"Full inventory leaves gift pending");
  p.getInventory().setItem(0,net.minecraft.world.item.ItemStack.EMPTY);BrainInterfaceStarterGift.grant(p);
  h.assertTrue(BrainInterfaceStarterGift.claimed(p)&&p.getInventory().countItem(Ae2ts.BRAIN_INTERFACE.get())==1,"Exactly one gift when room is available");
  BrainInterfaceStarterGift.grant(p);h.assertTrue(p.getInventory().countItem(Ae2ts.BRAIN_INTERFACE.get())==1,"Repeated login grant cannot duplicate");
  var tag=p.getPersistentData().copy();h.assertTrue(tag.getBoolean("Ae2tsBrainStarterGift"),"Claim marker is persisted");
  h.getLevel().getServer().getPlayerList().remove(p);h.succeed();
 }
}
