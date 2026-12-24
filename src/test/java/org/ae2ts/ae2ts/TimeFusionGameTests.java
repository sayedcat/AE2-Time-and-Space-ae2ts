package org.ae2ts.ae2ts;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.api.networking.security.*;
import appeng.core.definitions.AEBlocks;
import com.brandon3055.draconicevolution.api.DraconicAPI;
import com.brandon3055.draconicevolution.api.crafting.*;
import com.brandon3055.draconicevolution.blocks.tileentity.*;
import com.brandon3055.draconicevolution.blocks.machines.CraftingInjector;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.draconic.*;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import java.util.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TimeFusionGameTests {
    public static final BlockPos P=new BlockPos(8,6,8);
    public static Block block(String id){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("draconicevolution:"+id));}
    public static AEKey fe(){return com.glodblock.github.appflux.common.me.key.FluxKey.of(com.glodblock.github.appflux.common.me.key.type.EnergyType.FE);}
    public static class Store implements MEStorage {
        public final KeyCounter items=new KeyCounter();public long energy,spent,withdrawalLimit=Long.MAX_VALUE;public boolean acceptItems;
        public Component getDescription(){return Component.literal("Fusion fixture storage");}
        public void getAvailableStacks(KeyCounter out){out.addAll(items);if(energy>0)out.add(fe(),energy);}
        public long extract(AEKey key,long n,Actionable mode,IActionSource source){long taken=Math.min(n,key.equals(fe())?energy:items.get(key));if(mode==Actionable.MODULATE){if(key.equals(fe())){taken=Math.min(taken,withdrawalLimit);energy-=taken;spent+=taken;}else items.remove(key,taken);}return taken;}
        public long insert(AEKey key,long n,Actionable mode,IActionSource source){if(!key.equals(fe())&&!acceptItems)return 0;if(mode==Actionable.MODULATE){if(key.equals(fe()))energy+=n;else items.add(key,n);}return n;}
    }
    public record Fixture(TileFusionCraftingCore core,TimeFusionHost host,IPatternDetails pattern,KeyCounter[] inputs,ItemStack output,RecipeHolder<IFusionRecipe> recipe){}
    public static Fixture setup(GameTestHelper h,boolean extended,String injector){return setup(h,extended,injector,"components/awakened_core");}
    public static Fixture setup(GameTestHelper h,boolean extended,String injector,String recipeId){
        if(!net.neoforged.fml.ModList.get().isLoaded("draconicevolution"))throw new AssertionError("DE required");
        h.setBlock(P,block("crafting_core"));var c=(TileFusionCraftingCore)h.getBlockEntity(P);var host=(TimeFusionHost)c;
        for(int side=0;side<2;side++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++){
            var pos=P.offset(side==0?-4:4,y,z);h.setBlock(pos,block(injector).defaultBlockState().setValue(CraftingInjector.FACING,side==0?Direction.EAST:Direction.WEST));
        }
        var player=GameTestPlayers.create(h);try{host.ae2ts$timeFusion().infiltrated=true;host.ae2ts$timeFusion().install((extended?ConjugatePatternProviderRegistration.EXTENDED_ITEM:ConjugatePatternProviderRegistration.ITEM).toStack(),player);}finally{player.connection.disconnect(Component.literal("done"));}
        var holder=(RecipeHolder<IFusionRecipe>)(RecipeHolder<?>)h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("draconicevolution:"+recipeId)).orElseThrow();
        var recipe=holder.value();var pool=new KeyCounter();pool.add(AEItemKey.of(recipe.getCatalyst().getItems()[0]),1);for(var i:recipe.fusionIngredients())pool.add(AEItemKey.of(i.get().getItems()[0]),1);
        var out=recipe.getResultItem(h.getLevel().registryAccess());var encoded=PatternDetailsHelper.encodeProcessingPattern(java.util.stream.StreamSupport.stream(pool.spliterator(),false).map(e->new GenericStack(e.getKey(),e.getLongValue())).toList(),List.of(new GenericStack(AEItemKey.of(out),out.getCount())));
        host.getLogic().getPatternInv().setItemDirect(host.ae2ts$timeFusion().capacity()-1,encoded);host.getLogic().updatePatterns();
        h.setBlock(P.above(),AEBlocks.CREATIVE_ENERGY_CELL.block());
        return new Fixture(c,host,PatternDetailsHelper.decodePattern(encoded,h.getLevel()),new KeyCounter[]{pool},out,holder);
    }
    public static Store mount(Fixture f,long energy){var store=new Store();store.energy=energy;f.host.getActionableNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(store));return store;}
    private static long returned(Fixture f){var inv=f.host.getLogic().getReturnInv();long n=0;for(int i=0;i<inv.size();i++)if(AEItemKey.of(f.output).equals(inv.getKey(i)))n+=inv.getAmount(i);return n;}
    @GameTest(template="fusion_empty",timeoutTicks=900)
    public static void realNativeRecipeExactEnergyAndReturn(GameTestHelper h){var f=setup(h,false,"wyvern_crafting_injector");h.runAtTickTime(100,()->{
        h.assertTrue(f.host.getActionableNode()!=null&&f.host.getActionableNode().isActive(),"Native core exposes real AE node with channel");var store=mount(f,2000000);
        h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Native fusion recipe accepted: "+f.host.ae2ts$timeFusion().status);
        h.assertTrue(f.inputs[0].isEmpty()&&f.core.getCatalystStack().getCount()==1,"Only accepted batch transfers actual catalyst");
        h.assertTrue(f.core.getInjectors().stream().filter(i->!i.getInjectorStack().isEmpty()).count()==8,"Eight ingredients reach real native injectors");
        h.succeedWhen(()->{h.assertTrue(returned(f)==1,"Native DE produces exactly one awakened core in return inventory");h.assertTrue(store.spent==1000000,"Exactly 1000000 FE pays 1000000 OP recipe");h.assertFalse(f.host.ae2ts$timeFusion().task,"Task clears after return");h.assertTrue(f.core.getInjectors().stream().allMatch(i->i.getInjectorStack().isEmpty()),"Native ingredients consumed once");});
    });}
    @GameTest(template="fusion_empty",timeoutTicks=1000)
    public static void insufficientEnergyStopsAndResumes(GameTestHelper h){var f=setup(h,true,"chaotic_crafting_injector");h.runAtTickTime(100,()->{
        var store=mount(f,0);h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Task starts waiting for real network FE");
        h.runAfterDelay(30,()->{h.assertTrue(store.spent==0&&f.host.ae2ts$timeFusion().paid==0&&f.core.getFusionState()==IFusionStateMachine.FusionState.CHARGING,"Zero FE pauses charge and native progression");
        h.assertTrue(f.host.ae2ts$timeFusion().status.equals("energy"),"Missing FE reported only for active task");store.energy=400000;
        h.runAfterDelay(100,()->{store.energy=0;long paid=f.host.ae2ts$timeFusion().paid;h.assertTrue(paid==0&&store.spent==0,"Insufficient full-stage FE waits without partial charging");
        h.runAfterDelay(30,()->{h.assertTrue(f.host.ae2ts$timeFusion().paid==paid&&f.core.getFusionState()==IFusionStateMachine.FusionState.CHARGING,"Insufficient next charge pauses without losing inputs");store.energy+=1000000;
        h.succeedWhen(()->{h.assertTrue(returned(f)==1,"Supply recovery continues same recipe");h.assertTrue(store.spent==1000000,"Pause and resume never doubles recipe cost");});});});});
    });}
    @GameTest(template="fusion_empty",timeoutTicks=1000)
    public static void injectorTierAndOccupancyRejectAtomically(GameTestHelper h){var f=setup(h,false,"basic_crafting_injector");h.runAtTickTime(100,()->{
        var before=new KeyCounter();before.addAll(f.inputs[0]);h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Basic injectors reject wyvern recipe");h.assertTrue(f.host.ae2ts$timeFusion().status.equals("tier"),"Required injector tier diagnosed");
        h.assertTrue(f.core.getCatalystStack().isEmpty()&&f.inputs[0].get(AEItemKey.of(Items.NETHER_STAR))==1,"Tier failure takes no materials");
        var injector=f.core.getInjectors().getFirst();injector.setInjectorStack(new ItemStack(Items.DIRT));h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Occupied injector refuses dispatch");h.assertTrue(injector.getInjectorStack().is(Items.DIRT),"Foreign item never overwritten");h.succeed();
    });}
    @GameTest(template="fusion_empty",timeoutTicks=900)
    public static void mixedTierSelectsEligibleAndFullReturnWaits(GameTestHelper h){var f=setup(h,true,"chaotic_crafting_injector");
        for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)h.setBlock(P.offset(-4,y,z),block("basic_crafting_injector").defaultBlockState().setValue(CraftingInjector.FACING,Direction.EAST));
        h.runAtTickTime(100,()->{var store=mount(f,1000000);var inv=f.host.getLogic().getReturnInv();for(int i=0;i<inv.size();i++)inv.setStack(i,new GenericStack(AEItemKey.of(Items.DIRT),64));
        h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Mixed tier layout chooses eight eligible injectors");h.assertTrue(f.core.getInjectors().stream().filter(i->!i.getInjectorStack().isEmpty()).allMatch(i->i.getInjectorTier().index>=1),"No low tier injector receives recipe material");
        h.runAfterDelay(400,()->{h.assertTrue(f.host.ae2ts$timeFusion().task&&!f.core.getOutputStack().isEmpty(),"Full return inventory retains native product and task");h.assertTrue(store.spent==1000000,"Buffered output does not repeat energy cost");inv.setStack(0,null);
        h.succeedWhen(()->{h.assertTrue(returned(f)==1&&!f.host.ae2ts$timeFusion().task,"Free slot resumes exact native output return");});});
    });}
    @GameTest(template="fusion_empty",timeoutTicks=1000)
    public static void realAeCpuOrderCompletesFromReturn(GameTestHelper h){var f=setup(h,false,"chaotic_crafting_injector");h.setBlock(P.above(2),AEBlocks.CRAFTING_STORAGE_1K.block());h.runAtTickTime(100,()->{
        var store=mount(f,1000000);store.acceptItems=true;store.items.addAll(f.inputs[0]);var service=f.host.getActionableNode().getGrid().getCraftingService();var cpu=service.getCpus().stream().findFirst().orElseThrow();
        var plan=new appeng.crafting.CraftingPlan(new GenericStack(AEItemKey.of(f.output),1),64,false,false,f.inputs[0],new KeyCounter(),new KeyCounter(),Map.of(f.pattern,1L));
        h.assertTrue(service.submitJob(plan,null,cpu,false,new appeng.me.helpers.MachineSource(f.host)).successful(),"Real AE CPU accepts fusion order");
        h.succeedWhen(()->{h.assertTrue(!cpu.isBusy()&&store.items.get(AEItemKey.of(f.output))==1,"Actual output reaches network before CPU completes");h.assertTrue(store.spent==1000000,"CPU order pays exact FE");for(var e:f.inputs[0])h.assertTrue(store.items.get(e.getKey())==0,"CPU takes actual ingredients once");});
    });}
    @GameTest(template="fusion_empty",timeoutTicks=1000)
    public static void nativeNbtReloadPreservesTaskAndPaidCharge(GameTestHelper h){var f=setup(h,true,"chaotic_crafting_injector");h.runAtTickTime(100,()->{
        var store=mount(f,1000000);store.withdrawalLimit=100000;h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Start native saved task");h.runAfterDelay(1,()->{
        store.energy=0;long paid=f.host.ae2ts$timeFusion().paid;h.assertTrue(paid==100000,"Changing storage partially accepts actual withdrawal before native reload");var tag=f.core.saveWithFullMetadata(h.getLevel().registryAccess());
        var replacement=(TileFusionCraftingCore)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(f.core.getBlockPos(),f.core.getBlockState(),tag,h.getLevel().registryAccess());
        h.getLevel().removeBlockEntity(f.core.getBlockPos());h.getLevel().setBlockEntity(replacement);var host=(TimeFusionHost)replacement;
        h.assertTrue(host.ae2ts$timeFusion().task&&host.ae2ts$timeFusion().paid==paid,"Complete native NBT retains task and payment ledger");
        h.runAfterDelay(80,()->{var rf=new Fixture(replacement,host,f.pattern,f.inputs,f.output,f.recipe);var next=mount(rf,1000000-paid);h.succeedWhen(()->{h.assertTrue(returned(rf)==1,"Native reload continues same real recipe");h.assertTrue(next.spent+paid==1000000,"Reloaded task never charges already paid OP twice");});});
        });
    });}
    @GameTest(template="fusion_empty",timeoutTicks=1000)
    public static void scissorsNativeMenuPaginationAndMining(GameTestHelper h){var f=setup(h,true,"chaotic_crafting_injector");h.runAtTickTime(100,()->{
        var player=GameTestPlayers.create(h);try{
        var menu=new TimeFusionMenu(TimeFusionRegistration.MENU.get(),42,player.getInventory(),f.host);h.assertTrue(menu.pages()==2,"Extended provider exposes two real pattern pages");menu.selectPage(1);h.assertTrue(menu.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN).get(71).isActive(),"Native last slot active only on second page");
        h.getLevel().destroyBlock(f.core.getBlockPos(),true,player);var items=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(f.core.getBlockPos()).inflate(2));
        h.assertTrue(items.stream().filter(i->i.getItem().is(ConjugatePatternProviderRegistration.EXTENDED_ITEM.get())).mapToInt(i->i.getItem().getCount()).sum()==1,"Mining returns embedded extended provider once");h.assertTrue(items.stream().anyMatch(i->i.getItem().is(appeng.core.definitions.AEItems.PROCESSING_PATTERN.asItem())),"Mining preserves actual installed pattern");h.succeed();
        }finally{player.connection.disconnect(Component.literal("done"));}
    });}
    @GameTest(template="fusion_empty",timeoutTicks=1000)
    public static void nativeChaoticTierRecipeExactEnergy(GameTestHelper h){var f=setup(h,false,"chaotic_crafting_injector","machines/reactor_core");h.runAtTickTime(100,()->{
        var store=mount(f,f.recipe.value().getEnergyCost());h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Chaotic native reactor recipe dispatched");
        h.succeedWhen(()->{h.assertTrue(returned(f)==1,"Native chaotic reactor recipe returns real core");h.assertTrue(store.spent==64000000,"Chaotic recipe charges exact 64000000 FE");});
    });}
    @GameTest(template="fusion_empty",timeoutTicks=1000)
    public static void networkOfflinePausesOwnedTask(GameTestHelper h){var f=setup(h,false,"chaotic_crafting_injector");h.runAtTickTime(100,()->{
        mount(f,0);h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Online task dispatches");h.setBlock(P.above(),Blocks.AIR);
        h.runAfterDelay(10,()->{long paid=f.host.ae2ts$timeFusion().paid;int counter=f.core.getCounter();h.runAfterDelay(30,()->{
        h.assertTrue(f.host.ae2ts$timeFusion().paid==paid&&f.core.getCounter()==counter,"Offline network pauses payment and native progress");h.setBlock(P.above(),AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.runAfterDelay(40,()->{mount(f,1000000-f.host.ae2ts$timeFusion().paid);h.succeedWhen(()->h.assertTrue(returned(f)==1,"Reconnected core resumes original owned task"));});});});
    });}

    private static void phases(GameTestHelper h,boolean extended,String injector,String recipe){
        var f=setup(h,extended,injector,recipe);h.runAtTickTime(100,()->{
            long cost=f.recipe.value().getEnergyCost();var store=mount(f,cost);
            h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Real native task dispatched for one-tick charge and native crafting");
            h.assertTrue(store.spent==0&&returned(f)==0,"Dispatch does not precharge or create output");
            h.runAfterDelay(1,()->{
                h.assertTrue(f.core.getFusionState()==IFusionStateMachine.FusionState.CRAFTING&&f.core.isCrafting(),"First actual world tick finishes charging and enters crafting");
                h.assertTrue(store.spent==cost&&f.host.ae2ts$timeFusion().paid==cost,"First tick withdraws full exact recipe cost");
                h.assertTrue(returned(f)==0&&f.core.getOutputStack().isEmpty(),"Charging tick never produces early output");
                int ticks=com.brandon3055.draconicevolution.DEConfig.fusionCraftTime.get(f.core.getMinimumTier().index);
                h.runAfterDelay(1,()->h.assertTrue(returned(f)==0&&f.core.isCrafting()&&f.core.getCounter()<ticks,"Charged automatic fusion retains native crafting duration"));
                h.succeedWhen(()->{
                    h.assertTrue(returned(f)==1&&!f.core.isCrafting()&&!f.host.ae2ts$timeFusion().task,"Native-duration crafting returns exactly one product");
                    h.assertTrue(store.spent==cost&&store.energy==0,"Crafting never withdraws twice");
                });
            });
        });
    }
    @GameTest(template="fusion_empty",timeoutTicks=1000)
    public static void normalProviderWyvernInstantChargeNativeCrafting(GameTestHelper h){phases(h,false,"wyvern_crafting_injector","components/awakened_core");}
    @GameTest(template="fusion_empty",timeoutTicks=1000)
    public static void extendedProviderChaoticInstantChargeNativeCrafting(GameTestHelper h){phases(h,true,"chaotic_crafting_injector","machines/reactor_core");}
    @GameTest(template="fusion_empty",timeoutTicks=250)
    public static void manualFusionRetainsNativeTiming(GameTestHelper h){var f=setup(h,false,"wyvern_crafting_injector");h.runAtTickTime(100,()->{
        var recipe=f.recipe.value();f.core.updateInjectors();f.core.setCatalystStack(recipe.getCatalyst().getItems()[0].copy());
        for(int i=0;i<recipe.fusionIngredients().size();i++)f.core.getInjectors().get(i).setInjectorStack(recipe.fusionIngredients().get(i).get().getItems()[0].copy());
        f.core.inventoryChanged();f.core.startCraft();h.assertTrue(f.core.isCrafting()&&!f.host.ae2ts$timeFusion().task,"Manual native task starts without provider ownership");
        h.runAfterDelay(2,()->{
            h.assertTrue(f.core.getFusionState()==IFusionStateMachine.FusionState.CHARGING,"Manual native charging retains external OP requirement");
            for(var i:f.core.getInjectors())if(!i.getInjectorStack().isEmpty())i.setInjectorEnergy(i.getEnergyRequirement());
            h.runAfterDelay(3,()->{
                h.assertTrue(f.core.isCrafting()&&f.core.getFusionState()==IFusionStateMachine.FusionState.CRAFTING&&f.core.getCounter()<com.brandon3055.draconicevolution.DEConfig.fusionCraftTime.get(f.core.getMinimumTier().index),"Manual native crafting retains configured duration");
                h.assertTrue(f.core.getOutputStack().isEmpty(),"Manual fusion does not inherit one-tick completion");h.succeed();
            });
        });
    });}
    private static ItemStack saved(ItemStack stack,int marker){
        var copy=stack.copy();var tag=new net.minecraft.nbt.CompoundTag();tag.putString("id","draconicevolution:crafting_injector");tag.putLong("energy",marker);tag.putString("fixture","saved injector "+marker);
        copy.set(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA,net.minecraft.world.item.component.CustomData.of(tag));
        copy.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Saved "+marker));return copy;
    }
    private static Fixture savedPattern(Fixture f,GameTestHelper h,boolean inputSaved,boolean outputSaved){
        var inputs=new KeyCounter();for(var e:f.inputs[0]){
            var key=e.getKey();if(inputSaved&&org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching.injector(key))key=AEItemKey.of(saved(((AEItemKey)key).toStack(),111));inputs.add(key,e.getLongValue());
        }
        var encoded=PatternDetailsHelper.encodeProcessingPattern(java.util.stream.StreamSupport.stream(inputs.spliterator(),false).map(e->new GenericStack(e.getKey(),e.getLongValue())).toList(),
                List.of(new GenericStack(AEItemKey.of(outputSaved?saved(f.output,222):f.output),1)));
        f.host.getLogic().getPatternInv().clear();f.host.getLogic().getPatternInv().setItemDirect(0,encoded);f.host.getLogic().updatePatterns();
        return new Fixture(f.core,f.host,PatternDetailsHelper.decodePattern(encoded,h.getLevel()),new KeyCounter[]{inputs},f.output,f.recipe);
    }
    @GameTest(template="fusion_empty",timeoutTicks=220)
    public static void injectorMatchingPreservesAllFourTiersAndStorageData(GameTestHelper h){
        for(var id:List.of("basic_crafting_injector","wyvern_crafting_injector","awakened_crafting_injector","chaotic_crafting_injector")){
            var plain=AEItemKey.of(block(id));var a=AEItemKey.of(saved(plain.toStack(),1));var b=AEItemKey.of(saved(plain.toStack(),2));
            h.assertTrue(InjectorPatternMatching.same(a,b)&&InjectorPatternMatching.plain(a).equals(plain),"Same injector tier ignores components for crafting: "+id);
            h.assertTrue(!a.equals(b)&&a.matches(saved(plain.toStack(),1)),"Storage identity and exact stack matching retain real data");
            var loaded=AEItemKey.fromTag(h.getLevel().registryAccess(),a.toTag(h.getLevel().registryAccess()));h.assertTrue(loaded.equals(a),"Saved injector round-trips without losing components");
            for(var other:List.of("basic_crafting_injector","wyvern_crafting_injector","awakened_crafting_injector","chaotic_crafting_injector"))
                h.assertTrue(InjectorPatternMatching.same(a,AEItemKey.of(block(other)))==id.equals(other),"Tier identities remain separate");
        }
        var core=AEItemKey.of(saved(block("crafting_core").asItem().getDefaultInstance(),5));
        h.assertTrue(InjectorPatternMatching.plain(core)==core&&!InjectorPatternMatching.same(core,AEItemKey.of(block("crafting_core"))),"Other DE blocks keep strict data matching");
        var tool=AEItemKey.of(saved(new ItemStack(Items.DIAMOND_PICKAXE),5));h.assertTrue(InjectorPatternMatching.plain(tool)==tool,"Tools remain unchanged");h.succeed();
    }
    @GameTest(template="fusion_empty",timeoutTicks=300)
    public static void oldSavedOutputThousandOrderNativePlan(GameTestHelper h){var f=savedPattern(setup(h,false,"chaotic_crafting_injector","machines/wyvern_crafting_injector"),h,false,true);
        h.runAtTickTime(100,()->{
            var store=mount(f,0);for(var e:f.inputs[0])store.items.add(e.getKey(),e.getLongValue()*1000);
            var service=f.host.getActionableNode().getGrid().getCraftingService();var target=AEItemKey.of(saved(f.output,333));
            h.assertTrue(!service.getCraftingFor(target).isEmpty(),"Old saved output sample finds native pattern");
            var future=service.beginCraftingCalculation(h.getLevel(),()->new appeng.me.helpers.MachineSource(f.host),target,1000,appeng.api.networking.crafting.CalculationStrategy.REPORT_MISSING_ITEMS);
            h.succeedWhen(()->{try{
                h.assertTrue(future.isDone(),"Native planner completes 1000 saved injector order");var plan=future.get();
                h.assertTrue(!plan.simulation()&&plan.missingItems().isEmpty(),"No phantom missing saved injector: "+plan.missingItems());
                h.assertTrue(plan.finalOutput().what().equals(AEItemKey.of(f.output))&&plan.patternTimes().get(f.pattern)==1000L,"1000 crafts use ordinary injector output without forging data");h.succeed();
            }catch(java.util.concurrent.ExecutionException|InterruptedException e){throw new RuntimeException(e);}});
        });
    }
    @GameTest(template="fusion_empty",timeoutTicks=400)
    public static void savedInputsAndOutputsNativeCpuOrder(GameTestHelper h){injectorOrder(h,false);}
    @GameTest(template="fusion_empty",timeoutTicks=400)
    public static void savedInputsAndOutputsExactCpuOrder(GameTestHelper h){injectorOrder(h,true);}
    private static void injectorOrder(GameTestHelper h,boolean exact){
        var f=savedPattern(setup(h,true,"chaotic_crafting_injector","machines/wyvern_crafting_injector"),h,true,true);h.setBlock(P.above(2),AEBlocks.CRAFTING_STORAGE_4K.block());
        h.runAtTickTime(100,()->{
            var store=mount(f,96000);store.acceptItems=true;
            for(var e:f.inputs[0])if(InjectorPatternMatching.injector(e.getKey())){
                store.items.add(AEItemKey.of(block("basic_crafting_injector")),1);store.items.add(AEItemKey.of(saved(block("basic_crafting_injector").asItem().getDefaultInstance(),444)),2);
            }else store.items.add(e.getKey(),e.getLongValue()*3);
            var source=new appeng.me.helpers.MachineSource(f.host);var service=f.host.getActionableNode().getGrid().getCraftingService();var cpu=service.getCpus().iterator().next();var target=AEItemKey.of(saved(f.output,555));
            var submitted=new boolean[1];
            java.util.concurrent.Future<appeng.api.networking.crafting.ICraftingPlan> future=exact?null:service.beginCraftingCalculation(h.getLevel(),()->source,target,3,appeng.api.networking.crafting.CalculationStrategy.REPORT_MISSING_ITEMS);
            var exactPlan=exact?org.ae2ts.ae2ts.crafting.amount.ExactCraftingPlanner.plan(f.host.getActionableNode().getGrid(),source,h.getLevel(),target,org.ae2ts.ae2ts.crafting.amount.ExactCount.of(3)):null;
            if(exact){h.assertTrue(!exactPlan.simulation(),"Exact plan accepts mixed stored NBT variants: "+exactPlan.missing());h.assertTrue(org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.submit(cpu,f.host.getActionableNode().getGrid(),exactPlan,source).successful(),"Exact real CPU accepts injector order");submitted[0]=true;}
            h.succeedWhen(()->{try{
                if(!submitted[0]){h.assertTrue(future.isDone(),"Native calculation finishes");var plan=future.get();h.assertTrue(!plan.simulation(),"Mixed stored injector data satisfies real plan: "+plan.missingItems());h.assertTrue(service.submitJob(plan,null,cpu,false,source).successful(),"Real CPU accepts NBT-flexible order");submitted[0]=true;}
                h.assertTrue(!cpu.isBusy()&&store.items.get(AEItemKey.of(f.output))==3,"Native real products return and finish all three crafts");
                h.assertTrue(store.spent==96000,"Three native recipes pay exact FE");
                for(var e:store.items)h.assertTrue(e.getLongValue()==0||e.getKey().equals(AEItemKey.of(f.output)),"All real ingredients consumed exactly once");
            }catch(java.util.concurrent.ExecutionException|InterruptedException e){throw new RuntimeException(e);}});
        });
    }
    @GameTest(template="fusion_empty",timeoutTicks=220)
    public static void sparseProcessingPushPreservesSavedInjectorComponents(GameTestHelper h){var f=savedPattern(setup(h,false,"chaotic_crafting_injector","machines/wyvern_crafting_injector"),h,true,false);
        var actual=new KeyCounter();for(var e:f.inputs[0])actual.add(InjectorPatternMatching.injector(e.getKey())?AEItemKey.of(saved(block("basic_crafting_injector").asItem().getDefaultInstance(),888)):e.getKey(),e.getLongValue());
        var expected=new KeyCounter();expected.addAll(actual);var pushed=new KeyCounter();f.pattern.pushInputsToExternalInventory(new KeyCounter[]{actual},pushed::add);
        for(var e:expected)h.assertTrue(pushed.get(e.getKey())==e.getLongValue(),"External push retains actual supplied key/components");
        h.assertTrue(f.pattern.getInputs()[0]!=null,"Pattern still decoded");h.succeed();
    }
    @GameTest(template="fusion_empty",timeoutTicks=220)
    public static void itemCellRetainsDistinctInjectorNbtAfterReload(GameTestHelper h){
        var disk=appeng.core.definitions.AEItems.ITEM_CELL_1K.stack();var cell=appeng.api.storage.StorageCells.getCellInventory(disk,null);
        var item=block("wyvern_crafting_injector").asItem();var a=AEItemKey.of(saved(item.getDefaultInstance(),11));var b=AEItemKey.of(saved(item.getDefaultInstance(),22));var plain=AEItemKey.of(item);
        for(var key:List.of(a,b,plain))h.assertTrue(cell.insert(key,7,Actionable.MODULATE,IActionSource.empty())==7,"Real disk accepts injector data variant");
        var serialized=disk.save(h.getLevel().registryAccess());var restored=ItemStack.parse(h.getLevel().registryAccess(),serialized).orElseThrow();var loaded=appeng.api.storage.StorageCells.getCellInventory(restored,null);
        h.assertTrue(loaded.getAvailableStacks().size()==3,"Three distinct physical variants survive real disk persistence");
        for(var key:List.of(a,b,plain)){h.assertTrue(loaded.extract(key,7,Actionable.MODULATE,IActionSource.empty())==7,"Real disk returns exact variant");h.assertTrue(AEItemKey.of(key.toStack()).equals(key),"Withdrawn physical stack keeps saved data");}h.succeed();
    }
    @GameTest(template="fusion_empty",timeoutTicks=220)
    public static void amountMenuNormalizesOnlyInjectorTarget(GameTestHelper h){var f=setup(h,false,"chaotic_crafting_injector");h.runAtTickTime(100,()->{
        var player=GameTestPlayers.create(h);try{
            var menu=new appeng.menu.me.crafting.CraftAmountMenu(42,player.getInventory(),f.host);
            var setter=appeng.menu.me.crafting.CraftAmountMenu.class.getDeclaredMethod("setWhatToCraft",AEKey.class,int.class);setter.setAccessible(true);
            setter.invoke(menu,AEItemKey.of(saved(block("wyvern_crafting_injector").asItem().getDefaultInstance(),6)),1000);
            h.assertTrue(menu.getWhatToCraft().what().equals(AEItemKey.of(block("wyvern_crafting_injector"))),"Actual order menu converts saved injector target to ordinary output");
            var strict=AEItemKey.of(saved(new ItemStack(Items.DIAMOND_PICKAXE),6));setter.invoke(menu,strict,1);
            h.assertTrue(menu.getWhatToCraft().what().equals(strict),"Actual order menu preserves other item data");h.succeed();
        }catch(ReflectiveOperationException e){throw new RuntimeException(e);}finally{player.connection.disconnect(Component.literal("done"));}
    });}
    @GameTest(template="fusion_empty",timeoutTicks=1000)
    public static void returnedSavedOutputCompletesCpuWithoutLosingData(GameTestHelper h){
        var f=setup(h,false,"chaotic_crafting_injector","machines/wyvern_crafting_injector");h.setBlock(P.above(2),AEBlocks.CRAFTING_STORAGE_4K.block());
        h.runAtTickTime(100,()->{
            var store=mount(f,32000);store.acceptItems=true;store.items.addAll(f.inputs[0]);var returns=f.host.getLogic().getReturnInv();
            for(int i=0;i<returns.size();i++)returns.setStack(i,new GenericStack(AEItemKey.of(Items.DIRT),64));store.acceptItems=false;
            var service=f.host.getActionableNode().getGrid().getCraftingService();var cpu=service.getCpus().iterator().next();
            var plan=new appeng.crafting.CraftingPlan(new GenericStack(AEItemKey.of(saved(f.output,777)),1),64,false,false,f.inputs[0],new KeyCounter(),new KeyCounter(),Map.of(f.pattern,1L));
            h.assertTrue(service.submitJob(plan,null,cpu,false,new appeng.me.helpers.MachineSource(f.host)).successful(),"Native CPU starts exact ordinary-output order");
            h.runAfterDelay(com.brandon3055.draconicevolution.DEConfig.fusionCraftTime.get(3)+40,()->{
                h.assertTrue(!f.core.isCrafting()&&!f.core.getOutputStack().isEmpty()&&cpu.isBusy(),"Real native product waits in full buffer before CPU confirmation");
                var actual=saved(f.core.getOutputStack(),999);f.core.setOutputStack(actual);var actualKey=AEItemKey.of(actual);
                returns.setStack(0,null);store.acceptItems=true;
                h.succeedWhen(()->{
                    h.assertTrue(!cpu.isBusy()&&store.items.get(actualKey)==1,"Returned saved-data output completes CPU and keeps physical components");
                    h.assertTrue(store.items.get(AEItemKey.of(f.output))==0&&store.spent==32000,"No ordinary duplicate output or second energy payment");
                });
            });
        });
    }
    @GameTest(template="fusion_empty",timeoutTicks=300)
    public static void recursiveTimePlannerUsesAllStoredInjectorVariants(GameTestHelper h){
        var f=savedPattern(setup(h,false,"chaotic_crafting_injector","machines/wyvern_crafting_injector"),h,false,true);
        h.runAtTickTime(100,()->{
            var store=mount(f,0);for(var e:f.inputs[0])if(InjectorPatternMatching.injector(e.getKey()))
                store.items.add(AEItemKey.of(saved(((AEItemKey)e.getKey()).toStack(),555)),3);
            else store.items.add(e.getKey(),e.getLongValue()*3);
            var grid=f.host.getActionableNode().getGrid();var source=new appeng.me.helpers.MachineSource(f.host);
            var plan=org.ae2ts.ae2ts.crafting.amount.ExactCraftingPlanner.prepare(grid,source,h.getLevel(),AEItemKey.of(saved(f.output,111)),org.ae2ts.ae2ts.crafting.amount.ExactCount.of(3),true).get();
            h.assertTrue(!plan.simulation(),"Recursive time planning respects stored variants instead of incorrectly applying deterministic fast path: "+plan.missing());
            h.assertTrue(plan.tasks().get(f.pattern).asLong().orElseThrow()==3,"Recursive time planner retains all three real native operations");h.succeed();
        });
    }
}
