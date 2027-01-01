package org.ae2ts.ae2ts;

import java.util.*;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.me.helpers.MachineSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.hollow.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.port.*;
import org.ae2ts.ae2ts.provider.*;
import net.minecraft.nbt.*;
import org.ae2ts.ae2ts.machine.*;
import org.ae2ts.ae2ts.machine.MegastructureStatusNetwork.*;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class MolecularUnweavingGameTests {
    private static final ResourceLocation FIRST = ResourceLocation.parse("fixture:unweave_first");
    private static final ResourceLocation SECOND = ResourceLocation.parse("fixture:unweave_second");
    private static final ResourceLocation TARGET = ResourceLocation.parse("minecraft:barrier");

    private static RecipeHolder<BatchRecipe> route(ResourceLocation id, Item material, int count) {
        return new RecipeHolder<>(id, new BatchRecipe("assembly",
                List.of(new BatchRecipe.Input(Ingredient.of(material), count)), new ItemStack(Items.BARRIER, 4), 80, 10240, 0));
    }

    @GameTest(template="empty",batch="unweave_catalog")
    public static void exactRecipeGroupsAndDataReload(GameTestHelper h) {
        var level = h.getLevel();
        var manager = level.getRecipeManager();
        var original = new ArrayList<>(manager.getRecipes());
        try {
            var boards = MolecularRecipe.forItem(level, Items.OAK_PLANKS);
            h.assertTrue(boards.stream().anyMatch(r -> r.required()==4 && r.materials().size()==1
                    && r.materials().getFirst().amount()==1), "Only one log from four planks, even with a tag");
            var diamond = MolecularRecipe.forItem(level, Items.DIAMOND_BLOCK);
            h.assertTrue(diamond.stream().anyMatch(r -> r.required()==1 && r.materials().equals(
                    List.of(new GenericStack(AEItemKey.of(Items.DIAMOND),9)))), "Repeated crafting slots condensed");
            var transforms = MolecularRecipe.forItem(level, ModItem.TIME_INFUSED_CIRCUIT.get());
            h.assertTrue(transforms.stream().anyMatch(r -> r.materials().equals(
                    List.of(new GenericStack(AEItemKey.of(ModItem.FIXED_TIME_CIRCUIT.get()),1)))), "Time display transformation");
            var cube = MolecularRecipe.forItem(level, Ae2ts.LASER_EMITTER_ITEM.get());
            h.assertTrue(cube.stream().anyMatch(r -> r.required()==2 && r.materials().size()==6
                    && r.materials().contains(new GenericStack(AEItemKey.of(ModItem.TIME_PROCESSOR.get()),8))), "Counted batch inverse");
            h.assertTrue(MolecularRecipe.forItem(level, Items.CAKE).stream().noneMatch(r -> r.id().toString().equals("minecraft:cake")),
                    "No filled buckets recreated from a recipe returning empty buckets");
            var custom = new ArrayList<>(original);
            custom.add(route(FIRST, Items.IRON_INGOT, 5));
            manager.replaceRecipes(custom);
            h.assertTrue(MolecularRecipe.forItem(level, Items.BARRIER).size()==1,"Datapack addition");
            custom.set(custom.size()-1,route(FIRST, Items.COPPER_INGOT, 7));
            manager.replaceRecipes(custom);
            h.assertTrue(MolecularRecipe.forItem(level, Items.BARRIER).getFirst().materials().equals(
                    List.of(new GenericStack(AEItemKey.of(Items.COPPER_INGOT),7))),"Same ID changed on reload");
        } finally {
            manager.replaceRecipes(original);
        }
        h.assertTrue(MolecularRecipe.forItem(level, Items.BARRIER).isEmpty(),"Reload invalidated deleted recipe");
        h.succeed();
    }

    private static MolecularRecipe path(GameTestHelper h, String target, String recipe) {
        var key = MolecularResources.key(ResourceLocation.parse(target));
        return MolecularResources.recipes(h.getLevel(),key).stream().filter(r -> r.id().toString().equals(recipe))
                .findFirst().orElseThrow(() -> new AssertionError("Missing inverse " + target + " via " + recipe));
    }

    @GameTest(template="empty",batch="unweave_machine_catalog")
    public static void serverMachineBatches(GameTestHelper h) {
        var level = h.getLevel();
        var mods = net.neoforged.fml.ModList.get();
        var gold = path(h,"ae2:printed_logic_processor","ae2:inscriber/logic_processor_print");
        h.assertTrue(gold.materials().equals(List.of(new GenericStack(AEItemKey.of(Items.GOLD_INGOT),1))),
                "Resolve live gold tag, never return placeholder or non-consuming press");
        var cell = path(h, "ae2:item_storage_cell_1k", "ae2:cell_upgrade/item_storage_cell_1k");
        h.assertTrue(cell.required()==1 && cell.materials().size()==2
                && cell.materials().stream().allMatch(s->s.amount()==1),"AE2 disassembly uses the cell and its parts");
        if (mods.isLoaded("mekanism")) {
            var acid = path(h, "ae2ts:chemical/mekanism/hydrogen_chloride", "mekanism:chemical_infusing/hydrogen_chloride");
            h.assertTrue(acid.required()==1 && acid.materials().size()==2
                    && acid.materials().get(0).what().getId().getPath().equals("hydrogen")
                    && acid.materials().get(1).what().getId().getPath().equals("chlorine")
                    && acid.materials().stream().allMatch(s->s.amount()==1), "Exact chemical infusing inverse");
            var brine = path(h, "ae2ts:fluid/mekanism/brine", "mekanism:evaporating/brine");
            h.assertTrue(brine.required()==1 && brine.materials().equals(List.of(
                    new GenericStack(AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),10))),"Source water once");
            var crystal = path(h,"mekanism:crystal_iron","mekanism:processing/iron/crystal/from_slurry");
            h.assertTrue(crystal.materials().size()==1 && crystal.materials().getFirst().amount()==200
                    && crystal.materials().getFirst().what().getId().getPath().equals("clean_iron"),"Item to chemical");
            var gilded = path(h,"minecraft:gilded_blackstone","mekanism:metallurgic_infusing/blackstone_to_gilded_blackstone");
            h.assertTrue(gilded.materials().size()==2 && gilded.materials().getLast().amount()==100,
                    "Fixed infusion cost and item both refunded");
            var shard = MolecularResources.key(ResourceLocation.parse("mekanism:shard_copper"));
            h.assertTrue(MolecularResources.recipes(level,shard).stream().noneMatch(r ->
                    r.id().toString().equals("mekanism:processing/copper/shard/from_raw_ore")),"No invented per-tick gas");
        }
        if (mods.isLoaded("create")) {
            var brass = path(h,"create:brass_ingot","create:mixing/brass_ingot");
            h.assertTrue(brass.required()==2 && brass.materials().size()==2
                    && brass.materials().stream().allMatch(s->s.amount()==1),"Full brass batch");
            var wax = path(h,"minecraft:copper_block","create:deploying/copper_block_from_removing_wax");
            h.assertTrue(wax.materials().equals(List.of(new GenericStack(AEItemKey.of(Items.WAXED_COPPER_BLOCK),1))),
                    "No axe returned");
            var tea = path(h,"create:builders_tea","create:filling/builders_tea");
            h.assertTrue(tea.materials().size()==2 && tea.materials().getLast().what() instanceof AEFluidKey
                    && tea.materials().getLast().amount()==250,"Filling returns bottle and fluid");
            h.assertTrue(MolecularRecipe.forItem(level,Items.BLACK_DYE).stream().noneMatch(r ->
                    r.id().toString().equals("create:milling/charcoal")),"Reject chance byproducts");
        }
        if (mods.isLoaded("mysticalagriculture")) {
            var seeds = path(h,"mysticalagriculture:iron_seeds","mysticalagriculture:seed/infusion/iron");
            h.assertTrue(seeds.materials().size()==3 && seeds.materials().stream().mapToLong(GenericStack::amount).sum()==9,
                    "Crop recipe returns the seed base, four materials and four essences");
        }
        if (mods.isLoaded("neoecoae")) {
            var cooler = path(h,"neoecoae:phase_change_air_cooler","neoecoae:phase_change_air_cooler");
            h.assertTrue(cooler.materials().size()==6 && cooler.materials().getLast().amount()==1000
                    && cooler.materials().getLast().what() instanceof AEFluidKey,"Workstation item and fluid counts");
        }
        var manager = level.getRecipeManager();
        var original = new ArrayList<>(manager.getRecipes());
        try {
            var modified = new ArrayList<>(original);
            var water = new GenericStack(AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),750);
            var iron = new GenericStack(AEItemKey.of(Items.IRON_INGOT),3);
            var product = new GenericStack(AEItemKey.of(Items.BARRIER),128);
            modified.add(new RecipeHolder<>(FIRST,new HollowRecipe(List.of(water,iron,iron),List.of(product),1,1)));
            modified.add(new RecipeHolder<>(SECOND,new HollowRecipe(List.of(iron),List.of(product,water),1,1)));
            manager.replaceRecipes(modified);
            h.assertTrue(MolecularRecipe.forItem(level,Items.BARRIER).equals(List.of(new MolecularRecipe(FIRST,128,
                    List.of(water,new GenericStack(iron.what(),6))))),"Counted mixed inverse excludes multi-output recipe");
        } finally {
            manager.replaceRecipes(original);
        }
        h.succeed();
    }

    @GameTest(template="empty",batch="unweave_paths")
    public static void portPathsAreReadOnlyAndPersistByItem(GameTestHelper h) {
        var level=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,2,2));
        level.setBlock(pos,UnificationSquareControllerRegistration.BLOCK.get().defaultBlockState(),3);
        level.setBlock(pos.east(),Ae2ts.TIME_INPUT_PORT.get().defaultBlockState(),3);
        var host=(UnificationControllerEntity)level.getBlockEntity(pos);
        var input=(TimePortEntity)level.getBlockEntity(pos.east());
        var state=host.unweaver();
        var items=List.of(Items.IRON_INGOT,Items.GOLD_INGOT,Items.COPPER_INGOT,Items.DIAMOND,Items.EMERALD,
                Items.REDSTONE,Items.LAPIS_LAZULI,Items.COAL);
        var iron=ResourceLocation.parse("minecraft:iron_ingot");
        var ironPaths=state.recipes(iron);
        h.assertTrue(ironPaths.size()>1 && !state.choose(iron,ironPaths.getFirst().id()),"Cannot choose a forged item");
        for (int i=0; i<items.size(); i++) input.items(Direction.UP).insertItem(i,new ItemStack(items.get(i),8),false);
        var last=MolecularPaths.Query.directory(Integer.MAX_VALUE,-1);
        h.assertTrue(MolecularPaths.snapshot(host,last) instanceof MolecularPaths.Directory d && d.pending().total()==items.size()
                && d.pending().page()==1 && d.pending().entries().size()==3 && d.chosen().page()==0,
                "Independent directory pages and clamped bounds");
        h.assertTrue(MolecularPaths.snapshot(host,MolecularPaths.Query.recipe(iron,Integer.MAX_VALUE)) instanceof MolecularPaths.Detail d
                && d.index()==ironPaths.size()-1 && !d.chosen(), "Recipe page clamped");
        h.assertTrue(state.choose(iron,ironPaths.getLast().id()) && state.count()==0 && state.target()==null
                && input.machineItems().getStackInSlot(0).getCount()==8,"Preselect without pulling or changing the work target");
        input.machineItems().extractItem(0,8,false);
        var saved=host.saveWithoutMetadata(level.registryAccess());
        host.loadWithComponents(saved,level.registryAccess());
        h.assertTrue(MolecularPaths.snapshot(host,MolecularPaths.Query.recipe(iron,-1)) instanceof MolecularPaths.Detail d
                && d.chosen() && d.recipe().equals(ironPaths.getLast()) && state.choose(iron,ironPaths.getFirst().id()),
                "Can change historical selection without new input");
        saved=host.saveWithoutMetadata(level.registryAccess());
        saved.getCompound("MolecularUnweaving").remove("PathItems");
        host.loadWithComponents(saved,level.registryAccess());
        h.assertTrue(state.pathItems().contains(iron) && state.selected(iron,ironPaths).equals(ironPaths.getFirst()),
                "Load the previous version's stored choices");
        h.succeed();
    }

    private static UnificationControllerEntity build(GameTestHelper h) {
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(56,16,56));
        for (int x=(origin.getX()-34)>>4;x<=(origin.getX()+34)>>4;x++)
            for (int z=(origin.getZ()-34)>>4;z<=(origin.getZ()+34)>>4;z++) level.getChunk(x,z);
        for(var c:UnificationStructure.cells()) level.setBlock(origin.offset(c.pos()),c.block().defaultBlockState(),3);
        level.setBlock(origin.east(),Ae2ts.TIME_INPUT_PORT.get().defaultBlockState(),3);
        level.setBlock(origin.west(),Ae2ts.TIME_OUTPUT_PORT.get().defaultBlockState(),3);
        return (UnificationControllerEntity)level.getBlockEntity(origin);
    }

    @GameTest(template="hollow_empty",batch="unweave_ripper",timeoutTicks=300)
    public static void formedRipperOwnedReturnAndChoice(GameTestHelper h) {
        var level=h.getLevel();
        var host=build(h);
        var origin=host.getBlockPos();
        level.setBlock(origin.north(),ConjugatePatternProviderRegistration.BLOCK.get().defaultBlockState(),3);
        // The controller now joins all six sides. A provider's push face still isolates its own network.
        level.setBlock(origin.south(),ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get().defaultBlockState()
                .setValue(appeng.block.crafting.PatternProviderBlock.PUSH_DIRECTION, appeng.block.crafting.PushDirection.NORTH),3);
        var provider=host.provider(Direction.NORTH);
        level.setBlock(provider.getBlockPos().above(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        level.setBlock(origin.south().above(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        h.runAtTickTime(60,()->{
            var manager=level.getRecipeManager();
            var original=new ArrayList<>(manager.getRecipes());
            var recipes=new ArrayList<>(original);
            recipes.add(route(FIRST,Items.IRON_INGOT,5));
            recipes.add(route(SECOND,Items.GOLD_INGOT,3));
            var player=GameTestPlayers.create(h);
            try {
                manager.replaceRecipes(recipes);
                var grid=provider.getMainNode().getGrid();
                h.assertTrue(host.unweaver().online() && UnificationStructure.owner(provider)==host
                        && UnificationStructure.owner(host.provider(Direction.SOUTH))==host,"Powered 14,936-block ripper with two inlets");
                var logic=provider.getLogic();
                var inv=logic.getReturnInv();
                var state=host.unweaver();
                var stock=new KeyCounter();
                var entropy=AEItemKey.of(ModItem.ENTROPY.get());
                var gold=AEItemKey.of(Items.GOLD_INGOT);
                boolean[] shortPay={false};
                grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                    public Component getDescription(){return Component.literal("Unweaving stock");}
                    public long extract(AEKey k,long n,Actionable a,IActionSource s){
                        long got=Math.min(n,stock.get(k));
                        if(a==Actionable.MODULATE){
                            if(shortPay[0])got=Math.min(7,got);
                            stock.remove(k,got);
                        }
                        return got;
                    }
                    public long insert(AEKey k,long n,Actionable a,IActionSource s){
                        if(a==Actionable.MODULATE)stock.add(k,n);
                        return n;
                    }
                    public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
                }));
                Runnable flush=()->inv.injectIntoNetwork(grid.getStorageService().getInventory(),new MachineSource(provider),s->{});
                Runnable reload=()->host.loadWithComponents(host.saveWithoutMetadata(level.registryAccess()),level.registryAccess());
                player.setPos(origin.getCenter());
                var handler=level.getCapability(Capabilities.ItemHandler.BLOCK,origin,Direction.NORTH);
                var inlet=level.getCapability(Capabilities.ItemHandler.BLOCK,provider.getBlockPos(),Direction.NORTH);
                h.assertTrue(handler!=null && inlet!=null,"Both automation entry points");
                var named=new ItemStack(Items.BARRIER,3);
                named.set(DataComponents.CUSTOM_NAME,Component.literal("NBT test"));
                h.assertTrue(handler.insertItem(0,named,true).isEmpty() && !state.busy(),"Simulated insertion side-effect free");
                h.assertTrue(handler.insertItem(0,named,false).isEmpty() && state.count()==3,"Controller automation deposit");
                var other=level.getCapability(Capabilities.ItemHandler.BLOCK,origin.south(),Direction.UP);
                h.assertTrue(other!=null && other.insertItem(0,named,false).getCount()==3,"No mixing between providers");
                h.assertFalse(state.withdraw(player,TARGET,java.util.UUID.randomUUID()),"Stale withdrawal rejected");
                h.assertTrue(state.withdraw(player,TARGET,state.task().id()) && player.getInventory().contains(named),"Withdrawal preserves custom name");
                h.assertTrue(handler.insertItem(0,named,false).isEmpty(),"Named stack accepted");
                player.getInventory().setItem(1,entropy.toStack(64));
                stock.add(entropy,255);
                host.tick();
                var view=MegastructureStatusNetwork.snapshot(host,0);
                h.assertTrue(view.reverse().rows().getFirst().selection()==null && view.rows().isEmpty() && view.reverse().rows().getFirst().count()==3
                        && view.reverse().paths()==null && view.totalTasks()==1, "Work page contains no path list");
                var expectedInput=List.of(new GenericStack(AEItemKey.of(Items.BARRIER),4));
                var dirQuery=MolecularPaths.Query.directory(0,0);
                var recipeQuery=MolecularPaths.Query.recipe(TARGET,1);
                var directory=MegastructureStatusNetwork.snapshot(host,0,dirQuery);
                var recipe=MegastructureStatusNetwork.snapshot(host,0,recipeQuery);
                h.assertTrue(directory.reverse().paths() instanceof MolecularPaths.Directory d
                        && d.pending().total()==1 && d.chosen().total()==0
                        && d.pending().entries().getFirst().equals(new MolecularPaths.Entry(TARGET,2,null,0)), "Both recipes grouped under one pending item");
                h.assertTrue(recipe.reverse().paths() instanceof MolecularPaths.Detail d && !d.chosen() && !d.locked()
                        && d.index()==1 && d.total()==2 && d.item().equals(TARGET)
                        && d.type().equals(ResourceLocation.parse("ae2ts:batch_assembly"))
                        && d.recipe().equals(new MolecularRecipe(SECOND,4,List.of(new GenericStack(gold,3)))),
                        "Recipe detail has exact input and output and no Entropy ingredient");
                var buf=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),level.registryAccess());
                var choice=new Control(level.dimension().location(),origin,Action.CHOOSE,TARGET,SECOND);
                try {
                    for (var v:List.of(view,directory,recipe)) {
                        var packet=new Update(level.dimension().location(),origin,false,v);
                        Update.CODEC.encode(buf,packet);
                        h.assertTrue(Update.CODEC.decode(buf).equals(packet),"Work, directory and recipe update codecs");
                    }
                    for (var q:List.of(dirQuery,recipeQuery)) {
                        var request=new Request(level.dimension().location(),origin,0,q);
                        Request.CODEC.encode(buf,request);
                        h.assertTrue(Request.CODEC.decode(buf).equals(request),"Path navigation request codec");
                    }
                    Control.CODEC.encode(buf,choice);
                    h.assertTrue(Control.CODEC.decode(buf).equals(choice),"Choice codec");
                } finally {buf.release();}
                h.assertFalse(state.choose(TARGET,ResourceLocation.parse("fixture:wrong")),"Forged ID rejected");
                h.assertTrue(inlet.insertItem(0,new ItemStack(Items.BARRIER),false).isEmpty(),"Stack across NBT variants");
                host.tick();
                h.assertTrue(state.count()==4 && stock.get(entropy)==255 && !state.missingEntropy(),"Ambiguity waits before charging");
                player.setPos(origin.getCenter().add(10,0,0));
                MegastructureStatusNetwork.control(player,choice);
                h.assertTrue(state.selected()==null,"Remote choice rejected");
                player.setPos(origin.getCenter());
                MegastructureStatusNetwork.control(player,choice);
                h.assertTrue(MolecularPaths.snapshot(host,dirQuery) instanceof MolecularPaths.Directory d
                        && d.pending().total()==0 && d.chosen().total()==1
                        && d.chosen().entries().getFirst().preview().equals(new GenericStack(gold,3)), "Moved to selected with preview");
                h.assertTrue(MolecularPaths.snapshot(host,MolecularPaths.Query.recipe(TARGET,-1)) instanceof MolecularPaths.Detail d
                        && d.chosen() && d.index()==1, "Opens on the saved path");
                host.tick();
                host.tick();
                h.assertTrue(state.missingEntropy() && state.count()==4 && stock.get(entropy)==255 && inv.isEmpty()
                        && player.getInventory().getItem(1).getCount()==64,"255 is insufficient even with Entropy in the hotbar");
                stock.add(entropy,1);
                var part = UnificationStructure.rings().getLast().cells().getFirst();
                var at = origin.offset(part.pos());
                level.removeBlock(at,false);
                host.tick();
                h.assertTrue(!host.formed() && state.count()==4 && stock.get(entropy)==256 && inv.isEmpty()
                        && UnificationStructure.owner(provider)==null,"Partial orbit pauses processing before payment");
                level.setBlock(at,part.block().defaultBlockState(),3);
                h.assertTrue(host.formed() && UnificationStructure.owner(provider)==host,"Repaired orbit reclaims provider");
                shortPay[0]=true;
                host.tick();
                flush.run();
                h.assertTrue(state.count()==4 && stock.get(entropy)==256 && stock.get(gold)==0,"Refund short extraction");
                shortPay[0]=false;
                for(int i=0;i<inv.size();i++)inv.insert(i,AEItemKey.of(Items.COBBLESTONE),64,Actionable.MODULATE);
                host.tick();
                h.assertTrue(state.count()==0 && state.returning() && state.pendingReturns().get(gold)==3 && stock.get(entropy)==0,
                        "Exactly one batch in blocked return queue");
                reload.run();
                h.assertTrue(state.returning() && state.selected().id().equals(SECOND),"Choice and paid buffer survived NBT");
                flush.run();
                host.tick();
                h.assertTrue(!state.busy() && stock.get(gold)==0 && !inv.isEmpty(),"Output routed into provider first");
                flush.run();
                h.assertTrue(stock.get(gold)==3,"No duplicates");
                stock.add(entropy,512);
                h.assertTrue(inlet.insertItem(0,named,false).isEmpty(),"Later intake");
                host.tick();
                h.assertTrue(state.count()==3 && stock.get(entropy)==512,"Partial batch waits");
                inlet.insertItem(0,new ItemStack(Items.BARRIER),false);
                host.tick();
                flush.run();
                h.assertTrue(stock.get(gold)==6 && stock.get(entropy)==256,"Remembered without another click");
                var manualFee=PatternDetailsHelper.encodeProcessingPattern(List.of(expectedInput.getFirst(),new GenericStack(entropy,256)),
                        List.of(new GenericStack(gold,3)));
                h.assertFalse(state.supports(PatternDetailsHelper.decodePattern(manualFee,level)),"Do not accept a manual Entropy fee");
                var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.BARRIER),4)),
                        List.of(new GenericStack(gold,3)));
                logic.getPatternInv().setItemDirect(0,encoded);
                logic.updatePatterns();
                var pattern=PatternDetailsHelper.decodePattern(encoded,level);
                var sent=new KeyCounter();
                sent.add(AEItemKey.of(Items.BARRIER),4);
                h.assertTrue(logic.pushPattern(pattern,new KeyCounter[]{sent}) && sent.isEmpty(),"ME reverse order accepted once");
                stock.remove(entropy,256);
                host.tick();
                h.assertTrue(state.missingEntropy() && state.count()==4 && inv.isEmpty() && stock.get(gold)==6,
                        "CPU order waits for network Entropy without producing anything");
                stock.add(entropy,256);
                reload.run();
                h.assertTrue(state.ordered() && !state.invalidOrder() && !state.withdraw(player,TARGET),"Valid saved CPU batch is locked");
                h.assertTrue(MolecularPaths.snapshot(host,recipeQuery) instanceof MolecularPaths.Detail d
                        && d.locked() && !state.choose(TARGET,FIRST),"No path changes on active CPU orders");
                var changed=new ArrayList<>(recipes);
                changed.set(changed.size()-1,route(SECOND,Items.IRON_INGOT,2));
                manager.replaceRecipes(changed);
                host.tick();
                h.assertTrue(state.invalidOrder() && state.count()==4 && stock.get(entropy)==256
                        && !MegastructureStatusNetwork.snapshot(host,0).reverse().rows().getFirst().locked(),"Changed CPU route cannot charge after reload");
                manager.replaceRecipes(recipes);
                host.tick();
                h.assertTrue(stock.get(gold)==6 && stock.get(entropy)==0 && !inv.isEmpty(),"Provider owns the last paid output");
                var output=(TimePortEntity)level.getBlockEntity(origin.west());
                h.assertTrue(output.machineItems().getStackInSlot(0).isEmpty(),"Pattern never leaks into output port");
                var extended = host.provider(Direction.SOUTH);
                var secondGrid = extended.getMainNode().getGrid();
                var secondStock = new KeyCounter();
                secondStock.add(entropy,512);
                h.assertTrue(grid == host.node().getGrid() && grid != secondGrid,
                        "Omnidirectional provider joins the controller; directed provider stays independent");
                secondGrid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage() {
                    public Component getDescription(){return Component.literal("Second grid");}
                    public long extract(AEKey k,long n,Actionable a,IActionSource s){
                        long got=Math.min(n,secondStock.get(k));
                        if(a==Actionable.MODULATE)secondStock.remove(k,got);
                        return got;
                    }
                    public long insert(AEKey k,long n,Actionable a,IActionSource s){
                        if(a==Actionable.MODULATE)secondStock.add(k,n);
                        return n;
                    }
                    public void getAvailableStacks(KeyCounter out){out.addAll(secondStock);}
                }));
                var extra = (ConjugatePatternProviderLogic) extended.getLogic();
                extra.getPatternInv().setItemDirect(0,encoded.copy());
                extra.updatePatterns();
                var template = new KeyCounter();
                template.add(AEItemKey.of(Items.BARRIER),4);
                h.assertTrue(extra.pushCopies(pattern,new KeyCounter[]{template},2)==0 && state.count()==8,
                        "Extended provider accepts a scaled order");
                flush.run();
                var primary = (ConjugatePatternProviderLogic)logic;
                long copies = (1L << 32) + 3;
                h.assertTrue(primary.pushCopies(pattern,new KeyCounter[]{template},copies)==0,
                        "Same recipe from two grids and more than 32 bits of copies");
                var concurrent = MegastructureStatusNetwork.snapshot(host,1);
                h.assertTrue(concurrent.parallel()==Long.MAX_VALUE && concurrent.taskLimit()==Long.MAX_VALUE
                        && concurrent.totalTasks()==2 && concurrent.offset()==1 && concurrent.reverse().rows().getFirst().count()==4*copies,
                        "Full parallel limits and second task visible");
                var secondId = concurrent.reverse().rows().getFirst().control().id();
                var firstPage = MegastructureStatusNetwork.snapshot(host,0);
                var rows = firstPage.reverse().rows();
                h.assertTrue(rows.size()==2 && rows.getFirst().count()==8 && rows.getLast().count()==4*copies
                        && !rows.getFirst().control().id().equals(secondId) && rows.getLast().control().id().equals(secondId),
                        "Same recipe on different providers occupies two independently controlled rows");
                var pagePacket = new Update(level.dimension().location(),origin,false,firstPage);
                var take = new Control(level.dimension().location(),origin,Action.WITHDRAW,TARGET,null,secondId,1);
                var wire = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),level.registryAccess());
                try {
                    Update.CODEC.encode(wire,pagePacket);
                    h.assertTrue(pagePacket.equals(Update.CODEC.decode(wire)), "Multi-row snapshot round trip");
                    Control.CODEC.encode(wire,take);
                    h.assertTrue(take.equals(Control.CODEC.decode(wire)), "Withdrawal keeps UUID and viewport");
                } finally { wire.release(); }
                h.assertTrue(state.controlTask(secondId,ProcessingTask.Action.PAUSE),"Pause only the large order");
                reload.run();
                h.assertTrue(state.job(1).task().id().equals(secondId) && state.job(1).task().paused()
                        && !state.task().paused(), "Pause, UUID and independent orders persist");
                stock.add(entropy,512);
                host.tick();
                h.assertTrue(state.taskCount()==1 && state.count()==4*copies && stock.get(entropy)==512
                        && extra.getReturnInv().getAvailableStacks().get(gold)==6, "Other grid finishes both copies in one tick");
                h.assertTrue(state.controlTask(secondId,ProcessingTask.Action.RESUME),"Resume after page shifted");
                host.tick();
                flush.run();
                h.assertTrue(state.count()==4*(copies-2) && stock.get(gold)==15 && stock.get(entropy)==0,
                        "Only pay for and consume two copies");
                h.assertTrue(state.controlTask(secondId,ProcessingTask.Action.STOP),"Cancel the remaining order");
                reload.run();
                host.tick();
                h.assertTrue(!state.busy() && stock.get(AEItemKey.of(Items.BARRIER))==4*(copies-2)
                        && secondStock.get(AEItemKey.of(Items.BARRIER))==0,"Exact 64-bit refund to originating grid");
                h.assertTrue(secondStock.get(entropy)==0 && extra.getReturnInv().getAvailableStacks().get(gold)==6
                        && output.machineItems().getStackInSlot(0).isEmpty(),"Both batches bound to extended provider across reload");
                // At the signed 64-bit boundary the fee cannot be multiplied by every copy at once.
                var single = new ArrayList<>(recipes);
                single.set(single.size()-1,new RecipeHolder<>(SECOND,new BatchRecipe("assembly",
                        List.of(new BatchRecipe.Input(Ingredient.of(Items.APPLE),1)),new ItemStack(Items.BARRIER),1,1,0)));
                manager.replaceRecipes(single);
                var barrier = AEItemKey.of(Items.BARRIER);
                var apple = AEItemKey.of(Items.APPLE);
                var one = PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(barrier,1)),
                        List.of(new GenericStack(apple,1)));
                var unit = PatternDetailsHelper.decodePattern(one,level);
                var sample = new KeyCounter();
                sample.add(barrier,1);
                for (var sender : List.of(primary,extra)) {
                    sender.getPatternInv().setItemDirect(0,one.copy());
                    sender.updatePatterns();
                }
                stock.remove(barrier,stock.get(barrier));
                stock.add(entropy,Long.MAX_VALUE);
                secondStock.add(entropy,3*256);
                h.assertTrue(primary.capacity(unit)==Long.MAX_VALUE
                        && primary.pushCopies(unit,new KeyCounter[]{sample},Long.MAX_VALUE)==0
                        && primary.capacity(unit)==0 && extra.pushCopies(unit,new KeyCounter[]{sample},3)==0,
                        "Accept MAX copies without overflowing, then close only this route");
                reload.run();
                h.assertTrue(state.count()==Long.MAX_VALUE && state.taskCount()==2,"MAX order persisted exactly");
                host.tick();
                long paidCopies = Long.MAX_VALUE / 256;
                h.assertTrue(state.taskCount()==1 && state.count()==Long.MAX_VALUE-paidCopies && stock.get(entropy)==255
                        && state.pendingReturns().get(apple)+inv.getAvailableStacks().get(apple)==paidCopies
                        && secondStock.get(entropy)==0 && extra.getReturnInv().getAvailableStacks().get(apple)==3,
                        "Both routes process in one tick, full 64-bit payment and output accounting");
                reload.run();
                h.assertTrue(state.controlTask(state.task().id(),ProcessingTask.Action.STOP),"Stop MAX order");
                host.tick();
                flush.run();
                h.assertTrue(!state.busy() && stock.get(barrier)==Long.MAX_VALUE-paidCopies
                        && stock.get(apple)==paidCopies && stock.get(entropy)==255,"Refund MAX remainder once");
                stock.remove(entropy,255);
                manager.replaceRecipes(recipes);
                level.removeBlock(origin.above(20),false);
                h.assertTrue(!host.formed() && handler.insertItem(0,named,false).getCount()==3
                        && inlet.insertItem(0,named,false).getCount()==3,"Broken frame rejects cached handlers immediately");
                level.setBlock(origin.above(20),FieldFoundationRegistration.BLACK_HOLE_NUCLEON.get().defaultBlockState(),3);
                h.assertTrue(host.formed() && state.selected().id().equals(SECOND),"Choice retained across repairs");
                recipes.removeLast();
                manager.replaceRecipes(recipes);
                h.assertTrue(state.selected()==null,"Deleted choice never switches to another recipe automatically");
                h.assertTrue(MolecularPaths.snapshot(host,dirQuery) instanceof MolecularPaths.Directory d
                        && d.chosen().total()==0 && d.pending().total()==1, "Removed selected path goes back to pending");
                h.runAfterDelay(25,()->{
                    h.assertTrue(inv.isEmpty() && stock.get(gold)==15 && stock.get(entropy)==0,"Native provider returned CPU output once");
                    h.assertTrue(secondStock.get(gold)==6 && extra.getReturnInv().isEmpty(),"Extended provider returned to its own network");
                    h.assertTrue(output.machineItems().getStackInSlot(0).isEmpty(),"No duplicate in output port");
                    h.succeed();
                });
            } finally {
                manager.replaceRecipes(original);
                level.getServer().getPlayerList().remove(player);
            }
        });
    }

    @GameTest(template="hollow_empty",batch="unweave_fluids",timeoutTicks=240)
    public static void serverWaterRecipeAndSharedTanks(GameTestHelper h) {
        var level = h.getLevel();
        var water = AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER);
        if (!PortRegistration.MEK) {
            h.assertTrue(MolecularResources.recipes(level, water).isEmpty(), "No hardcoded water without a recipe");
            h.succeed();
            return;
        }
        var host = build(h);
        var pos = host.getBlockPos();
        level.setBlock(pos.below(), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(), 3);
        level.setBlock(pos.north(), Ae2ts.ME_INTERFACE_ASSEMBLY.get().defaultBlockState(), 3);
        h.runAtTickTime(70, () -> Chemicals.run(h, host, water));
    }

    private static final class Chemicals {
        static void run(GameTestHelper h, UnificationControllerEntity host, AEFluidKey water) {
            var l = h.getLevel();
            var pos = host.getBlockPos();
            var state = host.unweaver();
            var input = (TimePortEntity)l.getBlockEntity(pos.east());
            var output = (TimePortEntity)l.getBlockEntity(pos.west());
            var manager = l.getRecipeManager();
            var original = new ArrayList<>(manager.getRecipes());
            var player = GameTestPlayers.create(h);
            var exec = net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
            var move = mekanism.api.Action.EXECUTE;
            try {
                var stock = new KeyCounter();
                var entropy = AEItemKey.of(ModItem.ENTROPY.get());
                stock.add(entropy, 768);
                host.node().getGrid().getStorageService().addGlobalStorageProvider(m -> m.mount(new MEStorage() {
                    public Component getDescription() { return Component.literal("Water test"); }
                    public long extract(AEKey k,long n,Actionable a,IActionSource source) {
                        long got = Math.min(n, stock.get(k));
                        if (a == Actionable.MODULATE) stock.remove(k, got);
                        return got;
                    }
                    public long insert(AEKey k,long n,Actionable a,IActionSource source) {
                        if (a == Actionable.MODULATE) stock.add(k, n);
                        return n;
                    }
                    public void getAvailableStacks(KeyCounter out) { out.addAll(stock); }
                }));
                var id = MolecularResources.id(water);
                var fluids = input.fluids(Direction.UP);
                h.assertTrue(fluids.fill(water.toStack(124000), exec)==124000, "124 B water");
                var paths = (MolecularPaths.Directory)MolecularPaths.snapshot(host,MolecularPaths.Query.directory(0,0));
                h.assertTrue(paths.pending().entries().stream().anyMatch(e->e.item().equals(id)),
                        "Water with several paths waits for selection " + paths);
                host.tick();
                h.assertTrue(input.content(0).amount()==124000 && stock.get(entropy)==768 && !state.busy(),
                        "No input or fee before choosing");
                var options = state.recipes(id);
                var condense = options.stream().filter(r -> r.id().equals(ResourceLocation.parse("mekanism:rotary/water_vapor")))
                        .findFirst().orElseThrow();
                var vapor = condense.materials().getFirst();
                h.assertTrue(condense.required()==1 && vapor.amount()==1
                        && vapor.what().getId().equals(ResourceLocation.parse("mekanism:water_vapor")), "Inverse condensation");
                h.assertTrue(state.choose(id,condense.id()),"Choose condensation");
                stock.add(entropy,256);
                host.tick();
                h.assertTrue(input.content(0).amount()==123996 && stock.get(entropy)==0
                        && new GenericStack(vapor.what(),4).equals(output.content(0)),"Four paid batches in one tick");
                var cap = mekanism.common.capabilities.Capabilities.CHEMICAL.block();
                l.getCapability(cap,pos.west(),Direction.UP).extractChemical(0,4,move);
                fluids.fill(water.toStack(4),exec);
                if (net.neoforged.fml.ModList.get().isLoaded("neoecoprototype")) {
                    var cooling = options.stream().filter(r -> r.id().equals(ResourceLocation.parse("neoecoprototype:cooling/powder_snow")))
                            .findFirst().orElseThrow();
                    var snow = cooling.materials().getFirst();
                    h.assertTrue(cooling.required()==100 && snow.amount()==100 && snow.what() instanceof AEFluidKey
                            && snow.what().getId().equals(ResourceLocation.parse("neoecoprototype:powder_snow")),
                            "Cooling returns one source fluid from the tag");
                    h.assertTrue(state.choose(id,cooling.id()), "Choose cooling");
                    host.loadWithComponents(host.saveWithoutMetadata(l.registryAccess()),l.registryAccess());
                    stock.add(entropy,256);
                    host.tick();
                    h.assertTrue(input.content(0).amount()==123900 && stock.get(entropy)==0
                            && snow.equals(output.content(0)),"Cooling selected after reload, correct output");
                    output.fluids(Direction.UP).drain(100,exec);
                    fluids.fill(water.toStack(100),exec);
                }
                h.assertTrue(state.choose(id,ResourceLocation.parse("mekanism:separator/water")), "Select electrolysis");
                var recipe = state.selected(id,state.recipes(id));
                h.assertTrue(recipe.required()==2 && recipe.materials().size()==2, "MEK server separator");
                var left = recipe.materials().getFirst();
                var right = recipe.materials().getLast();
                var source = l.getCapability(cap,pos.west(),Direction.UP);
                var inlet = l.getCapability(cap,pos.east(),Direction.UP);
                stock.add(entropy,256);
                host.tick();
                int hSlot = source.getChemicalInTank(0).getTypeRegistryName().getPath().equals("hydrogen") ? 0 : 1;
                var hydrogen = source.getChemicalInTank(hSlot);
                var oxygen = source.getChemicalInTank(1-hSlot);
                h.assertTrue(fluids.getFluidInTank(0).getAmount()==123998 && stock.get(entropy)==0
                        && hydrogen.getAmount()==2 && oxygen.getAmount()==1
                        && hydrogen.getTypeRegistryName().getPath().equals("hydrogen")
                        && oxygen.getTypeRegistryName().getPath().equals("oxygen"),"One paid batch, separate gas outputs");
                h.assertTrue(inlet.insertChemical(0,hydrogen,move).getAmount()==2
                        && inlet.insertChemical(1,hydrogen,mekanism.api.Action.SIMULATE).isEmpty()
                        && input.content(1)==null && inlet.insertChemical(1,hydrogen,move).isEmpty()
                        && inlet.extractChemical(1,2,move).isEmpty()
                        && source.insertChemical(2,oxygen,move).getAmount()==1,"Shared slots, simulation, direction");
                h.assertTrue(output.machineFill(water,1)==1 && output.content(2).what().equals(water),"Fluid skips both gas slots");
                output.loadWithComponents(output.saveWithoutMetadata(l.registryAccess()),l.registryAccess());
                h.assertTrue(output.content(hSlot).equals(left) && output.content(1-hSlot).equals(right),"Both chemicals persisted");
                var packed = net.minecraft.world.level.block.Block.getDrops(output.getBlockState(), l, pos.west(), output)
                        .getFirst().get(DataComponents.BLOCK_ENTITY_DATA).copyTag();
                var restored = new TimePortEntity(pos.west(), output.getBlockState());
                restored.loadWithComponents(packed,l.registryAccess());
                h.assertTrue(restored.content(hSlot).equals(left) && restored.content(2).what().equals(water),
                        "Port drop preserves gas and fluid");
                // Hydrogen is itself eligible for a rotary recipe. Isolate water for the reload checks.
                h.assertTrue(input.machineDrain(left.what(),2,false)==2 && input.content(1)==null, "Remove test hydrogen");
                stock.add(entropy,512);
                var changed = new ArrayList<>(original);
                changed.removeIf(r -> r.id().equals(recipe.id()));
                manager.replaceRecipes(changed);
                host.tick();
                h.assertTrue(state.recipes(id).contains(condense) && state.selected()==null && stock.get(entropy)==512
                        && input.content(0).amount()==123998,"Deleted selection cannot fallback to another water recipe");
                changed.add(new RecipeHolder<>(recipe.id(), new mekanism.api.recipes.basic.BasicElectrolysisRecipe(
                        mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess.fluid().from(water.getFluid(),7),
                        1,oxygen.copyWithAmount(9),hydrogen.copyWithAmount(13))));
                manager.replaceRecipes(changed);
                l.setBlock(pos.west(),ConstraintCubeRegistration.TIME.get().defaultBlockState(),3);
                host.tick();
                h.assertTrue(input.content(0).amount()==123991 && stock.get(entropy)==256
                        && state.pendingReturns().get(left.what())==13 && state.pendingReturns().get(right.what())==9,
                        "Same ID new input and products, buffered with no port");
                host.loadWithComponents(host.saveWithoutMetadata(l.registryAccess()),l.registryAccess());
                l.setBlock(pos.west(),Ae2ts.TIME_OUTPUT_PORT.get().defaultBlockState(),3);
                host.tick();
                var result = l.getCapability(cap,pos.west(),Direction.UP);
                h.assertTrue(!state.busy() && stock.get(entropy)==256
                        && result.extractChemical(oxygen.copyWithAmount(9),move).getAmount()==9
                        && result.extractChemical(hydrogen.copyWithAmount(13),move).getAmount()==13,"Reload and flush once");
                input.machineDrain(water,124000,false);
                stock.add(water,10);
                player.setPos(pos.above().getCenter());
                PortRegistration.open(l,pos.north(),player);
                var menu = (PortMenu)player.containerMenu;
                h.assertTrue(menu.editSample(player,0,new GenericStack(water,1000))
                        && menu.editSample(player,1,left) && left.equals(menu.sample(1)), "Water and chemical ghost filters");
                host.tick();
                h.assertTrue(stock.get(water)==3 && stock.get(entropy)==0,"ME manual water follows server recipe");
                h.assertTrue(inlet.insertChemical(1,hydrogen,move).isEmpty(), "Return gas to test the portable tank");
                var tank = net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .get(ResourceLocation.parse("mekanism:basic_chemical_tank")).getDefaultInstance();
                PortRegistration.open(l,pos.east(),player);
                var portMenu = (PortMenu)player.containerMenu;
                portMenu.setCarried(tank);
                h.assertTrue(portMenu.clickMenuButton(player, PortMenu.TANK+1) && input.content(1)==null,
                        "Empty MEK tank extracts chemical");
                var full = portMenu.getCarried();
                h.assertTrue(portMenu.clickMenuButton(player, PortMenu.TANK+3) && input.content(3).equals(left),
                        "MEK tank deposits at clicked index");
                portMenu.setCarried(ItemStack.EMPTY);
                PortRegistration.open(l,pos.north(),player);
                menu=(PortMenu)player.containerMenu;
                menu.setCarried(full);
                h.assertTrue(menu.clickMenuButton(player, PortMenu.RIGHT+2) && left.equals(menu.sample(2)),
                        "Right-click MEK tank samples contents without consuming");
                menu.setCarried(ItemStack.EMPTY);
                var push = pos.above(3);
                while (Math.floorMod(l.getGameTime()+push.asLong(),5)!=0) push=push.south();
                var pull = push.east();
                l.setBlock(push,Ae2ts.TIME_OUTPUT_PORT.get().defaultBlockState().setValue(TimePortBlock.FACING,Direction.EAST),3);
                l.setBlock(pull,Ae2ts.TIME_INPUT_PORT.get().defaultBlockState().setValue(TimePortBlock.FACING,Direction.WEST),3);
                var sender=(TimePortEntity)l.getBlockEntity(push);
                var receiver=(TimePortEntity)l.getBlockEntity(pull);
                sender.machineFill(left.what(),1800);
                player.setPos(push.above().getCenter());
                PortRegistration.open(l,push,player);
                ((PortMenu)player.containerMenu).clickMenuButton(player,PortMenu.MODE);
                TimePortEntity.tick(l,push,sender.getBlockState(),sender);
                h.assertTrue(receiver.content(0).amount()==1000 && sender.content(0).amount()==800,
                        "Automatic push transfers 1 B to matching neighbor");
                h.succeed();
            } finally {
                manager.replaceRecipes(original);
                player.closeContainer();
                l.getServer().getPlayerList().remove(player);
            }
        }
    }

    @GameTest(template="hollow_empty",batch="unweave_ports",timeoutTicks=300)
    public static void manualMeAndTimePortReturnOnlyToOutput(GameTestHelper h) {
        var l=h.getLevel();
        var host=build(h);
        var pos=host.getBlockPos();
        l.setBlock(pos.north(),Ae2ts.ME_INTERFACE_ASSEMBLY.get().defaultBlockState(),3);
        l.setBlock(pos.below(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var me=(MEAssemblyEntity)l.getBlockEntity(pos.north());
        var input=(TimePortEntity)l.getBlockEntity(pos.east());
        var state=host.unweaver();
        h.runAtTickTime(60,()->{
            var player=GameTestPlayers.create(h);
            var manager=l.getRecipeManager();
            var original=new ArrayList<>(manager.getRecipes());
            try {
                var recipes=new ArrayList<>(original);
                recipes.add(route(FIRST,Items.IRON_INGOT,5));
                manager.replaceRecipes(recipes);
                player.setPos(pos.above().getCenter());
                player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                h.assertTrue(host.formed(),"Frame with assembly "+UnificationStructure.progress(l,pos));
                h.assertTrue(me.node().isActive() && me.node().getGrid() == host.node().getGrid(),
                        "ME assembly powered through controller");
                h.assertTrue(UnificationScheduler.build(player,pos),"Scheduler recognizes installed assembly");
                h.assertTrue(l.getBlockEntity(pos.north())==me,"Existing assembly preserved");
                var stock=new KeyCounter();
                var entropy=AEItemKey.of(ModItem.ENTROPY.get());
                var item=AEItemKey.of(Items.BARRIER);
                var iron=AEItemKey.of(Items.IRON_INGOT);
                stock.add(entropy,512);
                stock.add(item,4);
                me.node().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                    public Component getDescription(){return Component.literal("Manual filters");}
                    public long extract(AEKey k,long n,Actionable a,IActionSource s){
                        long got=Math.min(n,stock.get(k));
                        if(a==Actionable.MODULATE)stock.remove(k,got);
                        return got;
                    }
                    public long insert(AEKey k,long n,Actionable a,IActionSource s){
                        if(a==Actionable.MODULATE)stock.add(k,n);
                        return n;
                    }
                    public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
                }));
                PortRegistration.open(l,pos.north(),player);
                var menu=(PortMenu)player.containerMenu;
                menu.setCarried(item.toStack(1));
                h.assertTrue(menu.clickMenuButton(player,PortMenu.CONFIG),"Manual sample configured");
                menu.setCarried(ItemStack.EMPTY);
                h.assertTrue(state.pathItems().contains(TARGET) && stock.get(item)==4, "Manual filter shown without extraction");
                for (int mode=1;mode<=3;mode++) {
                    menu.clickMenuButton(player,PortMenu.MODE);
                    host.tick();
                    h.assertTrue(!state.pathItems().contains(TARGET) && !state.busy() && stock.get(item)==4 && stock.get(entropy)==512,"Read-only auto mode "+mode);
                }
                l.setBlock(pos.west(),ConstraintCubeRegistration.TIME.get().defaultBlockState(),3);
                menu.clickMenuButton(player,PortMenu.MODE);
                host.tick();
                h.assertTrue(state.returning() && state.portOutput() && state.pendingReturns().get(iron)==5
                        && stock.get(item)==0 && stock.get(entropy)==256 && stock.get(iron)==0,"Missing output stores paid ME batch");
                var saved=host.saveWithoutMetadata(l.registryAccess());
                host.loadWithComponents(saved,l.registryAccess());
                host.tick();
                h.assertTrue(state.portOutput() && state.pendingReturns().get(iron)==5 && stock.get(entropy)==256,"Route survived reload");
                l.setBlock(pos.west(),Ae2ts.TIME_OUTPUT_PORT.get().defaultBlockState(),3);
                var output=(TimePortEntity)l.getBlockEntity(pos.west());
                var sink=output.machineItems();
                for(int i=0;i<sink.getSlots();i++)sink.insertItem(i,iron.toStack(i==0?62:64),false);
                host.tick();
                host.tick();
                h.assertTrue(state.pendingReturns().get(iron)==3 && sink.getStackInSlot(0).getCount()==64
                        && stock.get(iron)==0 && stock.get(entropy)==256,"Only partial output accepted, no rerouting");
                var work=MegastructureStatusNetwork.snapshot(host,0).reverse().rows().getFirst();
                h.assertTrue(work.products().equals(List.of(new GenericStack(iron,3))) && work.toPort() && work.returning(),
                        "Show only still-buffered output");
                output.items(Direction.UP).extractItem(0,64,false);
                host.tick();
                h.assertTrue(!state.busy() && sink.getStackInSlot(0).getCount()==3,"Remainder flushed");
                input.items(Direction.UP).insertItem(0,item.toStack(4),false);
                l.removeBlock(pos.above(20),false);
                host.tick();
                h.assertTrue(input.machineItems().getStackInSlot(0).getCount()==4 && stock.get(entropy)==256,"Frame failure pauses input");
                l.setBlock(pos.above(20),FieldFoundationRegistration.BLACK_HOLE_NUCLEON.get().defaultBlockState(),3);
                host.tick();
                h.assertTrue(!state.busy() && input.machineItems().getStackInSlot(0).isEmpty() && stock.get(entropy)==0
                        && stock.get(iron)==0 && sink.getStackInSlot(0).getCount()==8,"Time input pays once and routes to port");
                stock.add(item, 4);
                host.tick();
                var active = state.task();
                h.assertTrue(state.count()==4 && state.missingEntropy() && stock.get(item)==0, "Manual filter waiting for entropy");
                player.closeContainer();
                var pause = new TaskCommand(l.dimension().location(),pos,active.id(),ProcessingTask.Action.PAUSE,0);
                MegastructureStatusNetwork.controlTask(player,pause);
                host.loadWithComponents(host.saveWithoutMetadata(l.registryAccess()),l.registryAccess());
                stock.add(entropy,256);
                host.tick();
                h.assertTrue(state.task().paused() && state.count()==4 && stock.get(entropy)==256
                        && !state.withdraw(player,TARGET),"Pause blocks both payment and withdrawal after reload");
                MegastructureStatusNetwork.controlTask(player,new TaskCommand(pause.dimension(),pos,active.id(),ProcessingTask.Action.RESUME,0));
                h.assertFalse(state.task().paused(),"Resume current intake");
                MegastructureStatusNetwork.controlTask(player,new TaskCommand(pause.dimension(),pos,active.id(),ProcessingTask.Action.STOP,0));
                host.loadWithComponents(host.saveWithoutMetadata(l.registryAccess()),l.registryAccess());
                h.assertTrue(state.task().refunding() && state.pendingReturns().get(item)==4,"Unpaid input ready for refund");
                host.tick();
                me.loadWithComponents(me.saveWithoutMetadata(l.registryAccess()),l.registryAccess());
                host.tick();
                h.assertTrue(!state.busy() && me.configuredItem(0).equals(item) && me.collectibleItem(0)==null
                        && stock.get(item)==4 && stock.get(entropy)==256 && sink.getStackInSlot(0).getCount()==8,
                        "Return to ME once without extracting the refund again");
                PortRegistration.open(l,pos.north(),player);
                var restored = (PortMenu)player.containerMenu;
                h.assertTrue(restored.held(0),"Stopped manual filter marked");
                restored.setCarried(item.toStack(1));
                h.assertTrue(restored.clickMenuButton(player,PortMenu.CONFIG) && !restored.held(0),"Rearm sample");
                restored.setCarried(ItemStack.EMPTY);
                host.tick();
                h.assertTrue(stock.get(item)==0 && stock.get(entropy)==0 && sink.getStackInSlot(0).getCount()==13,"Rearmed intake works");
                var water = new GenericStack(AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),750);
                recipes.set(recipes.size()-1,new RecipeHolder<>(FIRST,new HollowRecipe(
                        List.of(new GenericStack(iron,3),water),List.of(new GenericStack(item,4)),1,1)));
                manager.replaceRecipes(recipes);
                stock.add(item,4);
                stock.add(entropy,256);
                host.tick();
                h.assertTrue(!state.busy() && stock.get(item)==0 && stock.get(entropy)==0
                        && sink.getStackInSlot(0).getCount()==16 && water.equals(output.content(0)),
                        "Same-ID replacement returns an item and liquid in one paid batch");
                output.items(Direction.UP).extractItem(1,64,false);
                stock.add(item, 32*4);
                stock.add(entropy, 32*256);
                host.tick();
                h.assertTrue(!state.busy() && stock.get(item)==0 && stock.get(entropy)==0
                        && sink.getStackInSlot(0).getCount()==64 && sink.getStackInSlot(1).getCount()==48
                        && output.content(0).amount()==33*750, "One tick across item slots and shared fluid storage");
                h.succeed();
            } finally {
                manager.replaceRecipes(original);
                player.closeContainer();
                l.getServer().getPlayerList().remove(player);
            }
        });
    }

    @GameTest(template="hollow_empty",batch="unweave_controller_grid",timeoutTicks=240)
    public static void controllerPaysForTimePortsWithoutProviderOrAssembly(GameTestHelper h) {
        var level = h.getLevel();
        var host = build(h);
        var origin = host.getBlockPos();
        var input = (TimePortEntity)level.getBlockEntity(origin.east());
        var output = (TimePortEntity)level.getBlockEntity(origin.west());
        level.setBlock(origin.below(), AEBlocks.DRIVE.block().defaultBlockState(), 3);
        level.setBlock(origin.below(2), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(), 3);
        var drive = (appeng.blockentity.storage.DriveBlockEntity) level.getBlockEntity(origin.below());
        var cell = appeng.core.definitions.AEItems.ITEM_CELL_4K.stack();
        var entropy = AEItemKey.of(ModItem.ENTROPY.get());
        appeng.api.storage.StorageCells.getCellInventory(cell, null)
                .insert(entropy, 512, Actionable.MODULATE, IActionSource.empty());
        drive.getInternalInventory().setItemDirect(0, cell);
        h.runAtTickTime(70, () -> {
            var state = host.unweaver();
            h.assertTrue(host.formed() && state.online() && MegastructureStatusNetwork.snapshot(host,0).online(),
                    "Direct controller grid powers a formed machine without a socket node");
            var stock = host.node().getGrid().getStorageService().getInventory();
            var manager = level.getRecipeManager();
            var original = new ArrayList<>(manager.getRecipes());
            try {
                var recipes = new ArrayList<>(original);
                recipes.add(route(FIRST, Items.IRON_INGOT, 5));
                manager.replaceRecipes(recipes);
                input.items(Direction.UP).insertItem(0, new ItemStack(Items.BARRIER, 2), false);
                host.tick();
                h.assertTrue(state.count() == 2 && state.routesToPort(), "Partial input on controller route");
                host.loadWithComponents(host.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
                input.items(Direction.UP).insertItem(0, new ItemStack(Items.BARRIER, 2), false);
                host.tick();
                var sink = output.machineItems();
                h.assertTrue(!state.busy() && sink.getStackInSlot(0).is(Items.IRON_INGOT)
                        && sink.getStackInSlot(0).getCount() == 5
                        && stock.extract(entropy, 512, Actionable.SIMULATE, IActionSource.empty()) == 256,
                        "Controller pays once for time input across NBT round trip");
                var inlet = level.getCapability(Capabilities.ItemHandler.BLOCK, origin, Direction.UP);
                h.assertTrue(inlet.insertItem(0, new ItemStack(Items.BARRIER, 4), false).isEmpty(), "Direct automation accepted");
                host.tick();
                h.assertTrue(sink.getStackInSlot(0).getCount() == 10 && !state.busy()
                        && stock.extract(entropy, 512, Actionable.SIMULATE, IActionSource.empty()) == 0,
                        "Direct controller input also uses output port and pays exactly once");
                var named = new ItemStack(Items.BARRIER,3);
                named.set(DataComponents.CUSTOM_NAME,Component.literal("Refund"));
                h.assertTrue(inlet.insertItem(0,named,false).isEmpty(),"Named input");
                var task = state.task();
                h.assertTrue(state.controlTask(task.id(),ProcessingTask.Action.STOP),"Terminate a partial batch");
                host.tick();
                h.assertTrue(!state.busy() && stock.extract(AEItemKey.of(named),8,Actionable.SIMULATE,IActionSource.empty())==3,
                        "Named input returned intact to real ME cell");
                h.assertTrue(inlet.insertItem(0,named,false).isEmpty() && !state.controlTask(task.id(),ProcessingTask.Action.STOP),
                        "Prior task id cannot affect same-item replacement");
                h.assertTrue(state.controlTask(state.task().id(),ProcessingTask.Action.STOP),"Clear partial replacement");
                host.tick();
                stock.insert(entropy,32*256,Actionable.MODULATE,IActionSource.empty());
                for(int i=0;i<2;i++)input.items(Direction.UP).insertItem(i,new ItemStack(Items.BARRIER,64),false);
                host.tick();
                h.assertTrue(!state.busy() && input.machineItems().getStackInSlot(0).isEmpty()
                        && input.machineItems().getStackInSlot(1).isEmpty() && sink.getStackInSlot(2).getCount()==42
                        && stock.extract(entropy, 1, Actionable.SIMULATE, IActionSource.empty())==0,
                        "Two full input stacks processed together with 160 outputs");
                var targets = List.of(Items.BARRIER, Items.COMMAND_BLOCK, Items.CHAIN_COMMAND_BLOCK,
                        Items.STRUCTURE_VOID, Items.DEBUG_STICK, Items.REPEATING_COMMAND_BLOCK);
                for (int i=1; i<targets.size(); i++)
                    recipes.add(new RecipeHolder<>(ResourceLocation.parse("fixture:ripper_row_"+i),new BatchRecipe("assembly",
                            List.of(new BatchRecipe.Input(Ingredient.of(Items.APPLE),1)),new ItemStack(targets.get(i)),1,1,0)));
                manager.replaceRecipes(recipes);
                for (var target : targets)
                    h.assertTrue(inlet.insertItem(0,new ItemStack(target,4),false).isEmpty(),"Queue resource "+target);
                var head = MegastructureStatusNetwork.snapshot(host,-1);
                var tail = MegastructureStatusNetwork.snapshot(host,4);
                h.assertTrue(head.totalTasks()==6 && head.offset()==0 && head.reverse().rows().size()==4
                        && tail.offset()==4 && tail.reverse().rows().size()==2
                        && MegastructureStatusNetwork.snapshot(host,Integer.MAX_VALUE).offset()==5,
                        "Bounded task snapshots cover first and last pages, including clamped offsets");
                var row = tail.reverse().rows().getLast();
                h.assertTrue(state.controlTask(row.control().id(),ProcessingTask.Action.PAUSE)
                        && MegastructureStatusNetwork.snapshot(host,4).reverse().rows().getLast().control().paused()
                        && !state.task().paused(), "Last row is independent of the first page");
                h.succeed();
            } finally {
                manager.replaceRecipes(original);
            }
        });
    }

    @GameTest(template="hollow_empty",batch="unweave_migrate",timeoutTicks=300)
    public static void oldCubeReturnsContentsWithoutProcessing(GameTestHelper h) {
        var level=h.getLevel();
        var pos=h.absolutePos(new BlockPos(56,3,29));
        for(var c:HollowBlueprint.open().cells())level.setBlock(c.at(pos,Direction.NORTH),c.block().defaultBlockState(),3);
        var cube=(HollowBlockEntity)level.getBlockEntity(pos);
        var provider=cube.provider();
        level.setBlock(provider.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        h.runAtTickTime(60,()->{
            var data=cube.saveWithoutMetadata(level.registryAccess());
            var old=new CompoundTag();
            old.putBoolean("Enabled",true);
            old.putInt("Side",cube.provider(-1)==provider?-1:1);
            var input=new ListTag();
            var output=new ListTag();
            var raw=AEItemKey.of(Items.DIAMOND_BLOCK);
            var paid=AEItemKey.of(Items.GOLD_INGOT);
            input.add(GenericStack.writeTag(level.registryAccess(),new GenericStack(raw,2)));
            output.add(GenericStack.writeTag(level.registryAccess(),new GenericStack(paid,3)));
            old.put("Input",input);
            old.put("Returns",output);
            data.put("MolecularUnweaving",old);
            cube.loadWithComponents(data,level.registryAccess());
            h.assertTrue(cube.online() && MegastructureStatusNetwork.snapshot(cube,0).reverse()==null
                    && level.getCapability(Capabilities.ItemHandler.BLOCK,pos,Direction.NORTH)==null,"Cube no longer has reverse mode");
            var saved=cube.saveWithoutMetadata(level.registryAccess());
            h.assertFalse(saved.contains("MolecularUnweaving"),"No legacy mode resaved");
            cube.loadWithComponents(saved,level.registryAccess());
            cube.tick();
            cube.tick();
            var returned=new KeyCounter();
            provider.getLogic().getReturnInv().getAvailableStacks(returned);
            h.assertTrue(!cube.hasContents() && returned.get(raw)==2 && returned.get(paid)==3,"Legacy contents returned exactly once");
            h.succeed();
        });
    }
}
