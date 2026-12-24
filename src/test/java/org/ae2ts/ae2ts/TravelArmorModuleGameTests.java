package org.ae2ts.ae2ts;

import Item.ModItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.equipment.travel.*;
import org.ae2ts.ae2ts.equipment.gravity.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TravelArmorModuleGameTests {
    private static ServerPlayer player(GameTestHelper h){var p=GameTestPlayers.create(h);p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.setItemSlot(EquipmentSlot.CHEST,TravelArmorRegistration.CHESTPLATE.toStack());p.setNoGravity(true);return p;}
    private static ItemStack armor(ServerPlayer p){return p.getItemBySlot(EquipmentSlot.CHEST);}
    private static boolean install(ServerPlayer p,int index){return TravelArmorModules.handle(p,index,armor(p).copy());}
    private static int count(ServerPlayer p,Item item){int count=0;for(int i=0;i<p.getInventory().getContainerSize();i++)if(p.getInventory().getItem(i).is(item))count+=p.getInventory().getItem(i).getCount();return count;}
    private static void close(GameTestHelper h,ServerPlayer p){h.getLevel().getServer().getPlayerList().remove(p);}

    @GameTest(template="empty",batch="travel_module_swap")
    public static void sixSwapsExactRefundProbeAndStaleRequests(GameTestHelper h){
        var p=player(h);try{
            armor(p).set(DataComponents.CUSTOM_NAME,Component.literal("my armor"));
            CustomData.update(DataComponents.CUSTOM_DATA,armor(p),t->t.putString("Unrelated","keep"));
            for(int i=0;i<6;i++){
                var stack=new ItemStack(TravelArmorModules.module(i),2);stack.set(DataComponents.CUSTOM_NAME,Component.literal("tier "+i));p.getInventory().setItem(i,stack);
            }
            var probe=ModItem.GRAVITY_PROBE.toStack();GravityProbeItem.setGravity(probe,1);p.getInventory().setItem(9,probe);
            h.assertTrue(install(p,6)&&count(p,ModItem.GRAVITY_PROBE.get())==0&&p.getAbilities().mayfly,"Independent probe consumes one and preserves real level-one flight");
            for(int i=0;i<6;i++){
                var expected=armor(p).copy();h.assertTrue(TravelArmorModules.handle(p,i,expected),"Install tier "+i);
                h.assertTrue(!TravelArmorModules.handle(p,i,expected)&&!install(p,i),"Duplicate/stale/same-tier no-op "+i);
                for(int j=0;j<6;j++)h.assertTrue(count(p,TravelArmorModules.module(j))==(i==j?1:2),"Only installed module removed, previous returned "+i+"/"+j);
                h.assertTrue(TravelArmorModules.hasProbe(armor(p))&&TravelArmorModules.gravity(armor(p))==1,"Probe persists across speed replacements");
                if(i>0){boolean named=false;for(var stack:p.getInventory().items)if(stack.is(TravelArmorModules.module(i-1))&&stack.getHoverName().getString().equals("tier "+(i-1)))named=true;h.assertTrue(named,"Refund keeps original module components");}
            }
            var saved=(CompoundTag)armor(p).save(p.registryAccess());var copy=ItemStack.parseOptional(p.registryAccess(),saved);
            h.assertTrue(TravelArmorModules.tier(copy)==5&&TravelArmorModules.hasProbe(copy)&&TravelArmorModules.gravity(copy)==1
                    &&copy.getHoverName().getString().equals("my armor")&&copy.get(DataComponents.CUSTOM_DATA).copyTag().getString("Unrelated").equals("keep"),"Native armor NBT preserves modules and unrelated data");
            h.assertTrue(install(p,TravelArmorModules.GRAVITY_UP)&&TravelArmorModules.gravity(armor(p))==2&&!p.getAbilities().mayfly,"Installed probe adjustment revokes owned flight");
            h.assertTrue(install(p,TravelArmorModules.GRAVITY_DOWN)&&p.getAbilities().mayfly,"Installed probe level one grants flight again");
            p.setGameMode(GameType.CREATIVE);h.assertTrue(install(p,0)&&count(p,TravelArmorModules.module(0))==1,"Creative still consumes one installed module");
            h.assertTrue(count(p,ModItem.GRAVITY_PROBE.get())==0,"Probe never refunded during replacements");
            h.succeed();
        }finally{close(h,p);}
    }

    @GameTest(template="empty",batch="travel_module_capacity")
    public static void fullInventoryAtomicReplacementAndFreedSourceSlot(GameTestHelper h){
        var p=player(h);try{
            p.getInventory().setItem(0,new ItemStack(TravelArmorModules.module(0)));h.assertTrue(install(p,0),"Initial module installed");
            for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
            p.getInventory().setItem(0,new ItemStack(TravelArmorModules.module(1),2));var before=armor(p).copy();
            h.assertTrue(!install(p,1)&&ItemStack.matches(before,armor(p))&&p.getInventory().getItem(0).getCount()==2,"Full inventory rejects replacement before any changes");
            p.getInventory().getItem(0).setCount(1);h.assertTrue(install(p,1),"Consumed final source item frees exact refund space");
            h.assertTrue(p.getInventory().getItem(0).is(TravelArmorModules.module(0))&&p.getInventory().getItem(0).getCount()==1,"Old module occupies source slot exactly once");
            p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(TravelArmorModules.module(2)));before=armor(p).copy();
            h.assertTrue(!install(p,2)&&ItemStack.matches(before,armor(p))&&p.getOffhandItem().getCount()==1,"Full main inventory cannot refund into offhand");
            p.getInventory().setItem(4,ItemStack.EMPTY);h.assertTrue(install(p,2)&&p.getOffhandItem().isEmpty(),"Offhand source consumes only after refund space available");
            h.assertTrue(count(p,TravelArmorModules.module(1))==1,"Offhand swap refunds exact previous speed module");
            h.succeed();
        }finally{close(h,p);}
    }

    @GameTest(template="empty",batch="travel_module_auth")
    public static void missingForgedAndWrongEquipmentRejected(GameTestHelper h){
        var p=player(h);try{
            var snapshot=armor(p).copy();h.assertTrue(!install(p,0)&&ItemStack.matches(snapshot,armor(p)),"Missing module cannot install");
            p.getInventory().setItem(0,new ItemStack(TravelArmorModules.module(0),3));
            h.assertTrue(!TravelArmorModules.handle(p,99,snapshot)&&!TravelArmorModules.handle(p,-1,snapshot),"Invalid actions rejected");
            var forged=snapshot.copy();forged.set(DataComponents.CUSTOM_NAME,Component.literal("forged"));
            h.assertTrue(!TravelArmorModules.handle(p,0,forged)&&count(p,TravelArmorModules.module(0))==3,"Wrong expected stack cannot install");
            p.setGameMode(GameType.SPECTATOR);h.assertTrue(!install(p,0),"Spectator cannot install");p.setGameMode(GameType.SURVIVAL);
            p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);h.assertTrue(!TravelArmorModules.handle(p,0,snapshot),"Unworn armor rejects request");
            h.assertTrue(count(p,TravelArmorModules.module(0))==3,"All rejected requests preserve carried materials");
            h.succeed();
        }finally{close(h,p);}
    }

    @GameTest(template="empty",batch="travel_module_speed",timeoutTicks=120)
    public static void realEquippedAttributesSixTiersAndRemoval(GameTestHelper h){
        var p=player(h);for(int i=0;i<6;i++)p.getInventory().setItem(i,new ItemStack(TravelArmorModules.module(i)));
        p.getInventory().setItem(8,ModItem.GRAVITY_PROBE.toStack());install(p,6);
        verifyTier(h,p,0);
    }
    private static void verifyTier(GameTestHelper h,ServerPlayer p,int tier){
        h.assertTrue(install(p,tier),"Install actual attribute tier "+tier);
        h.runAfterDelay(4,()->{
            p.doTick();
            double actual=p.getAttributeValue(Attributes.MOVEMENT_SPEED);
            h.assertTrue(Math.abs(actual-0.1*TravelArmorModules.groundMultiplier(tier))<1e-6,"Actual equipped movement attribute for tier "+tier+": "+actual);
            double speed=TravelArmorModules.flightSpeed(tier)/20;
            h.assertTrue(Math.abs(GravityProbeControl.flightMotion(new Vec3(1,0,1),37,true,false,speed).length()-speed)<1e-8,"3D normalized flight cap "+tier);
            if(tier<5){verifyTier(h,p,tier+1);return;}
            var saved=new CompoundTag();p.saveWithoutId(saved);p.getInventory().clearContent();p.load(saved);
            h.assertTrue(TravelArmorModules.tier(armor(p))==5&&TravelArmorModules.hasProbe(armor(p)),"Player NBT keeps installed modules");
            p.getInventory().setItem(12,armor(p).copy());p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);GravityProbeControl.update(p);
            h.runAfterDelay(4,()->{try{
                p.doTick();
                h.assertTrue(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED)-0.1)<1e-6,"Unequipping removes speed even with armor carried in inventory");
                h.succeed();
            }finally{close(h,p);}});
        });
    }
}
