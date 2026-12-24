package org.ae2ts.ae2ts;

import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.dimension.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class UniversalGridEnergyGameTests {
    private static Item item(){return BuiltInRegistries.ITEM.get(ResourceLocation.parse("universalgrid:wireless_universal_grid"));}
    private static Object rsEnergy(ItemStack stack)throws Exception{
        var api=Class.forName("com.refinedmods.refinedstorage.common.api.RefinedStorageApi");
        return ((Optional<?>)api.getMethod("getEnergyStorage",ItemStack.class).invoke(api.getField("INSTANCE").get(null),stack)).orElseThrow();
    }
    private static long call(Object energy,String method)throws Exception{return (Long)Class.forName("com.refinedmods.refinedstorage.api.network.energy.EnergyStorage").getMethod(method).invoke(energy);}
    private static long transfer(Object energy,String method,long n,String action)throws Exception{
        var type=Class.forName("com.refinedmods.refinedstorage.api.core.Action");
        return (Long)Class.forName("com.refinedmods.refinedstorage.api.network.energy.EnergyStorage").getMethod(method,long.class,type).invoke(energy,n,type.getField(action).get(null));
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void originalCreativeVariantsAndNativeEnergyAccess(GameTestHelper h)throws Exception{
        var empty=new ItemStack(item());var full=(ItemStack)item().getClass().getMethod("createAtEnergyCapacity").invoke(item());
        h.assertFalse(ItemStack.isSameItemSameComponents(empty,full),"Original empty/full Universal Grid remain distinct");
        var cap=full.getCapability(Capabilities.EnergyStorage.ITEM);
        h.assertTrue(Class.forName("com.refinedmods.refinedstorage.neoforge.support.energy.EnergyStorageAdapter").isInstance(cap),"Original concrete RS adapter identity preserved");
        var energy=rsEnergy(full);h.assertTrue(call(energy,"getStored")==call(energy,"getCapacity")&&call(energy,"getStored")>0,"RS native API sees fully charged variant");
        var entries=new ArrayList<ItemStack>();Class.forName("com.ultramega.universalgrid.common.registry.CreativeModeTabItems").getMethod("addItems",java.util.function.Consumer.class).invoke(null,(java.util.function.Consumer<ItemStack>)entries::add);
        h.assertTrue(entries.size()==3,"Original creative builder produces three entries");
        for(int i=0;i<entries.size();i++)for(int j=i+1;j<entries.size();j++)h.assertFalse(ItemStack.isSameItemSameComponents(entries.get(i),entries.get(j)),"Every native creative variant unique");
        CreativeModeTabs.tryRebuildTabContents(h.getLevel().enabledFeatures(),true,h.getLevel().registryAccess());
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void cachedAndNativeEnergyStillBlockedInCollapse(GameTestHelper h)throws Exception{
        var stack=new ItemStack(item());var cap=stack.getCapability(Capabilities.EnergyStorage.ITEM);var energy=cap.getClass().getMethod("energyStorage").invoke(cap);
        h.assertTrue(cap.receiveEnergy(500,false)==500,"Overworld receives normal FE");
        var realm=h.getLevel().getServer().getLevel(TimeCollapseDimension.KEY);
        CollapseRules.in(realm,()->{try{
            h.assertTrue(cap.receiveEnergy(10,false)==0&&cap.receiveEnergy(10,true)==0,"FE execute and simulation blocked in field");
            h.assertTrue(transfer(energy,"receive",10,"EXECUTE")==0&&transfer(energy,"extract",10,"EXECUTE")==0&&transfer(energy,"extract",10,"SIMULATE")==0,"Native RS unwrapped storage cannot bypass field restriction");
        }catch(Exception e){throw new RuntimeException(e);}});
        h.assertTrue(call(energy,"getStored")==500,"Field preserves stored energy");
        var player=GameTestPlayers.create(h);try{
            CollapseRules.owner(stack,player);player.teleportTo(realm,0,20,0,0,0);
            h.assertTrue(cap.receiveEnergy(1,false)==0&&transfer(energy,"extract",1,"EXECUTE")==0,"Cached adapters follow owner entering field");
            player.teleportTo(h.getLevel(),0,200,0,0,0);
            h.assertTrue(cap.receiveEnergy(100,false)==100&&transfer(energy,"extract",50,"EXECUTE")==50&&call(energy,"getStored")==550,"Same adapters resume outside field");
        }finally{h.getLevel().getServer().getPlayerList().remove(player);}
        h.succeed();
    }
}
