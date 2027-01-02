package org.ae2ts.ae2ts;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid=Ae2ts.MOD_ID)
public final class BrainInterfaceStarterGift {
    private static final String CLAIMED="Ae2tsBrainStarterGift";
    public static boolean claimed(Player player){return player.getPersistentData().getBoolean(CLAIMED);}
    public static void grant(ServerPlayer player){
        if(claimed(player)||player.isSpectator()||!BrainInterfaceConfig.starterGiftEnabled())return;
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
