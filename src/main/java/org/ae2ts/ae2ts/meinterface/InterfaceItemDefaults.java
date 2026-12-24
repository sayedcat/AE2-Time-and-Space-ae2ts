package org.ae2ts.ae2ts.meinterface;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid="ae2ts")
public final class InterfaceItemDefaults {
    public static void normalize(ItemStack stack) {
        boolean block=stack.getItem() instanceof appeng.block.AEBaseBlockItem item && item.getBlock() instanceof TimeTechInterfaceBlock;
        boolean part=stack.is(TimeTechInterfaceRegistration.TIME_PART.get())||stack.is(TimeTechInterfaceRegistration.CATCHUP_PART.get())||stack.is(TimeTechInterfaceRegistration.SURPASS_PART.get());
        if(!block&&!part)return;
        var data=stack.get(DataComponents.CUSTOM_DATA);if(data==null)return;
        var tag=data.copyTag();var before=tag.copy();
        if(tag.contains("Ae2tsPartInfinityMode",net.minecraft.nbt.Tag.TAG_BYTE)&&!tag.getBoolean("Ae2tsPartInfinityMode"))tag.remove("Ae2tsPartInfinityMode");
        if(part){
            if(tag.contains("Ae2tsPartInputMode",net.minecraft.nbt.Tag.TAG_INT)&&tag.getInt("Ae2tsPartInputMode")==2)tag.remove("Ae2tsPartInputMode");
            if(tag.contains("Ae2tsPartOutputMode",net.minecraft.nbt.Tag.TAG_INT)&&tag.getInt("Ae2tsPartOutputMode")==3)tag.remove("Ae2tsPartOutputMode");
            if(tag.contains("Ae2tsPartAccelerationTier",net.minecraft.nbt.Tag.TAG_INT)&&tag.getInt("Ae2tsPartAccelerationTier")==0)tag.remove("Ae2tsPartAccelerationTier");
        }
        if(tag.isEmpty())stack.remove(DataComponents.CUSTOM_DATA);
        else if(!tag.equals(before))stack.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post event){
        var player=event.getEntity();if(player.level().isClientSide()||player.tickCount%20!=0)return;
        for(var stack:player.getInventory().items)normalize(stack);
        for(var stack:player.getInventory().offhand)normalize(stack);
        normalize(player.containerMenu.getCarried());
    }
    private InterfaceItemDefaults(){}
}
