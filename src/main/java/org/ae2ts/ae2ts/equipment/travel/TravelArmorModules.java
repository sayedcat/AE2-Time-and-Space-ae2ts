package org.ae2ts.ae2ts.equipment.travel;

import Item.ModItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import org.ae2ts.ae2ts.equipment.gravity.GravityProbeControl;
import org.ae2ts.ae2ts.equipment.gravity.GravityProbeItem;

@EventBusSubscriber(modid="ae2ts")
public final class TravelArmorModules {
    private static final String DATA="ae2ts:travel_modules";
    private static final double[] GROUND={1.25,1.5,1.75,2,2.5,3};
    private static final double[] FLIGHT={32,40,48,64,80,2};
    public static double currentFlightSpeed(Player player){
        int t=tier(player.getItemBySlot(EquipmentSlot.CHEST));
        if(t!=5)return flightSpeed(t);
        var value=player.level().isClientSide?TravelFtlClient.speed():TravelFtlFlight.speed(player);
        double speed=value.doubleValue();return Double.isFinite(speed)?speed:Double.MAX_VALUE;
    }
    public static final int PROBE=6, GRAVITY_DOWN=7, GRAVITY_UP=8;
    private static final ResourceLocation SPEED_ID=ResourceLocation.parse("ae2ts:travel_armor_speed");

    public static boolean isArmor(ItemStack stack){return stack.is(TravelArmorRegistration.CHESTPLATE.get());}
    public static CompoundTag data(ItemStack armor){return isArmor(armor)?armor.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(DATA):new CompoundTag();}
    public static int tier(ItemStack armor){int t=data(armor).getInt("Tier")-1;return t>=0&&t<6?t:-1;}
    public static boolean hasProbe(ItemStack armor){return data(armor).getBoolean("Probe");}
    public static int gravity(ItemStack armor){return net.minecraft.util.Mth.clamp(data(armor).getInt("Gravity"),1,20);}
    public static double groundMultiplier(int tier){return tier>=0&&tier<6?GROUND[tier]:1;}
    public static double flightSpeed(int tier){return tier>=0&&tier<6?FLIGHT[tier]:32;}
    public static Item module(int index){return index==PROBE?ModItem.GRAVITY_PROBE.get():ModItem.TRAVEL_ARMOR_MODULES.get(index).get();}
    public static boolean installed(ItemStack armor,int index){return index==PROBE?hasProbe(armor):tier(armor)==index;}
    public static boolean hasItem(Player player,int index){
        for(int slot=0;slot<36;slot++)if(player.getInventory().getItem(slot).is(module(index)))return true;
        return player.getOffhandItem().is(module(index));
    }
    public static ItemStack probe(Player player){
        var armor=player.getItemBySlot(EquipmentSlot.CHEST);
        if(!hasProbe(armor))return ItemStack.EMPTY;
        var stack=ModItem.GRAVITY_PROBE.toStack();GravityProbeItem.setGravity(stack,gravity(armor));return stack;
    }
    private static void store(ItemStack armor,CompoundTag state){CustomData.update(DataComponents.CUSTOM_DATA,armor,root->root.put(DATA,state));}
    private static void message(ServerPlayer player,String key){player.displayClientMessage(Component.translatable("message.ae2ts.travel_armor."+key),true);}

    /** Checked again on the server; expected components prevent stale/duplicate clicks from swapping twice. */
    public static boolean handle(ServerPlayer player,int action,ItemStack expected){
        var armor=player.getItemBySlot(EquipmentSlot.CHEST);
        if(!player.isAlive()||player.isSpectator()||!isArmor(armor)||!ItemStack.matches(armor,expected))return false;
        if(action==GRAVITY_DOWN||action==GRAVITY_UP){
            if(!hasProbe(armor))return false;
            var state=data(armor);int value=net.minecraft.util.Mth.clamp(gravity(armor)+(action==GRAVITY_UP?1:-1),1,20);
            if(value==gravity(armor))return false;state.putInt("Gravity",value);store(armor,state);sync(player);return true;
        }
        if(action<0||action>PROBE||installed(armor,action))return false;
        var inv=player.getInventory();int source=-1;
        for(int i=0;i<36;i++)if(inv.getItem(i).is(module(action))){source=i;break;}
        if(source<0&&player.getOffhandItem().is(module(action)))source=40;
        if(source<0){message(player,"missing");return false;}
        var consumed=inv.getItem(source).copyWithCount(1);
        var state=data(armor);var returned=ItemStack.EMPTY;
        if(action!=PROBE&&tier(armor)>=0){
            returned=ItemStack.parseOptional(player.registryAccess(),state.getCompound("SpeedStack"));
            if(returned.isEmpty()||!returned.is(module(tier(armor)))||returned.getCount()!=1)return false;
        }
        // Plan against private copies including the one freed source slot. No real slot changes until refund fits.
        var planned=new java.util.ArrayList<ItemStack>(36);
        for(int i=0;i<36;i++)planned.add(inv.getItem(i).copy());
        if(source<36)planned.get(source).shrink(1);
        var remaining=returned.copy();
        for(var stack:planned){
            if(remaining.isEmpty())break;
            if(!stack.isEmpty()&&ItemStack.isSameItemSameComponents(stack,remaining)){
                int count=Math.min(remaining.getCount(),Math.max(0,Math.min(inv.getMaxStackSize(),stack.getMaxStackSize())-stack.getCount()));
                stack.grow(count);remaining.shrink(count);
            }
        }
        for(int i=0;i<36&&!remaining.isEmpty();i++)if(planned.get(i).isEmpty()){planned.set(i,remaining.copy());remaining=ItemStack.EMPTY;}
        if(!remaining.isEmpty()){message(player,"full");return false;}
        if(action==PROBE){state.putBoolean("Probe",true);state.putInt("Gravity",GravityProbeItem.gravity(consumed));}
        else{state.putInt("Tier",action+1);state.put("SpeedStack",consumed.save(player.registryAccess()));}
        for(int i=0;i<36;i++)if(!ItemStack.matches(inv.getItem(i),planned.get(i)))inv.setItem(i,planned.get(i));
        if(source==40)inv.getItem(40).shrink(1);
        store(armor,state);sync(player);return true;
    }

    private static void sync(ServerPlayer player){
        player.getInventory().setChanged();player.inventoryMenu.broadcastChanges();
        GravityProbeControl.update(player);
    }

    @SubscribeEvent public static void attributes(ItemAttributeModifierEvent event){
        int tier=tier(event.getItemStack());if(tier<0)return;
        event.addModifier(Attributes.MOVEMENT_SPEED,new AttributeModifier(SPEED_ID,GROUND[tier]-1,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),EquipmentSlotGroup.CHEST);
    }
    private TravelArmorModules(){}
}
