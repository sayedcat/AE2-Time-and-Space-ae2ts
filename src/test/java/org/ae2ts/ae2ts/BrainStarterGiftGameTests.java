package org.ae2ts.ae2ts;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class BrainStarterGiftGameTests {
 @GameTest(template="empty",batch="brain_starter_config",timeoutTicks=40)
 public static void liveGiftSwitch(GameTestHelper h){
  var setting=BrainInterfaceConfig.STARTER_GIFT;
  h.assertTrue(setting.getDefault(),"Starter gifts default to enabled");
  boolean original=setting.getAsBoolean();
  try {
   setting.set(false);
   var p=GameTestPlayers.create(h);
   try {
    var item=Ae2ts.BRAIN_INTERFACE.get();
    BrainInterfaceStarterGift.grant(p);
    h.assertFalse(BrainInterfaceStarterGift.claimed(p),"Disabled login and retries leave the gift unclaimed");
    h.assertTrue(p.getInventory().countItem(item)==0,"Disabled login and retries give nothing");
    setting.set(true);
    BrainInterfaceStarterGift.grant(p);
    h.assertTrue(BrainInterfaceStarterGift.claimed(p)&&p.getInventory().countItem(item)==1,"Re-enabling grants a pending gift");
    setting.set(false);
    BrainInterfaceStarterGift.grant(p);
    h.assertTrue(BrainInterfaceStarterGift.claimed(p)&&p.getInventory().countItem(item)==1,"Disabling preserves the item and claim");
    setting.set(true);
    BrainInterfaceStarterGift.grant(p);
    h.assertTrue(p.getInventory().countItem(item)==1,"Toggling cannot duplicate gifts");
   } finally {h.getLevel().getServer().getPlayerList().remove(p);}
  } finally {setting.set(original);}
  h.succeed();
 }
 @GameTest(template="empty",batch="brain_starter_config",timeoutTicks=30)
 public static void onceAndFullInventoryRetry(GameTestHelper h){
  var setting=BrainInterfaceConfig.STARTER_GIFT;
  boolean original=setting.getAsBoolean();
  try {
   setting.set(true);
   var p=GameTestPlayers.create(h);
   try {
    var item=Ae2ts.BRAIN_INTERFACE.get();
    h.assertTrue(BrainInterfaceStarterGift.claimed(p)&&p.getInventory().countItem(item)==1,"Enabled login gives exactly one interface");
    p.getInventory().clearContent();p.getPersistentData().remove("Ae2tsBrainStarterGift");
    for(int i=0;i<36;i++)p.getInventory().setItem(i,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,64));
    BrainInterfaceStarterGift.grant(p);h.assertFalse(BrainInterfaceStarterGift.claimed(p),"Full inventory leaves gift pending");
    p.getInventory().setItem(0,net.minecraft.world.item.ItemStack.EMPTY);BrainInterfaceStarterGift.grant(p);
    h.assertTrue(BrainInterfaceStarterGift.claimed(p)&&p.getInventory().countItem(item)==1,"Exactly one gift when room is available");
    BrainInterfaceStarterGift.grant(p);h.assertTrue(p.getInventory().countItem(item)==1,"Repeated login grant cannot duplicate");
    var tag=p.getPersistentData().copy();h.assertTrue(tag.getBoolean("Ae2tsBrainStarterGift"),"Claim marker is persisted");
   } finally {h.getLevel().getServer().getPlayerList().remove(p);}
  } finally {setting.set(original);}
  h.succeed();
 }
}
