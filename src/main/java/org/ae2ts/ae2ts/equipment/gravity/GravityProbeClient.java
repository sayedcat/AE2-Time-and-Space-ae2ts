package org.ae2ts.ae2ts.equipment.gravity;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class GravityProbeClient {
    @SubscribeEvent public static void left(PlayerInteractEvent.LeftClickEmpty event){
        if(Minecraft.getInstance().screen!=null)return;
        var p=event.getEntity();var hand=p.getMainHandItem().getItem() instanceof GravityProbeItem?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND;
        if(p.getItemInHand(hand).getItem() instanceof GravityProbeItem)
            PacketDistributor.sendToServer(new GravityProbeNetwork.Increase(hand));
    }
    private GravityProbeClient(){}
}
