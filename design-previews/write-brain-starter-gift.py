from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/BrainInterfaceStarterGift.java');p.write_text('''package org.ae2ts.ae2ts;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** One starter interface per player per save, including existing worlds. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID)
public final class BrainInterfaceStarterGift {
    private static final String CLAIMED="Ae2tsBrainStarterGift";
    public static boolean claimed(Player player){return player.getPersistentData().getBoolean(CLAIMED);}
    public static void grant(ServerPlayer player){
        if(claimed(player)||player.isSpectator())return;
        // Keep the gift pending when full rather than dropping it into the world.
        if(player.getInventory().getFreeSlot()<0)return;
        var gift=new ItemStack(Ae2ts.BRAIN_INTERFACE.get());
        if(player.getInventory().add(gift)){
            player.getPersistentData().putBoolean(CLAIMED,true);
            player.getInventory().setChanged();
        }
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event){if(event.getEntity() instanceof ServerPlayer player)grant(player);}
    @SubscribeEvent public static void tick(PlayerTickEvent.Post event){if(event.getEntity() instanceof ServerPlayer player&&player.tickCount%20==0&&!claimed(player))grant(player);}
    @SubscribeEvent public static void clonePlayer(PlayerEvent.Clone event){if(claimed(event.getOriginal()))event.getEntity().getPersistentData().putBoolean(CLAIMED,true);}
    private BrainInterfaceStarterGift(){}
}
''')
p=Path('src/test/java/org/ae2ts/ae2ts/BrainStarterGiftGameTests.java');p.write_text('''package org.ae2ts.ae2ts;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class BrainStarterGiftGameTests {
 @GameTest(template="empty",timeoutTicks=30)
 public static void onceAndFullInventoryRetry(GameTestHelper h){
  var p=GameTestPlayers.create(h);p.getInventory().clearContent();
  for(int i=0;i<36;i++)p.getInventory().setItem(i,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,64));
  BrainInterfaceStarterGift.grant(p);h.assertFalse(BrainInterfaceStarterGift.claimed(p),"Full inventory leaves gift pending");
  p.getInventory().setItem(0,net.minecraft.world.item.ItemStack.EMPTY);BrainInterfaceStarterGift.grant(p);
  h.assertTrue(BrainInterfaceStarterGift.claimed(p)&&p.getInventory().countItem(Ae2ts.BRAIN_INTERFACE.get())==1,"Exactly one gift when room is available");
  BrainInterfaceStarterGift.grant(p);h.assertTrue(p.getInventory().countItem(Ae2ts.BRAIN_INTERFACE.get())==1,"Repeated login grant cannot duplicate");
  var tag=p.getPersistentData().copy();h.assertTrue(tag.getBoolean("Ae2tsBrainStarterGift"),"Claim marker is persisted");
  h.getLevel().getServer().getPlayerList().remove(p);h.succeed();
 }
}
''')
p=Path('build/brain-starter-gift-test.gradle');s=Path('build/brain-removal-server.gradle').read_text().replace("'**/BrainRemovalGameTests.java','**/BrainInterfaceGameTests.java'","'**/BrainStarterGiftGameTests.java'").replace('build/brain-removal-server','build/brain-starter-gift-server');p.write_text(s)
