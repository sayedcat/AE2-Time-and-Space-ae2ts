package org.ae2ts.ae2ts.equipment.gravity;

import net.minecraft.world.entity.player.Player;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid="ae2ts")
public final class GravityProbeControl {
    private static final String LEASE="ae2ts:gravity_probe_flight";
    public static ItemStack active(Player player){
        var installed=org.ae2ts.ae2ts.equipment.travel.TravelArmorModules.probe(player);
        if(!installed.isEmpty())return installed;
        if(player.getMainHandItem().getItem() instanceof GravityProbeItem)return player.getMainHandItem();
        if(player.getOffhandItem().getItem() instanceof GravityProbeItem)return player.getOffhandItem();
        for(var stack:player.getInventory().items)if(stack.getItem() instanceof GravityProbeItem)return stack;
        return ItemStack.EMPTY;
    }
    public static int level(Player p){var stack=active(p);return stack.isEmpty()?10:GravityProbeItem.gravity(stack);}
    public static boolean flight(Player p){return p.isAlive()&&!p.isSpectator()&&level(p)==1;}
    public static double fallMultiplier(Player p){
        int level=level(p);return level<=10?level/10.0:1+(level-10)*0.3;
    }
    public static void update(Player p){
        if(p.level().isClientSide)return;
        var a=p.getAbilities();var data=p.getPersistentData();boolean changed=false;
        if(flight(p)&&!p.isCreative()){
            if(!a.mayfly){data.putBoolean(LEASE,true);a.mayfly=true;changed=true;}
        }else if(data.getBoolean(LEASE)){
            data.remove(LEASE);
            if(!p.isCreative()&&!p.isSpectator()){
                a.mayfly=false;a.flying=false;p.resetFallDistance();changed=true;
            }
        }
        if(changed)p.onUpdateAbilities();
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Pre event){update(event.getEntity());}
    @SubscribeEvent public static void fallDamage(LivingIncomingDamageEvent event){
        if(event.getEntity() instanceof Player p&&event.getSource().is(DamageTypeTags.IS_FALL)&&!active(p).isEmpty())event.setCanceled(true);
    }
    public static Vec3 flightMotion(Vec3 input,float yaw,boolean up,boolean down){
        return flightMotion(input,yaw,up,down,1.6);
    }
    public static Vec3 flightMotion(Vec3 input,float yaw,boolean up,boolean down,double speed){
        var local=new Vec3(input.x,(up?1:0)-(down?1:0),input.z);
        if(local.lengthSqr()<1.0e-8)return Vec3.ZERO;
        local=local.normalize().scale(speed);double angle=yaw*Math.PI/180, sin=Math.sin(angle),cos=Math.cos(angle);
        return new Vec3(local.x*cos-local.z*sin,local.y,local.z*cos+local.x*sin);
    }
    private GravityProbeControl(){}
}
