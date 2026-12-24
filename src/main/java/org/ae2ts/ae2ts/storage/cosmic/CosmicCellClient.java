package org.ae2ts.ae2ts.storage.cosmic;

import java.math.BigInteger;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class CosmicCellClient {
    @SubscribeEvent public static void tooltip(ItemTooltipEvent event){
        appendExact(event.getItemStack(),event.getToolTip(),Screen.hasShiftDown());
    }
    public static void appendExact(net.minecraft.world.item.ItemStack stack,java.util.List<Component> lines,boolean shift){
        if(!(stack.getItem() instanceof CosmicCellItem)||!shift)return;
        lines.add(Component.literal(CosmicCellItem.exactTooltip(stack)));
    }
}
