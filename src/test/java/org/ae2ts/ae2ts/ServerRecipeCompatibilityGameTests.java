package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.ServerInstantRecipes;
import org.ae2ts.ae2ts.machine.*;

@GameTestHolder("ae2ts_internal") @PrefixGameTestTemplate(false)
public final class ServerRecipeCompatibilityGameTests {
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="recorded_cpu",timeoutTicks=1000)
    public static void recordedThousandCopiesFinishInCpu(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,15);}
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",timeoutTicks=80)
    public static void lightningQueueSplitsByPowerAndConservesFees(GameTestHelper h) throws Exception {
        h.setBlock(1,1,1,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
        var host=h.getBlockEntity(new net.minecraft.core.BlockPos(1,1,1));
        var compile=ServerInstantRecipes.class.getDeclaredMethod("compile",net.minecraft.world.level.Level.class,RecipeHolder.class,Map.class);compile.setAccessible(true);
        var holder=h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("ae2lt:overload_processing/overload_processor")).orElseThrow();
        var equation=(TierRecipeCatalog.Entry)compile.invoke(null,h.getLevel(),holder,Map.of());
        h.assertTrue(equation!=null,"Recorded overload processor equation is supported");
        var inputs=new KeyCounter();var template=new ArrayList<GenericStack>();
        for(var in:equation.inputs()){inputs.add(in.keys().getFirst(),in.count()*1000);template.add(new GenericStack(in.keys().getFirst(),in.count()));}
        var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(template,equation.outputs()),h.getLevel());
        var work=new TierNetworkWork(5);h.assertTrue(work.accept(host,1,pattern,new KeyCounter[]{inputs},List.of(equation)),"1000 actual copies enter CPU custody");
        var lightning=equation.fees().getFirst().what();long[] stock={0};double[] energy={0};long[] produced={0};
        var storage=new appeng.api.storage.MEStorage(){
            public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("finite lightning");}
            public void getAvailableStacks(KeyCounter out){out.add(lightning,stock[0]);}
            public long extract(AEKey key,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource source){long got=key.equals(lightning)?Math.min(n,stock[0]):0;if(mode==appeng.api.config.Actionable.MODULATE)stock[0]-=got;return got;}
            public long insert(AEKey key,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource source){if(!key.equals(lightning))return 0;if(mode==appeng.api.config.Actionable.MODULATE)stock[0]+=n;return n;}
        };
        var grid=(appeng.api.networking.IGrid)java.lang.reflect.Proxy.newProxyInstance(appeng.api.networking.IGrid.class.getClassLoader(),new Class<?>[]{appeng.api.networking.IGrid.class},(p,m,a)->{
            if(m.getName().equals("getStorageService"))return java.lang.reflect.Proxy.newProxyInstance(appeng.api.networking.storage.IStorageService.class.getClassLoader(),new Class<?>[]{appeng.api.networking.storage.IStorageService.class},(p2,m2,a2)->m2.getName().equals("getInventory")?storage:null);
            if(m.getName().equals("getEnergyService"))return java.lang.reflect.Proxy.newProxyInstance(appeng.api.networking.energy.IEnergyService.class.getClassLoader(),new Class<?>[]{appeng.api.networking.energy.IEnergyService.class},(p2,m2,a2)->{if(m2.getName().equals("extractAEPower")){double paid=Math.min((double)a2[0],energy[0]);if(a2[1]==appeng.api.config.Actionable.MODULATE)energy[0]-=paid;return paid;}return null;});return null;
        });
        var source=appeng.api.networking.security.IActionSource.empty();
        work.settleInternal(host,grid,source,s->{produced[0]+=s.amount();return s.amount();},Map.of(equation.id(),equation));
        h.assertTrue(produced[0]==0,"Missing lightning cannot mint output");
        stock[0]=1000;energy[0]=equation.energyAE();
        work.settleInternal(host,grid,source,s->{produced[0]+=s.amount();return s.amount();},Map.of(equation.id(),equation));
        h.assertTrue(produced[0]==36,"One affordable recipe returns immediately instead of waiting for 1000-copy power");
        var saved=new net.minecraft.nbt.CompoundTag();work.save(saved,h.getLevel().registryAccess());var restored=new TierNetworkWork(5);restored.load(saved,h.getLevel().registryAccess());
        var refund=new KeyCounter();restored.releaseInternal(refund);
        for(var in:equation.inputs())h.assertTrue(refund.get(in.keys().getFirst())==999*in.count(),"Cancel returns exactly 999 unprocessed input copies");
        h.assertTrue(stock[0]+refund.get(lightning)==999,"Paid and reserved lightning is conserved across cancellation and NBT");
        h.succeed();
    }
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",timeoutTicks=40)
    public static void recordedLightningRecipesRetainRealFees(GameTestHelper h) throws Exception {
        var compile=ServerInstantRecipes.class.getDeclaredMethod("compile",net.minecraft.world.level.Level.class,RecipeHolder.class,Map.class);compile.setAccessible(true);
        var lightning=(AEKey)Class.forName("com.moakiee.ae2lt.me.key.LightningKey").getField("HIGH_VOLTAGE").get(null);
        for(String name:List.of("overload_processor","overload_alloy","overload_singularity","basic_topological_lattice","firmament_superconducting_wire")){
            var holder=h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("ae2lt:overload_processing/"+name)).orElseThrow();
            var equation=(TierRecipeCatalog.Entry)compile.invoke(null,h.getLevel(),holder,Map.of());
            h.assertTrue(equation!=null,name+" recorded real server recipe compiles");
            h.assertTrue(equation.fees().equals(List.of(new GenericStack(lightning,1))),name+" pays one high voltage lightning per real recipe");
            var in=new ArrayList<GenericStack>();for(var input:equation.inputs())in.add(new GenericStack(input.keys().getFirst(),input.count()));
            var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(in,equation.outputs()),h.getLevel());
            h.assertTrue(TierNetworkWork.matches(pattern,equation),name+" matches full actual equation");
            var scaledIn=in.stream().map(s->new GenericStack(s.what(),Math.multiplyExact(s.amount(),9))).toList();
            var scaledOut=equation.outputs().stream().map(s->new GenericStack(s.what(),Math.multiplyExact(s.amount(),9))).toList();
            var scaled=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(scaledIn,scaledOut),h.getLevel());
            h.assertTrue(TierNetworkWork.matches(scaled,equation),name+" scaled pattern stays internal");
        }
        h.succeed();
    }
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",timeoutTicks=40)
    public static void realEcoAndAdvancedAeEquations(GameTestHelper h) throws Exception {
        var compile=ServerInstantRecipes.class.getDeclaredMethod("compile",net.minecraft.world.level.Level.class,RecipeHolder.class,Map.class);
        compile.setAccessible(true);
        for(String id:List.of("neoecoae:integrated_working_station/crystal_ingot","advanced_ae:quantum_alloy")){
            var holder=h.getLevel().getRecipeManager().byKey(ResourceLocation.parse(id)).orElseThrow();
            var equation=(TierRecipeCatalog.Entry)compile.invoke(null,h.getLevel(),holder,Map.of());
            h.assertTrue(equation!=null,id+" actual server codec is supported");
            h.assertTrue(equation.perCopyEnergy()&&Math.abs(equation.energyAE()-200000)<.001,id+" preserves 200000 AE per copy");
            var input=new KeyCounter();for(var in:equation.inputs())input.add(in.keys().getFirst(),in.count());
            var stacks=new ArrayList<GenericStack>();for(var in:input)stacks.add(new GenericStack(in.getKey(),in.getLongValue()));
            var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(stacks,equation.outputs()),h.getLevel());
            h.assertTrue(TierNetworkWork.matches(pattern,equation),id+" full server equation matches");
            var changed=new ArrayList<>(stacks);var first=changed.getFirst();changed.set(0,new GenericStack(first.what(),first.amount()+1));
            var wrong=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(changed,equation.outputs()),h.getLevel());
            h.assertFalse(TierNetworkWork.matches(wrong,equation),id+" wrong material count rejected");
            var dry=stacks.stream().filter(s->!(s.what() instanceof AEFluidKey)).toList();
            var noFluid=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(dry,equation.outputs()),h.getLevel());
            h.assertFalse(TierNetworkWork.matches(noFluid,equation),id+" missing fluid rejected");
        }
        h.succeed();
    }
}
