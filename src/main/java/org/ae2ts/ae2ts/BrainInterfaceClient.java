package org.ae2ts.ae2ts;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class BrainInterfaceClient {
    private BrainInterfaceClient() {}
    private static boolean holding;
    @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        var mc=net.minecraft.client.Minecraft.getInstance();
        boolean held=mc.player!=null&&mc.screen==null&&!mc.isPaused()&&mc.options.keyUse.isDown()
                &&mc.player.isShiftKeyDown()&&mc.player.getMainHandItem().isEmpty()&&mc.player.getOffhandItem().isEmpty()
                &&mc.hitResult!=null&&mc.hitResult.getType()==net.minecraft.world.phys.HitResult.Type.MISS;
        if(mc.getConnection()!=null&&(held||holding))PacketDistributor.sendToServer(new BrainInterfaceNetwork.RemoveImplant(held));
        holding=held;
    }
}
