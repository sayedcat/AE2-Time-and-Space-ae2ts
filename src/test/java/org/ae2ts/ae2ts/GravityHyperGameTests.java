package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.api.upgrades.IUpgradeableObject;
import appeng.core.definitions.AEBlocks;
import appeng.helpers.externalstorage.GenericStackInv;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class GravityHyperGameTests {
    @GameTest(template="empty",batch="gravity_hyper_input",timeoutTicks=170)
    public static void configuredInputAndCardRateUseNativeCapacityClamp(GameTestHelper h){ready(h,12347,true,(m,tick)->{
        var buffer=MachineReflection.get(m,"energy");MachineReflection.set(buffer,"stored",0L);
        MachineReflection.call(m,"drawPower");
        long nativeInput=((Number)MachineReflection.call(m,"energyStored")).longValue();
        h.assertTrue(nativeInput>0&&nativeInput<=((Number)MachineReflection.call(m,"energyCapacity")).longValue(),"Native input respects its buffer");
        install(h,m);MachineReflection.set(buffer,"stored",0L);MachineReflection.call(m,"drawPower");
        long capacity=((Number)MachineReflection.call(m,"energyCapacity")).longValue();
        h.assertTrue(((Number)MachineReflection.call(m,"energyStored")).longValue()==Math.min(capacity,(long)Integer.MAX_VALUE*((Number)MachineReflection.call(m,"parallel")).longValue()),"Card raises input rate on configurable GVT without bypassing capacity");
        MachineReflection.set(buffer,"stored",capacity-1);MachineReflection.call(m,"drawPower");
        h.assertTrue(((Number)MachineReflection.call(m,"energyStored")).longValue()==capacity,"Last free FE clamps actual network extraction");h.succeed();
    });}
    @GameTest(template="empty",batch="gravity_hyper_costs",timeoutTicks=170)
    public static void networkFeesRemainMandatoryAndChargedOnce(GameTestHelper h){ready(h,12347,true,(m,tick)->{
        install(h,m);var managed=(appeng.api.networking.IManagedGridNode)MachineReflection.call(m,"getMainNode");
        h.assertTrue(managed.isActive(),"Real powered AE node online");var stock=new KeyCounter();
        managed.getGrid().getStorageService().addGlobalStorageProvider(mount->mount.mount(new appeng.api.storage.MEStorage(){
            public Component getDescription(){return Component.literal("Finite gravity fees");}
            public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
            public long extract(AEKey key,long n,Actionable action,appeng.api.networking.security.IActionSource source){long got=Math.min(n,stock.get(key));if(action==Actionable.MODULATE)stock.remove(key,got);return got;}
        }));
        var in=(GenericStackInv)MachineReflection.call(m,"getInputs");var out=(GenericStackInv)MachineReflection.call(m,"getOutputs");
        tick.run();h.assertTrue(in.getAmount(0)==2&&out.isEmpty(),"Missing network fee retains actual inputs: "+((net.minecraft.world.level.block.entity.BlockEntity)m).saveWithoutMetadata(h.getLevel().registryAccess()));
        try{
            var keyClass=Class.forName("com.lumina.ae2_gvt.graviton.GravitonKey");var gravity=(AEKey)keyClass.getField("GRAVITON").get(null);var anti=(AEKey)keyClass.getField("ANTIGRAVITON").get(null);
            boolean localCosts=org.ae2ts.ae2ts.crafting.MachineReflection.get(m,"payment")!=null
                    &&net.neoforged.fml.ModList.get().getModContainerById("ae2_gvt").orElseThrow().getModInfo().getVersion().compareTo(new org.apache.maven.artifact.versioning.DefaultArtifactVersion("21.0.0.7-beta"))>=0;
            stock.set(gravity,3);stock.set(anti,5);
            if(localCosts)in.setStack(1,new GenericStack(AEItemKey.of(Items.REDSTONE),6));else stock.set(AEItemKey.of(Items.REDSTONE),6);
            MachineReflection.set(m,"recheck",true);tick.run();
            h.assertTrue(in.getAmount(0)==2&&out.isEmpty()&&stock.get(gravity)==3&&stock.get(anti)==5,"Short network fee cannot charge other resources");
            if(localCosts)in.setStack(1,new GenericStack(AEItemKey.of(Items.REDSTONE),7));else stock.set(AEItemKey.of(Items.REDSTONE),7);
            MachineReflection.set(m,"recheck",true);tick.run();
            h.assertTrue(in.isEmpty()&&out.getAmount(0)==1&&stock.get(gravity)==0&&stock.get(anti)==0&&stock.get(AEItemKey.of(Items.REDSTONE))==0,"Full native graviton/antigraviton/redstone fees paid exactly once");h.succeed();
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    });}
    @GameTest(template="empty",batch="gravity_hyper_large",timeoutTicks=170)
    public static void recipeAboveNativeBufferPaysWholeCost(GameTestHelper h){ready(h,20_000_003,(m,tick)->{
        install(h,m);MachineReflection.set(MachineReflection.get(m,"energy"),"stored",20_000_003L);tick.run();
        h.assertTrue(((GenericStackInv)MachineReflection.call(m,"getOutputs")).getAmount(0)==1&&((Number)MachineReflection.call(m,"energyStored")).longValue()==0,"Above-native-buffer recipe consumes full 20000003 FE exactly once: "+((net.minecraft.world.level.block.entity.BlockEntity)m).saveWithoutMetadata(h.getLevel().registryAccess()));h.succeed();
    });}
    @GameTest(template="empty",batch="gravity_hyper_full",timeoutTicks=170)
    public static void fullEnergyAndComponentsOneTick(GameTestHelper h){ready(h,(m,tick)->{
        install(h,m);var energy=(net.neoforged.neoforge.energy.IEnergyStorage)MachineReflection.call(m,"getEnergy");
        long before=((Number)MachineReflection.call(m,"energyStored")).longValue();tick.run();
        var out=(GenericStackInv)MachineReflection.call(m,"getOutputs");
        h.assertTrue(out.getAmount(0)==1&&out.getKey(0).equals(AEItemKey.of(result())),"Real component output in one native tick");
        h.assertTrue(before-((Number)MachineReflection.call(m,"energyStored")).longValue()==12347,"Full 12347 FE consumed once");
        h.assertTrue(((GenericStackInv)MachineReflection.call(m,"getInputs")).isEmpty(),"Two real iron consumed");
        tick.run();h.assertTrue(out.getAmount(0)==1,"No duplicate output");h.succeed();
    });}
    @GameTest(template="empty",batch="gravity_hyper_mid",timeoutTicks=170)
    public static void midRecipePaysOnlyUnpaidEnergy(GameTestHelper h){ready(h,(m,tick)->{
        for(int i=0;i<7;i++)tick.run();long before=((Number)MachineReflection.call(m,"energyStored")).longValue();
        h.assertTrue(((Number)MachineReflection.get(m,"progress")).intValue()==7,"Seven native steps before upgrade");
        install(h,m);tick.run();
        h.assertTrue(before-((Number)MachineReflection.call(m,"energyStored")).longValue()==12347-(12347/100)*7,"Only unpaid energy including division remainder charged");
        h.assertTrue(((GenericStackInv)MachineReflection.call(m,"getOutputs")).getAmount(0)==1,"Mid-recipe native completion once");h.succeed();
    });}
    @GameTest(template="empty",batch="gravity_hyper_block",timeoutTicks=170)
    public static void blockedOutputAndShortPowerRetainInputs(GameTestHelper h){ready(h,(m,tick)->{
        install(h,m);var in=(GenericStackInv)MachineReflection.call(m,"getInputs");var out=(GenericStackInv)MachineReflection.call(m,"getOutputs");
        for(int i=0;i<out.size();i++)out.setStack(i,new GenericStack(AEItemKey.of(Items.COBBLESTONE),262144));
        long before=((Number)MachineReflection.call(m,"energyStored")).longValue();tick.run();
        h.assertTrue(in.getAmount(0)==2&&((Number)MachineReflection.call(m,"energyStored")).longValue()==before,"Full output preserves input and energy");
        out.clear();var buffer=MachineReflection.get(m,"energy");MachineReflection.set(buffer,"stored",12346L);tick.run();
        h.assertTrue(in.getAmount(0)==2&&out.isEmpty()&&((Number)MachineReflection.call(m,"energyStored")).longValue()==12346,"Short one FE never crafts or partially charges accelerated step");
        MachineReflection.set(buffer,"stored",12347L);tick.run();h.assertTrue(in.isEmpty()&&out.getAmount(0)==1,"Exactly funded retry succeeds");h.succeed();
    });}
    @GameTest(template="empty",batch="gravity_hyper_remove",timeoutTicks=170)
    public static void removalAndReloadKeepStoredEnergy(GameTestHelper h){ready(h,(m,tick)->{
        install(h,m);long expanded=((Number)MachineReflection.call(m,"energyCapacity")).longValue();
        h.assertTrue(expanded>=Integer.MAX_VALUE,"Whole high-energy recipe buffer available");
        var buffer=MachineReflection.get(m,"energy");MachineReflection.set(buffer,"stored",20_000_000L);
        ((IUpgradeableObject)m).getUpgrades().clear();
        var be=(net.minecraft.world.level.block.entity.BlockEntity)m;var tag=be.saveWithoutMetadata(h.getLevel().registryAccess());be.loadWithComponents(tag,h.getLevel().registryAccess());
        h.assertTrue(((Number)MachineReflection.call(m,"energyStored")).longValue()==20_000_000,"Removal and NBT preserve already stored energy");
        tick.run();h.assertTrue(((GenericStackInv)MachineReflection.call(m,"getOutputs")).isEmpty()&&((Number)MachineReflection.get(m,"progress")).intValue()==1,"Removal restores ordinary native progress");h.succeed();
    });}
    private static ItemStack result(){var out=new ItemStack(Items.PAPER);out.set(DataComponents.CUSTOM_NAME,Component.literal("Gravity hyper result"));return out;}
    private static void install(GameTestHelper h,Object m){var upgrades=((IUpgradeableObject)m).getUpgrades();h.assertTrue(upgrades.insertItem(0,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false).isEmpty(),"Card accepted by real upgrade slot");h.assertTrue(!upgrades.insertItem(1,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false).isEmpty(),"Second card refused");}
    private static void ready(GameTestHelper h,java.util.function.BiConsumer<Object,Runnable> test){
        ready(h,12347,test);
    }
    private static void ready(GameTestHelper h,int energyCost,java.util.function.BiConsumer<Object,Runnable> test){
        ready(h,energyCost,false,test);
    }
    private static void ready(GameTestHelper h,int energyCost,boolean networkFees,java.util.function.BiConsumer<Object,Runnable> test){
        var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2_gvt:gravity_processing_factory"));h.assertTrue(block!=net.minecraft.world.level.block.Blocks.AIR,"Gravity mod loaded");h.setBlock(2,1,1,block);
        if(networkFees)h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.runAtTickTime(45,()->{try{
            var m=h.getBlockEntity(new BlockPos(2,1,1));var recipes=new ArrayList<RecipeHolder<?>>(h.getLevel().getRecipeManager().getRecipes());
            var recipe=(Recipe<?>)Class.forName("com.lumina.ae2_gvt.recipes.GravityProcessingRecipe").getConstructors()[0].newInstance(List.of(new net.neoforged.neoforge.common.crafting.SizedIngredient(Ingredient.of(Items.IRON_INGOT),2)),List.of(result()),100,energyCost,networkFees?3L:0L,networkFees?5L:0L,List.of(),List.of(),List.of(),networkFees?List.of(new GenericStack(AEItemKey.of(Items.REDSTONE),7)):List.of());
            var originals=new ArrayList<>(recipes);recipes.add(new RecipeHolder<>(ResourceLocation.parse("ae2ts_test:gravity_hyper"),recipe));h.getLevel().getRecipeManager().replaceRecipes(recipes);
            var catalog=Class.forName("com.lumina.ae2_gvt.recipes.BorrowedRecipes");
            for(var name:List.of("OWN","CACHE")){var field=catalog.getDeclaredField(name);field.setAccessible(true);((Map<?,?>)field.get(null)).clear();}
            var in=(GenericStackInv)MachineReflection.call(m,"getInputs");in.setStack(0,new GenericStack(AEItemKey.of(Items.IRON_INGOT),2));
            MachineReflection.set(MachineReflection.get(m,"energy"),"stored",100000L);
            Runnable tick=()->{try{m.getClass().getMethod("serverTick",net.minecraft.world.level.Level.class,BlockPos.class,net.minecraft.world.level.block.state.BlockState.class,m.getClass()).invoke(null,h.getLevel(),m.getBlockPos(),m.getBlockState(),m);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}};
            try{test.accept(m,tick);}finally{h.getLevel().getRecipeManager().replaceRecipes(originals);}
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}});
    }
}
