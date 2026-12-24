package org.ae2ts.ae2ts;

import java.util.*;
import java.lang.reflect.Proxy;
import appeng.api.config.*;
import appeng.api.stacks.*;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.machine.*;
import org.ae2ts.ae2ts.assembly.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TierEnergyGameTests {
    static final ResourceLocation ID=ResourceLocation.parse("ae2ts:energy_base_fixture");
    static void fixture(GameTestHelper h){
        var recipes=new ArrayList<RecipeHolder<?>>(h.getLevel().getRecipeManager().getRecipes());recipes.removeIf(r->r.id().equals(ID));
        recipes.add(new RecipeHolder<>(ID,new BatchRecipe("injector",List.of(new BatchRecipe.Input(Ingredient.of(Items.TUFF),1)),new ItemStack(Items.CALCITE),640,16000000,0)));h.getLevel().getRecipeManager().replaceRecipes(recipes);
    }
    static TierRecipeCatalog.Entry entry(GameTestHelper h){return TierRecipeCatalog.find(h.getLevel(),ID);}
    @GameTest(template="empty",timeoutTicks=60)
    public static void localInheritedBatchPaysBase16MillionAndPersists(GameTestHelper h){
        fixture(h);h.setBlock(2,1,1,SpacetimeAssemblyRegistration.BLOCK.get());var be=(SpacetimeAssemblyBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        var energy=new CompoundTag();energy.putDouble("StoredEnergyFE",100000);be.energyBuffer().load(energy);be.inventory().setStackInSlot(0,new ItemStack(Items.TUFF,256));
        for(int i=0;i<20;i++)SpacetimeAssemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(Math.abs(be.energyBuffer().storedFE()-50000)<0.001&&be.inventory().getStackInSlot(9).isEmpty(),"Half inherited batch costs 8M FE, no early output");
        var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());be.loadWithComponents(saved,h.getLevel().registryAccess());
        for(int i=0;i<20;i++)SpacetimeAssemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(be.energyBuffer().storedFE()<0.001&&be.inventory().getStackInSlot(9).is(Items.CALCITE)&&be.inventory().getStackInSlot(9).getCount()==256,"256 outputs cost exactly base 16M FE after NBT");
        for(String machine:List.of("injector","engraver","assembly")){
            var v=TierRecipeCatalog.localViews(h.getLevel(),machine).stream().filter(r->r.result().is(Items.CALCITE)).findFirst().orElseThrow();
            h.assertTrue(v.energy()==100000&&v.result().getCount()==1,"Local recipe view preserves base energy: "+machine);
        }
        be.inventory().setStackInSlot(9,ItemStack.EMPTY);be.inventory().setStackInSlot(0,new ItemStack(Items.TUFF,256));SpacetimeAssemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(be.inventory().getStackInSlot(9).isEmpty(),"No second free batch");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=150)
    public static void networkFullAndPartialBatchesEachPayBaseEnergy(GameTestHelper h){
        fixture(h);h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,SpacetimeAssemblyRegistration.BLOCK.get());var host=(SpacetimeAssemblyBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        h.runAtTickTime(60,()->{
            var real=host.mainNode().getGrid();var stock=new KeyCounter();real.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Energy test output");}public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stock.add(k,n);return n;}public void getAvailableStacks(KeyCounter out){out.addAll(stock);}}));
            double base=entry(h).energyAE();double[] budget={0},paid={0};
            var energy=(appeng.api.networking.energy.IEnergyService)Proxy.newProxyInstance(TierEnergyGameTests.class.getClassLoader(),new Class[]{appeng.api.networking.energy.IEnergyService.class},(p,m,args)->{
                if(m.getName().equals("extractAEPower")){double n=Math.min((double)args[0],budget[0]);if(args[1]==Actionable.MODULATE){budget[0]-=n;paid[0]+=n;}return n;}return m.invoke(real.getEnergyService(),args);
            });
            var grid=(appeng.api.networking.IGrid)Proxy.newProxyInstance(TierEnergyGameTests.class.getClassLoader(),new Class[]{appeng.api.networking.IGrid.class},(p,m,args)->m.getName().equals("getEnergyService")?energy:m.invoke(real,args));
            var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.TUFF),1)),entry(h).outputs()),h.getLevel());
            for(int tier:List.of(4,5))for(boolean full:List.of(true,false)){
                var work=new TierNetworkWork(tier);long n=full?entry(h).maxCopies(tier):3;var inputs=new KeyCounter[]{new KeyCounter()};inputs[0].add(AEItemKey.of(Items.TUFF),n);h.assertTrue(work.accept(host,1,pattern,inputs),"Network order accepted");
                budget[0]=0;paid[0]=0;long before=stock.get(AEItemKey.of(Items.CALCITE));work.tick(host,grid,IActionSource.empty());h.assertTrue(paid[0]==0&&stock.get(AEItemKey.of(Items.CALCITE))==before,"No output without energy");
                budget[0]=base/2;work.tick(host,grid,IActionSource.empty());h.assertTrue(paid[0]==base/2&&stock.get(AEItemKey.of(Items.CALCITE))==before,"Partial supply keeps exact unpaid remainder");
                var tag=new CompoundTag();work.save(tag,h.getLevel().registryAccess());var loaded=new TierNetworkWork(tier);loaded.load(tag,h.getLevel().registryAccess());budget[0]=base/2;
                for(int i=0;i<entry(h).duration(tier);i++)loaded.tick(host,grid,IActionSource.empty());
                h.assertTrue(paid[0]==base&&stock.get(AEItemKey.of(Items.CALCITE))==before+n&&!loaded.hasContents(),"Base energy once for tier "+tier+", actual copies "+n);
            }h.succeed();
        });
    }
}
