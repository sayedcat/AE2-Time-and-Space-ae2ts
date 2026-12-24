package org.ae2ts.ae2ts;

import java.util.*;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.machine.*;
import org.ae2ts.ae2ts.injector.*;
import org.ae2ts.ae2ts.engraver.*;
import org.ae2ts.ae2ts.assembly.*;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class ProgressionRecipeGameTests {
    @GameTest(template="empty",batch="interface_recipe_forms",timeoutTicks=100)
    public static void interfaceFormsDefaultsAndMixedMaterials(GameTestHelper h){
        var reg=org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.TIME_ITEM;
        var block=AEItemKey.of(reg.get());var part=AEItemKey.of(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.TIME_PART.get());
        var r=recipe(h,"e03");h.assertTrue(r.result().is(reg.get()),"Time interface defaults to block output");
        h.assertTrue(recipe(h,"a04").result().is(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.CATCHUP_ITEM.get()),"Catchup defaults to block output");
        var input=recipe(h,"a04").inputs().getFirst();
        var inv=new net.neoforged.neoforge.items.ItemStackHandler(9);var a=recipe(h,"a04");int[] slots=java.util.stream.IntStream.range(0,9).toArray();fill(inv,slots,a);
        inv.setStackInSlot(0,part.toStack(input.count()));h.assertTrue(BatchWork.allocation(a,inv,slots)!=null,"Batch accepts flat interface");
        inv.setStackInSlot(0,block.toStack(input.count()));h.assertTrue(BatchWork.allocation(a,inv,slots)!=null,"Batch accepts block interface");
        var stock=new KeyCounter();stock.add(block,2);stock.add(part,2);
        MEStorage storage=new MEStorage(){
            public Component getDescription(){return Component.literal("Mixed interface forms");}
            public long extract(AEKey k,long n,Actionable action,IActionSource source){long got=Math.min(n,stock.get(k));if(action==Actionable.MODULATE)stock.remove(k,got);return got;}
            public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
        };
        var plan=InterfaceRecipeForms.plan(List.of(new GenericStack(block,4)),storage,IActionSource.empty());
        h.assertTrue(plan!=null&&plan.get(block)==2&&plan.get(part)==2&&stock.get(block)==2&&stock.get(part)==2,"Mixed forms simulated without spending");
        h.assertTrue(InterfaceRecipeForms.plan(List.of(new GenericStack(block,3),new GenericStack(part,2)),storage,IActionSource.empty())==null,"Overlapping forms cannot double spend");
        stock.remove(part,1);h.assertTrue(InterfaceRecipeForms.plan(List.of(new GenericStack(block,4)),storage,IActionSource.empty())==null,"Missing one form rejected");
        var modified=block.toStack(1);modified.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("custom"));
        stock.add(AEItemKey.of(modified),20);
        h.assertTrue(InterfaceRecipeForms.plan(List.of(new GenericStack(block,4)),storage,IActionSource.empty())==null,"Modified interfaces cannot satisfy default material");
        var hollow=(org.ae2ts.ae2ts.hollow.HollowRecipe)h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("ae2ts:progression/d01")).orElseThrow().value();
        h.assertTrue(hollow.outputs().getFirst().what().equals(AEItemKey.of(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.SURPASS_ITEM.get())),"Surpass defaults to block output");h.succeed();
    }
    @GameTest(template="empty",batch="progression_stellar",timeoutTicks=180)
    public static void stellarFactoryExactInputsTimeAndBlockedOutput(GameTestHelper h){
        var l=h.getLevel();var pos=h.absolutePos(new BlockPos(7,3,7));var facing=Direction.NORTH;
        for(var c:org.ae2ts.ae2ts.factory.FactoryStructure.cells())l.setBlock(c.at(pos,facing),c.block().defaultBlockState(),2);
        var m=(org.ae2ts.ae2ts.factory.FactoryBlockEntity)l.getBlockEntity(pos);
        l.setBlock(m.provider().getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        h.runAtTickTime(60,()->{
            m.invalidate();h.assertTrue(m.online(),"Actual formed factory online");
            var r=(org.ae2ts.ae2ts.factory.FactoryRecipe)l.getRecipeManager().byKey(ResourceLocation.parse("ae2ts:progression/stellar_pulsation")).orElseThrow().value();
            var star=AEItemKey.of(ModItem.STELLAR_PULSATION.get());var first=r.inputs().getFirst();
            long fee=r.inputs().stream().filter(v->v.what()==TimeKey.INSTANCE).mapToLong(GenericStack::amount).sum();
            var store=new KeyCounter();for(var in:r.inputs())if(in.what()!=TimeKey.INSTANCE)store.add(in.what(),in.amount());
            var time=new org.ae2ts.ae2ts.storage.TimeStorageCellInventory(new ItemStack(ModItem.TIME_STORAGE_CELL_1M.get()),null);
            time.insert(TimeKey.INSTANCE,fee,Actionable.MODULATE,IActionSource.empty());
            var grid=m.provider().getMainNode().getGrid();grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(time));
            var reject=new boolean[]{true};
            grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Finite stellar recipe stock");}
                public long extract(AEKey k,long n,Actionable a,IActionSource source){long got=Math.min(n,store.get(k));if(a==Actionable.MODULATE)store.remove(k,got);return got;}
                public long insert(AEKey k,long n,Actionable a,IActionSource source){if(k.equals(star)&&reject[0])return 0;if(a==Actionable.MODULATE)store.add(k,n);return n;}
                public void getAvailableStacks(KeyCounter out){out.addAll(store);}
            }));
            store.remove(first.what(),1);h.assertTrue(!handOff(l,r.inputs(),r.outputs(),store,(pattern,inputs)->m.acceptOrder(m.provider(),pattern,inputs)),"Missing material cannot submit order");m.tick();
            h.assertTrue(!m.hasContents()&&time.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,IActionSource.empty())==fee,"Missing one crystal spends neither other items nor time");
            store.add(first.what(),1);h.assertTrue(handOff(l,r.inputs(),r.outputs(),store,(pattern,inputs)->m.acceptOrder(m.provider(),pattern,inputs)),"Real order hands over exact materials");m.tick();
            h.assertTrue(m.ticksLeft()==r.ticks()&&time.amountMilliBuckets().signum()==0,"Exact one-operation materials and real time reserved");
            for(var in:r.inputs())if(in.what()!=TimeKey.INSTANCE)h.assertTrue(store.get(in.what())==0,"Exact stellar input "+in.what());
            var save=m.saveWithoutMetadata(l.registryAccess());m.loadWithComponents(save,l.registryAccess());m.invalidate();
            for(int i=0;i<r.ticks()+2;i++)m.tick();
            h.assertTrue(m.pendingReturns().get(star)==1&&store.get(star)==0,"Blocked network retains one paid stellar pulse across reload");
            reject[0]=false;m.tick();m.tick();h.assertTrue(store.get(star)==1&&!m.hasContents(),"Unblocked output returned once");
            h.assertTrue(l.getRecipeManager().byKey(ResourceLocation.parse("ae2ts:progression/assembly_crafting_unit")).isEmpty(),"Screenshot item recipe removed");
            h.succeed();
        });
    }
    @GameTest(template="empty",batch="progression_hyper_card",timeoutTicks=180)
    public static void hyperCardFactoryExactInputsTimeAndBlockedOutput(GameTestHelper h){
        var l=h.getLevel();var pos=h.absolutePos(new BlockPos(7,3,7));var facing=Direction.NORTH;
        for(var c:org.ae2ts.ae2ts.factory.FactoryStructure.cells())l.setBlock(c.at(pos,facing),c.block().defaultBlockState(),2);
        var m=(org.ae2ts.ae2ts.factory.FactoryBlockEntity)l.getBlockEntity(pos);
        l.setBlock(m.provider().getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        h.runAtTickTime(60,()->{
            m.invalidate();h.assertTrue(m.online(),"Actual formed factory online");
            var r=(org.ae2ts.ae2ts.factory.FactoryRecipe)l.getRecipeManager().byKey(ResourceLocation.parse("ae2ts:progression/e05")).orElseThrow().value();
            var star=AEItemKey.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2ts:hyperspacetime_acceleration_card")));var first=r.inputs().getFirst();
            long fee=r.inputs().stream().filter(v->v.what()==TimeKey.INSTANCE).mapToLong(GenericStack::amount).sum();
            h.assertTrue(r.outputs().getFirst().amount()==4&&r.ticks()==640&&r.aeEnergy()==5242880&&fee==2048000L,"New factory recipe parameters loaded");
            h.assertTrue(l.getRecipeManager().getAllRecipesFor(BatchRegistration.TYPE.get()).stream().noneMatch(v->v.value().result().is(star.getItem())),"No earlier batch recipe produces the card");
            for(String id:List.of("a04","a05","a07","a10","a11","e17","e18")){
                var early=recipe(h,id);var speed=new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:speed_card")));
                h.assertTrue(early.inputs().stream().anyMatch(v->v.ingredient().test(speed))&&early.inputs().stream().noneMatch(v->v.ingredient().test(star.toStack(1))),"Earlier recipe uses AE2 card: "+id);
            }
            var store=new KeyCounter();for(var in:r.inputs())if(in.what()!=TimeKey.INSTANCE)store.add(in.what(),in.amount());
            var time=new org.ae2ts.ae2ts.storage.TimeStorageCellInventory(new ItemStack(ModItem.TIME_STORAGE_CELL_1M.get()),null);
            time.insert(TimeKey.INSTANCE,fee,Actionable.MODULATE,IActionSource.empty());
            var grid=m.provider().getMainNode().getGrid();grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(time));
            var reject=new boolean[]{true};
            grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Finite hyper card recipe stock");}
                public long extract(AEKey k,long n,Actionable a,IActionSource source){long got=Math.min(n,store.get(k));if(a==Actionable.MODULATE)store.remove(k,got);return got;}
                public long insert(AEKey k,long n,Actionable a,IActionSource source){if(k.equals(star)&&reject[0])return 0;if(a==Actionable.MODULATE)store.add(k,n);return n;}
                public void getAvailableStacks(KeyCounter out){out.addAll(store);}
            }));
            store.remove(first.what(),1);h.assertTrue(!handOff(l,r.inputs(),r.outputs(),store,(pattern,inputs)->m.acceptOrder(m.provider(),pattern,inputs)),"Missing material cannot submit order");m.tick();
            h.assertTrue(!m.hasContents()&&time.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,IActionSource.empty())==fee,"Missing one crystal spends neither other items nor time");
            store.add(first.what(),1);h.assertTrue(handOff(l,r.inputs(),r.outputs(),store,(pattern,inputs)->m.acceptOrder(m.provider(),pattern,inputs)),"Real order hands over exact materials");m.tick();
            h.assertTrue(m.ticksLeft()==r.ticks()&&time.amountMilliBuckets().signum()==0,"Exact one-operation materials and real time reserved");
            for(var in:r.inputs())if(in.what()!=TimeKey.INSTANCE)h.assertTrue(store.get(in.what())==0,"Exact hyper card input "+in.what());
            var save=m.saveWithoutMetadata(l.registryAccess());m.loadWithComponents(save,l.registryAccess());m.invalidate();
            for(int i=0;i<r.ticks()+2;i++)m.tick();
            h.assertTrue(m.pendingReturns().get(star)==4&&store.get(star)==0,"Blocked network retains four paid hyper cards across reload");
            reject[0]=false;m.tick();m.tick();h.assertTrue(store.get(star)==4&&!m.hasContents(),"Unblocked output returned once");
            h.assertTrue(l.getRecipeManager().byKey(ResourceLocation.parse("ae2ts:progression/assembly_crafting_unit")).isEmpty(),"Screenshot item recipe removed");
            h.succeed();
        });
    }
    @GameTest(template="empty",batch="progression_100k",timeoutTicks=100)
    public static void assemblyHundredThousandExactCostAndOldSave(GameTestHelper h){
        var l=h.getLevel();var pos=h.absolutePos(new BlockPos(2,3,2));
        l.setBlock(pos,SpacetimeAssemblyRegistration.BLOCK.get().defaultBlockState(),3);
        var m=(SpacetimeAssemblyBlockEntity)l.getBlockEntity(pos);var r=recipe(h,"f02");
        h.assertTrue(r.machine().equals("assembly"),"Dome moves to assembly");
        var ops=l.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        h.assertTrue(BatchRecipe.CODEC.codec().parse(ops,BatchRecipe.CODEC.codec().encodeStart(ops,r).getOrThrow()).getOrThrow().inputs().stream().map(BatchRecipe.Input::count).toList().equals(r.inputs().stream().map(BatchRecipe.Input::count).toList()),"Adjusted recipe costs survive codec");
        int[] slots=java.util.stream.IntStream.range(0,9).toArray();fill(m.inventory(),slots,r);
        m.inventory().getStackInSlot(0).shrink(1);
        h.assertTrue(BatchWork.allocation(r,m.inventory(),slots)==null,"One missing item never satisfies adjusted dome recipe");
        m.inventory().getStackInSlot(0).grow(1);
        var saved=m.saveWithoutMetadata(l.registryAccess());m.loadWithComponents(saved,l.registryAccess());
        h.assertTrue(m.inventory().getStackInSlot(0).getCount()==r.inputs().getFirst().count()&&m.automation().getSlotLimit(0)==100000,"Adjusted recipe persists and existing capacity remains");
        var paid=saved.copy();paid.getCompound("BatchWork").putLong("TimeCredit",r.time());m.loadWithComponents(paid,l.registryAccess());charge(m);
        // The original energy/time transaction is exercised, including a persisted already-paid credit.
        l.setBlock(pos.east(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        h.runAfterDelay(30,()->{
            for(int i=0;i<r.ticks()+2;i++)SpacetimeAssemblyBlockEntity.tick(l,pos,m.getBlockState(),m);
            h.assertTrue(m.inventory().getStackInSlot(9).is(org.ae2ts.ae2ts.block.DomeAssemblyUnitRegistration.ITEM.get())&&m.inventory().getStackInSlot(9).getCount()==1,"Exactly one dome from 100k resource rows");
            for(int i=0;i<r.inputs().size();i++)h.assertTrue(m.inventory().getStackInSlot(i).isEmpty(),"Exact 100k consumption row "+i);
            h.succeed();
        });
    }
    @GameTest(template="empty",batch="progression_lux",timeoutTicks=100)
    public static void realLensExposureCreatesFirstLuxAndOrdinaryLightDoesNot(GameTestHelper h){
        var l=h.getLevel();var lens=h.absolutePos(new BlockPos(3,270,3));
        for(int y=lens.getY();y<l.getMaxBuildHeight();y++)l.setBlock(new BlockPos(lens.getX(),y,lens.getZ()),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),2);
        l.setDayTime(1000);
        l.setWeatherParameters(6000,0,false,false);
        var support=org.ae2ts.ae2ts.block.ShimmeringSupportRegistration.BLOCK.get();
        l.setBlock(lens.east(),support.defaultBlockState(),3);l.setBlock(lens.west(),support.defaultBlockState(),3);
        l.setBlock(lens,org.ae2ts.ae2ts.lens.LensRegistration.LENS.get().defaultBlockState(),3);
        var target=lens.below(2);var ordinary=lens.offset(4,-2,0);
        l.setBlock(target,AEBlocks.FLAWLESS_BUDDING_QUARTZ.block().defaultBlockState(),3);
        l.setBlock(ordinary,AEBlocks.FLAWLESS_BUDDING_QUARTZ.block().defaultBlockState(),3);
        var be=(org.ae2ts.ae2ts.lens.LensBlockEntity)l.getBlockEntity(lens);
        h.runAtTickTime(5,()->{long start=(l.getGameTime()+4)/5*5;
        try{
            var seeds=org.ae2ts.ae2ts.lens.LuxSeedGrowth.get(l);
            for(String field:new String[]{"last","work","stages"}){
                var seedMap=org.ae2ts.ae2ts.lens.LuxSeedGrowth.class.getDeclaredField(field);seedMap.setAccessible(true);
                ((java.util.Map<?,?>)seedMap.get(seeds)).remove(target.asLong());
            }
            for(int i=0;i<20;i++){l.getServer().getWorldData().overworldData().setGameTime(start+i*5);org.ae2ts.ae2ts.lens.LensBlockEntity.tick(l,lens,l.getBlockState(lens),be);}
            h.assertTrue(l.getBlockState(target).is(AEBlocks.FLAWLESS_BUDDING_QUARTZ.block()),"19 intervals do not complete 5s exposure");
            var savedSeeds=new CompoundTag();org.ae2ts.ae2ts.lens.LuxSeedGrowth.get(l).save(savedSeeds,l.registryAccess());
            h.assertTrue(!savedSeeds.getList("Seeds",10).isEmpty(),"Partial illuminated seed progress saved");
            // Simulated dark/offline gap contributes no exposure; the next five ticks finish the paused work.
            l.getServer().getWorldData().overworldData().setGameTime(start+2400);org.ae2ts.ae2ts.lens.LensBlockEntity.tick(l,lens,l.getBlockState(lens),be);
            h.assertTrue(l.getBlockState(target).is(AEBlocks.FLAWLESS_BUDDING_QUARTZ.block()),"Offline gap never completes exposure");
            l.getServer().getWorldData().overworldData().setGameTime(start+2405);org.ae2ts.ae2ts.lens.LensBlockEntity.tick(l,lens,l.getBlockState(lens),be);
            h.assertTrue(l.getBlockState(target).is(org.ae2ts.ae2ts.motherrock.LuxMotherRockRegistration.SPARKLING.block().get()),"Actual lens endpoint produces first Lux mother rock");
            h.assertTrue(l.getBlockState(ordinary).is(AEBlocks.FLAWLESS_BUDDING_QUARTZ.block()),"Ordinary daylight does not bypass lenses");
        }catch(ReflectiveOperationException e){throw new RuntimeException(e);}finally{l.getServer().getWorldData().overworldData().setGameTime(start);}
        h.succeed();});
    }
    @GameTest(template="empty",batch="progression_conservation",timeoutTicks=100)
    public static void duplicateIngredientsComponentsAndLargeInventoryConserved(GameTestHelper h){
        var input=new BatchRecipe.Input(Ingredient.of(Items.IRON_INGOT),40);
        var r=new BatchRecipe("engraver",List.of(input,input),new ItemStack(Items.GOLD_INGOT),20,100,0);
        var inv=new net.neoforged.neoforge.items.ItemStackHandler(2);inv.setStackInSlot(0,new ItemStack(Items.IRON_INGOT,64));
        h.assertTrue(BatchWork.allocation(r,inv,new int[]{0,1})==null,"Duplicate rows cannot double-spend 64 as 80");
        inv.setStackInSlot(1,new ItemStack(Items.IRON_INGOT,16));var plan=BatchWork.allocation(r,inv,new int[]{0,1});
        h.assertTrue(plan!=null&&plan[0]==64&&plan[1]==16,"Split inputs use exact eighty total");
        inv.getStackInSlot(1).set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("modified"));
        h.assertTrue(BatchWork.allocation(r,inv,new int[]{0,1})==null,"Changed components cannot be consumed as default materials");
        var pos=h.absolutePos(new BlockPos(2,3,2));h.getLevel().setBlock(pos,SpacetimeAssemblyRegistration.BLOCK.get().defaultBlockState(),3);
        var m=(SpacetimeAssemblyBlockEntity)h.getLevel().getBlockEntity(pos);m.inventory().setStackInSlot(0,new ItemStack(Items.IRON_INGOT,65536));
        var tag=m.saveWithoutMetadata(h.getLevel().registryAccess());m.loadWithComponents(tag,h.getLevel().registryAccess());
        h.assertTrue(m.inventory().getStackInSlot(0).getCount()==65536&&m.inventory().extractItem(0,65536,false).getCount()==64
                &&m.inventory().getStackInSlot(0).getCount()==65472,"Large storage roundtrip, extraction never makes oversized carried stacks");h.succeed();
    }
    @GameTest(template="hollow_empty",batch="progression_billion",timeoutTicks=180)
    public static void dimensionBillionInputsRealTimeAndBlockedReturns(GameTestHelper h){
        var level=h.getLevel();var facing=Direction.NORTH;var pos=h.absolutePos(new BlockPos(56,3,56));
        for(var c:org.ae2ts.ae2ts.hollow.HollowStructure.cells())level.setBlock(c.at(pos,facing),c.block().defaultBlockState(),2);
        level.setBlock(pos,org.ae2ts.ae2ts.block.GeometricDeconstructionCubeRegistration.BLOCK.get().defaultBlockState().setValue(org.ae2ts.ae2ts.hollow.HollowBlock.FACING,facing),3);
        level.setBlock(pos.relative(facing.getCounterClockWise(),-1),org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration.BLOCK.get().defaultBlockState(),3);
        var machine=(org.ae2ts.ae2ts.hollow.HollowBlockEntity)level.getBlockEntity(pos);var provider=machine.provider(-1);
        level.setBlock(provider.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        h.runAtTickTime(80,()->{
            machine.invalidate();h.assertTrue(machine.online(),"Real complete dimension structure connected; formed="+machine.formed()+" node="+provider.getMainNode().isActive());
            var r=(org.ae2ts.ae2ts.hollow.HollowRecipe)level.getRecipeManager().byKey(ResourceLocation.parse("ae2ts:progression/d02")).orElseThrow().value();
            var store=new KeyCounter();var output=r.outputs().getFirst();long fee=r.inputs().stream().filter(v->v.what()==TimeKey.INSTANCE).mapToLong(GenericStack::amount).sum();
            for(var in:r.inputs())if(in.what()!=TimeKey.INSTANCE)store.add(in.what(),in.amount());
            var cell=new org.ae2ts.ae2ts.storage.TimeStorageCellInventory(new ItemStack(ModItem.TIME_STORAGE_CELL_16M.get()),null);
            cell.insert(TimeKey.INSTANCE,fee-1,Actionable.MODULATE,IActionSource.empty());
            var grid=provider.getMainNode().getGrid();grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(cell));
            var reject=new boolean[]{true};grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Finite billion materials");}
                public long extract(AEKey k,long n,Actionable a,IActionSource source){long got=Math.min(n,store.get(k));if(a==Actionable.MODULATE)store.remove(k,got);return got;}
                public long insert(AEKey k,long n,Actionable a,IActionSource source){if(reject[0]&&k.equals(output.what()))return 0;if(a==Actionable.MODULATE)store.add(k,n);return n;}
                public void getAvailableStacks(KeyCounter out){out.addAll(store);}
            }));
            h.assertTrue(handOff(level,r.inputs(),r.outputs(),store,(pattern,inputs)->machine.acceptOrder(provider,pattern,inputs)),"Real dimension order accepted");
            machine.tick();h.assertTrue(machine.ticksLeft()==0&&cell.amountMilliBuckets().longValueExact()==fee-1,"One missing mB prevents processing and consumes no time");
            cell.insert(TimeKey.INSTANCE,1,Actionable.MODULATE,IActionSource.empty());machine.tick();
            h.assertTrue(machine.ticksLeft()==r.ticks()&&cell.amountMilliBuckets().signum()==0,"Nested components reserved with exact time fee");
            for(var in:r.inputs())if(in.what()!=TimeKey.INSTANCE)h.assertTrue(store.get(in.what())==0,"Exact nested terminal input "+in.what());
            var tag=machine.saveWithoutMetadata(level.registryAccess());machine.loadWithComponents(tag,level.registryAccess());machine.invalidate();
            for(int i=0;i<r.ticks()+2;i++)machine.tick();
            h.assertTrue(machine.pendingReturns().get(output.what())==1&&store.get(output.what())==0,"Full network retains exactly one paid product across NBT");
            reject[0]=false;machine.tick();h.assertTrue(store.get(output.what())==1&&!machine.hasContents(),"Unblocked return once, no billion-scale duplication");h.succeed();
        });
    }
    static BatchRecipe recipe(GameTestHelper h,String id){return (BatchRecipe)h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("ae2ts:progression/"+id)).orElseThrow().value();}
    private static boolean handOff(net.minecraft.world.level.Level level,List<GenericStack> inputs,List<GenericStack> outputs,KeyCounter stock,java.util.function.BiPredicate<appeng.api.crafting.IPatternDetails,KeyCounter[]> accept) {
        var materials=inputs.stream().filter(s->s.what()!=TimeKey.INSTANCE).toList();
        for(var in:materials)if(stock.get(in.what())<in.amount())return false;
        var encoded=appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(materials,outputs);
        var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(encoded,level);
        var counters=new KeyCounter[materials.size()];
        for(int i=0;i<counters.length;i++){counters[i]=new KeyCounter();counters[i].add(materials.get(i).what(),materials.get(i).amount());}
        if(!accept.test(pattern,counters))return false;
        for(var in:materials)stock.remove(in.what(),in.amount());
        return true;
    }
    static void fill(net.neoforged.neoforge.items.ItemStackHandler inv,int[] slots,BatchRecipe r){
        for(int i=0;i<slots.length;i++)inv.setStackInSlot(slots[i],ItemStack.EMPTY);
        for(int i=0;i<r.inputs().size();i++){var in=r.inputs().get(i);inv.setStackInSlot(slots[i],in.ingredient().getItems()[0].copyWithCount(in.count()));}
    }
    static void charge(org.ae2ts.ae2ts.machine.TimeMachineStatus m){var tag=new CompoundTag();tag.putDouble("StoredEnergyFE",m.energyBuffer().getMaxEnergyStored());m.energyBuffer().load(tag);}
    @GameTest(template="empty",batch="progression_catalog",timeoutTicks=100)
    public static void allRecipesDecodeAndFiveFibersUseFourEach(GameTestHelper h){
        var rm=h.getLevel().getRecipeManager();var all=rm.getAllRecipesFor(BatchRegistration.TYPE.get());
        h.assertTrue(all.size()>=40,"Full counted recipe catalog loaded: "+all.size());
        for(var holder:all){var r=holder.value();h.assertTrue(r.inputs().size()<=switch(r.machine()){case "injector"->4;case "engraver"->6;default->9;},"Physical input count "+holder.id());
            var ops=h.getLevel().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
            var json=BatchRecipe.CODEC.codec().encodeStart(ops,r).getOrThrow();var decoded=BatchRecipe.CODEC.codec().parse(ops,json).getOrThrow();
            h.assertTrue(ItemStack.matches(decoded.result(),r.result())&&decoded.inputs().size()==r.inputs().size(),"Counted codec result "+holder.id());}
        for(int i=1;i<=5;i++){
            var r=recipe(h,"a02_"+i);int spatial=r.inputs().stream().filter(v->v.ingredient().test(new ItemStack(org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration.CRYSTAL.get()))).mapToInt(BatchRecipe.Input::count).sum();
            h.assertTrue(spatial==256&&r.result().getCount()==64,"Exactly four crystals per fiber variant "+i);
        }
        h.assertTrue(recipe(h,"a08").machine().equals("assembly"),"Slingshot stays third stage");
        for(var r:rm.getAllRecipesFor(org.ae2ts.ae2ts.hollow.HollowRegistration.TYPE.get()))
            h.assertTrue(r.value().inputs().stream().filter(v->v.what()!=TimeKey.INSTANCE).allMatch(v->v.amount()<=200_000_000),"Terminal direct inputs within raw-cost ceiling "+r.id());
        h.assertTrue(rm.getAllRecipesFor(org.ae2ts.ae2ts.factory.FactoryRegistration.TYPE.get()).size()==7,"Seven factory recipes including acceleration card and stellar pulse, particle output deferred");
        h.succeed();
    }
    @GameTest(template="empty",batch="progression_injector",timeoutTicks=100)
    public static void injectorMultiInputExactCostsSaveAndOutputBlocked(GameTestHelper h){
        var pos=h.absolutePos(new BlockPos(2,3,2));h.getLevel().setBlock(pos,TimeInjectorRegistration.BLOCK.get().defaultBlockState(),3);
        var m=(TimeInjectorBlockEntity)h.getLevel().getBlockEntity(pos);var r=recipe(h,"i06");int[] slots={0,6,7,8};fill(m.inventory(),slots,r);charge(m);
        m.inventory().setStackInSlot(1,new ItemStack(Items.STONE,64));
        TimeInjectorBlockEntity.tick(h.getLevel(),pos,m.getBlockState(),m);h.assertTrue(m.data.get(0)==0&&m.inventory().getStackInSlot(0).getCount()==r.inputs().getFirst().count(),"Blocked output spends no material/progress");
        m.inventory().setStackInSlot(1,ItemStack.EMPTY);
        for(int i=0;i<320;i++)TimeInjectorBlockEntity.tick(h.getLevel(),pos,m.getBlockState(),m);
        var saved=m.saveWithoutMetadata(h.getLevel().registryAccess());m.loadWithComponents(saved,h.getLevel().registryAccess());
        for(int i=0;i<320;i++)TimeInjectorBlockEntity.tick(h.getLevel(),pos,m.getBlockState(),m);
        h.assertTrue(m.inventory().getStackInSlot(1).is(TimeEngraverRegistration.ITEM.get())&&m.inventory().getStackInSlot(1).getCount()==1,"One engraver after exact 640 base ticks and reload");
        for(int s:slots)h.assertTrue(m.inventory().getStackInSlot(s).isEmpty(),"Every listed material consumed exactly once");
        h.succeed();
    }
    @GameTest(template="empty",batch="progression_engraver",timeoutTicks=100)
    public static void engraverSixInputsAndNoEnergyNoProgress(GameTestHelper h){
        var pos=h.absolutePos(new BlockPos(2,3,2));h.getLevel().setBlock(pos,TimeEngraverRegistration.BLOCK.get().defaultBlockState(),3);
        var m=(TimeEngraverBlockEntity)h.getLevel().getBlockEntity(pos);var r=recipe(h,"e21");int[] slots=java.util.stream.IntStream.range(0,6).map(TimeEngraverBlockEntity::inputSlot).toArray();fill(m.inventory(),slots,r);
        TimeEngraverBlockEntity.tick(h.getLevel(),pos,m.getBlockState(),m);h.assertTrue(m.data.get(0)==0,"No energy no progression");charge(m);
        for(int i=0;i<1280;i++)TimeEngraverBlockEntity.tick(h.getLevel(),pos,m.getBlockState(),m);
        h.assertTrue(m.inventory().getStackInSlot(1).is(SpacetimeAssemblyRegistration.ITEM.get()),"Six materials jointly produce assembly unit");
        for(int s:slots)h.assertTrue(m.inventory().getStackInSlot(s).isEmpty(),"Six costs exact");h.succeed();
    }
    @GameTest(template="empty",batch="progression_assembly",timeoutTicks=180)
    public static void actualAssemblyTimeFeeMissingCrystalAndPersistence(GameTestHelper h){
        var pos=h.absolutePos(new BlockPos(2,3,2));h.getLevel().setBlock(pos,SpacetimeAssemblyRegistration.BLOCK.get().defaultBlockState(),3);
        h.getLevel().setBlock(pos.east(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var m=(SpacetimeAssemblyBlockEntity)h.getLevel().getBlockEntity(pos);var r=recipe(h,"a02_1");int[] slots=java.util.stream.IntStream.range(0,9).toArray();
        h.runAtTickTime(60,()->{
            var cellStack=new ItemStack(ModItem.TIME_STORAGE_CELL_1K.get());
            var cell=new org.ae2ts.ae2ts.storage.TimeStorageCellInventory(cellStack,null);
            cell.insert(TimeKey.INSTANCE,r.time()-1,Actionable.MODULATE,IActionSource.empty());
            m.mainNode().getGrid().getStorageService().addGlobalStorageProvider(mounts->mounts.mount(cell));
            var stock=new KeyCounter();
            m.mainNode().getGrid().getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Finite progression time");}
                public long extract(AEKey k,long n,Actionable a,IActionSource source){long got=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,got);return got;}
                public long insert(AEKey k,long n,Actionable a,IActionSource source){if(a==Actionable.MODULATE)stock.add(k,n);return n;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
            }));
            fill(m.inventory(),slots,r);charge(m);m.inventory().getStackInSlot(1).shrink(1);
            for(int i=0;i<100;i++)SpacetimeAssemblyBlockEntity.tick(h.getLevel(),pos,m.getBlockState(),m);
            h.assertTrue(m.inventory().getStackInSlot(9).isEmpty()&&cell.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,IActionSource.empty())==r.time()-1,"Missing one spatial crystal never charges time");
            m.inventory().getStackInSlot(1).grow(1);
            for(int i=0;i<100;i++)SpacetimeAssemblyBlockEntity.tick(h.getLevel(),pos,m.getBlockState(),m);
            h.assertTrue(m.inventory().getStackInSlot(9).isEmpty()&&cell.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,IActionSource.empty())==r.time()-1,"Missing one mB pauses before completion");
            var saved=m.saveWithoutMetadata(h.getLevel().registryAccess());m.loadWithComponents(saved,h.getLevel().registryAccess());cell.insert(TimeKey.INSTANCE,1,Actionable.MODULATE,IActionSource.empty());
            SpacetimeAssemblyBlockEntity.tick(h.getLevel(),pos,m.getBlockState(),m);
            h.assertTrue(m.inventory().getStackInSlot(9).getCount()==64&&cell.amountMilliBuckets().signum()==0,"Exact 256 crystals -> 64 fibers and exact time fee, survives reload; out="+m.inventory().getStackInSlot(9)+" time="+cell.amountMilliBuckets()+" p="+m.data.get(7)+" d="+m.data.get(8)+" node="+m.mainNode().isActive()+" input="+m.inventory().getStackInSlot(1));
            h.succeed();
        });
    }
}
