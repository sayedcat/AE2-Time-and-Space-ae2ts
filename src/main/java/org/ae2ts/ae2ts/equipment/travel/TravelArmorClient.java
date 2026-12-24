package org.ae2ts.ae2ts.equipment.travel;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TravelArmorClient {
    public static final KeyMapping OPEN_CONFIG = new KeyMapping("key.ae2ts.travel_armor_config",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.ae2ts");

    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event) { event.register(OPEN_CONFIG); }

    public static boolean wearingArmor() {
        var player=Minecraft.getInstance().player;
        return player!=null&&player.isAlive()&&!player.isSpectator()
                &&player.getItemBySlot(EquipmentSlot.CHEST).is(TravelArmorRegistration.CHESTPLATE.get());
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        if(mc.screen instanceof TravelArmorConfigScreen&&!wearingArmor())mc.setScreen(null);
        while(OPEN_CONFIG.consumeClick()) {
            if(mc.screen==null&&mc.level!=null&&wearingArmor())mc.setScreen(new TravelArmorConfigScreen());
        }
    }

    private TravelArmorClient() {}
}
