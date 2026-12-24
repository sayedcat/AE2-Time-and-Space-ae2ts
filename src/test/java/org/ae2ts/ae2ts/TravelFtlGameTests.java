package org.ae2ts.ae2ts;

import Item.ModItem;
import java.math.BigInteger;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.equipment.gravity.GravityProbeItem;
import org.ae2ts.ae2ts.equipment.travel.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TravelFtlGameTests {
    private static ServerPlayer player(GameTestHelper h){
        var p=GameTestPlayers.create(h);p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
        p.setItemSlot(EquipmentSlot.CHEST,TravelArmorRegistration.CHESTPLATE.toStack());
        p.getInventory().setItem(0,new ItemStack(TravelArmorModules.module(5)));var probe=ModItem.GRAVITY_PROBE.toStack();GravityProbeItem.setGravity(probe,1);p.getInventory().setItem(1,probe);
        TravelArmorModules.handle(p,5,p.getItemBySlot(EquipmentSlot.CHEST).copy());TravelArmorModules.handle(p,6,p.getItemBySlot(EquipmentSlot.CHEST).copy());
        p.setOnGround(false);p.getAbilities().flying=true;return p;
    }
    @GameTest(template="empty",batch="ftl_fourfold")
    public static void exactIntervalsThresholdsAndUnboundedInteger(GameTestHelper h){
        var p=player(h);try{
            for(int i=0;i<59;i++)TravelFtlFlight.advance(p);
            h.assertTrue(TravelFtlFlight.speed(p).equals(BigInteger.valueOf(2)),"59 ticks do not multiply");
            TravelFtlFlight.advance(p);h.assertTrue(TravelFtlFlight.speed(p).equals(BigInteger.valueOf(8)),"60 ticks multiplies by four exactly once");
            for(int i=60;i<360;i++)TravelFtlFlight.advance(p);
            h.assertTrue(TravelFtlFlight.speed(p).intValueExact()==8192&&TravelFtlFlight.warning(TravelFtlFlight.speed(p))==1,"18 seconds hits exact escape threshold");
            for(int i=360;i<480;i++)TravelFtlFlight.advance(p);
            h.assertTrue(TravelFtlFlight.speed(p).intValueExact()==131072&&TravelFtlFlight.warning(TravelFtlFlight.speed(p))==2,"24 seconds crosses light threshold");
            h.assertTrue(TravelFtlFlight.warning(BigInteger.valueOf(8191))==0&&TravelFtlFlight.warning(BigInteger.valueOf(65535))==1,"Threshold boundaries");
            for(int i=480;i<66000;i++)TravelFtlFlight.advance(p);
            h.assertTrue(TravelFtlFlight.speed(p).equals(BigInteger.valueOf(2).shiftLeft(2200)),"Continues multiplying by four beyond long and double ranges without integer overflow");
            h.assertTrue(Double.isFinite(TravelArmorModules.currentFlightSpeed(p)),"Engine receives finite number even beyond double range");
            h.succeed();
        }finally{h.getLevel().getServer().getPlayerList().remove(p);}
    }
    @GameTest(template="empty",batch="ftl_reset")
    public static void stoppingLandingSwitchingAndEquipmentReset(GameTestHelper h){
        var p=player(h);try{
            for(int i=0;i<60;i++)TravelFtlFlight.advance(p);
            p.getAbilities().flying=false;TravelFtlFlight.advance(p);
            p.getAbilities().flying=true;
            for(int i=0;i<59;i++)TravelFtlFlight.advance(p);
            h.assertTrue(TravelFtlFlight.speed(p).intValueExact()==2,"Stopped flight clears partial interval and speed");
            TravelFtlFlight.advance(p);h.assertTrue(TravelFtlFlight.speed(p).intValueExact()==8,"New session quadruples at new 60-tick boundary");
            p.setOnGround(true);TravelFtlFlight.advance(p);p.setOnGround(false);
            h.assertTrue(TravelFtlFlight.speed(p).intValueExact()==2,"Landing resets");
            for(int i=0;i<60;i++)TravelFtlFlight.advance(p);
            p.getInventory().setItem(3,new ItemStack(TravelArmorModules.module(4)));
            TravelArmorModules.handle(p,4,p.getItemBySlot(EquipmentSlot.CHEST).copy());TravelFtlFlight.advance(p);
            h.assertTrue(TravelArmorModules.currentFlightSpeed(p)==80,"Other tiers retain fixed speed");
            TravelArmorModules.handle(p,5,p.getItemBySlot(EquipmentSlot.CHEST).copy());TravelFtlFlight.advance(p);
            h.assertTrue(TravelFtlFlight.speed(p).intValueExact()==2,"Switching back begins fresh session");
            for(int i=0;i<60;i++)TravelFtlFlight.advance(p);
            var armor=p.getItemBySlot(EquipmentSlot.CHEST);p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);TravelFtlFlight.advance(p);p.setItemSlot(EquipmentSlot.CHEST,armor);
            h.assertTrue(TravelFtlFlight.speed(p).intValueExact()==2,"Unequip resets without changing installed module");
            h.succeed();
        }finally{h.getLevel().getServer().getPlayerList().remove(p);}
    }
}
