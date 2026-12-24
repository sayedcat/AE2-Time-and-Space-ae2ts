package org.ae2ts.ae2ts;

import java.util.*;
import java.lang.reflect.Proxy;
import appeng.api.config.*;
import appeng.api.stacks.*;
import appeng.api.networking.security.IActionSource;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.machine.*;
import org.ae2ts.ae2ts.terminal.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class UnifiedMachineGameTests {
    private static final class FluxFixture {static AEKey key(){return com.glodblock.github.appflux.common.me.key.FluxKey.of(com.glodblock.github.appflux.common.me.key.type.EnergyType.FE);}}
    @GameTest(template="empty") public static void costsAndBucketFaceAreExact(GameTestHelper h){
        h.assertTrue(MachineRecipeEnergy.reducedFE(81920)==512&&MachineRecipeEnergy.reducedFE(16000000)==100000,"Trailing zero uses 1/160");
        h.assertTrue(MachineRecipeEnergy.reducedFE(17)==1.0625&&MachineRecipeEnergy.reducedFE(0)==0,"Other costs use 1/16 and keep fractional FE");
        for(var e:TierRecipeCatalog.all(h.getLevel())){
            h.assertTrue(e.energyAE()>=0&&Double.isFinite(e.energyAE()),"Finite reduced cost: "+e.id());
            if(e.id().toString().equals("ae2ts:progression/i06"))h.assertTrue(PowerUnit.AE.convertTo(PowerUnit.FE,e.energyAE())==512,"Actual pictured recipe reduced to 512FE");
        }
        var lava=AEFluidKey.of(net.minecraft.world.level.material.Fluids.LAVA);
        var ledger=new TerminalFlowTracker.Ledger();
        var face=TerminalFlowDisplay.of(lava,ledger,0,201744440);
        h.assertTrue(face.stock().equals("201.7K")&&face.unit().equals("B")&&face.netRate().equals("0"),"201744440mB face is 201.7K B, not 201.7M");
        h.assertTrue(TerminalFlowDisplay.quantity(lava,"1").equals("0.001")&&TerminalFlowDisplay.signedNet(lava,"1","1001").equals("-1"),"Exact sub-bucket and net rate conversion");
        h.assertTrue(TerminalFlowDisplay.quantity(AEItemKey.of(Items.APPLE),"201744440").equals("201.7M"),"Item quantities unchanged");
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=140) public static void priorityFEPartialFallbackAndLocalBuffer(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration.BLOCK.get());
        var host=(org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        h.runAtTickTime(60,()->{
            var real=host.mainNode().getGrid();double[] paidAE={0};long[] flux={1000};
            boolean loaded=net.neoforged.fml.ModList.get().isLoaded("appflux");
            AEKey fe=loaded?FluxFixture.key():null;
            real.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Finite FE test store");}
                public long extract(AEKey key,long n,Actionable mode,IActionSource source){long got=Objects.equals(key,fe)?Math.min(n,flux[0]):0;if(mode==Actionable.MODULATE)flux[0]-=got;return got;}
                public void getAvailableStacks(KeyCounter out){if(fe!=null)out.add(fe,flux[0]);}
            }));
            var energy=(appeng.api.networking.energy.IEnergyService)Proxy.newProxyInstance(UnifiedMachineGameTests.class.getClassLoader(),new Class[]{appeng.api.networking.energy.IEnergyService.class},(p,m,args)->{
                if(m.getName().equals("extractAEPower")){double n=(double)args[0];if(args[1]==Actionable.MODULATE)paidAE[0]+=n;return n;}return m.invoke(real.getEnergyService(),args);
            });
            var grid=(appeng.api.networking.IGrid)Proxy.newProxyInstance(UnifiedMachineGameTests.class.getClassLoader(),new Class[]{appeng.api.networking.IGrid.class},(p,m,args)->m.getName().equals("getEnergyService")?energy:m.invoke(real,args));
            h.assertTrue(MachineNetworkEnergy.extractFE(grid,IActionSource.empty(),600)==600,"Full cost paid");
            h.assertTrue(loaded?flux[0]==400&&paidAE[0]==0:paidAE[0]==300,"FE first, or optional-absent AE fallback flux="+flux[0]+" ae="+paidAE[0]);
            paidAE[0]=0;h.assertTrue(MachineNetworkEnergy.extractFE(grid,IActionSource.empty(),500.5)==500.5,"Fractional shortfall exact");
            h.assertTrue(loaded?flux[0]==0&&paidAE[0]==50.25:paidAE[0]==250.25,"Only unpaid shortfall charged to AE");
            if(loaded){flux[0]=1000;var buffer=new MachineEnergyBuffer(700,()->{});buffer.charge(host.mainNode());h.assertTrue(buffer.storedFE()==700&&flux[0]==300,"Real local buffer withdraws network FE first");}
            // A real queued factory recipe pays the reduced FE cost and completes through the same path.
            var id=ResourceLocation.parse("ae2ts:unified_network_fee");var recipes=new ArrayList<RecipeHolder<?>>(h.getLevel().getRecipeManager().getRecipes());recipes.removeIf(r->r.id().equals(id));
            recipes.add(new RecipeHolder<>(id,new org.ae2ts.ae2ts.factory.FactoryRecipe(List.of(new GenericStack(AEItemKey.of(Items.PRISMARINE_SHARD),1)),List.of(new GenericStack(AEItemKey.of(Items.PRISMARINE_CRYSTALS),1)),1,40960)));
            h.getLevel().getRecipeManager().replaceRecipes(recipes);var entry=TierRecipeCatalog.find(h.getLevel(),id);h.assertTrue(entry.energyAE()==256,"81920 original FE becomes 512FE once");
            var output=new KeyCounter();real.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Output fixture");}public long insert(AEKey key,long amount,Actionable mode,IActionSource source){if(!key.equals(AEItemKey.of(Items.PRISMARINE_CRYSTALS)))return 0;if(mode==Actionable.MODULATE)output.add(key,amount);return amount;}public void getAvailableStacks(KeyCounter out){out.addAll(output);}}));
            var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.PRISMARINE_SHARD),1)),entry.outputs()),h.getLevel());
            var supplied=new KeyCounter[]{new KeyCounter()};supplied[0].add(AEItemKey.of(Items.PRISMARINE_SHARD),1);var work=new TierNetworkWork(4);h.assertTrue(work.accept(host,1,pattern,supplied),"Actual queued order accepted");flux[0]=512;paidAE[0]=0;work.tick(host,grid,IActionSource.empty());
            h.assertTrue(output.get(AEItemKey.of(Items.PRISMARINE_CRYSTALS))==1&&!work.hasContents(),"Paid order actually completes");
            h.assertTrue(loaded?flux[0]==0&&paidAE[0]==0:paidAE[0]==256,"Actual order uses network FE first or AE fallback");
            h.succeed();
        });
    }
}
