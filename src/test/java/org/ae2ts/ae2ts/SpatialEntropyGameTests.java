package org.ae2ts.ae2ts;

import appeng.api.config.*;
import appeng.api.crafting.*;
import appeng.api.networking.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.crafting.CraftingPlan;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.me.service.CraftingService;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.spatial.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpatialEntropyGameTests {
    private static final BlockPos LOCAL=new BlockPos(2,70,2);
    private record Fixture(AccessPortBlockEntity port,SpatialModuleBlockEntity module,IPatternDetails pattern,KeyCounter stored,boolean[] refuse){}
    @GameTest(template="empty",batch="spatial_dense_units",timeoutTicks=220)
    public static void allThreeUnitsCarryThirtyTwoRealChannelsAndReconnect(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(LOCAL);var endpoints=new ArrayList<IManagedGridNode>();
        level.setBlock(origin,AEBlocks.CONTROLLER.block().defaultBlockState(),3);
        level.setBlock(origin.west(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        for(int i=0;i<AeUnitRegistration.ALL.size();i++)level.setBlock(origin.east(i+1),AeUnitRegistration.ALL.get(i).block().get().defaultBlockState(),3);
        var modules=new ArrayList<SpatialModuleBlockEntity>();
        for(int i=1;i<=AeUnitRegistration.ALL.size();i++){
            var be=(SpatialModuleBlockEntity)level.getBlockEntity(origin.east(i));modules.add(be);
            h.assertTrue(be!=null&&SpatialRegistration.MODULE.get().isValid(be.getBlockState()),"Each unit has a registered conductor block entity");
            h.assertTrue(be.patterns.size()==(be.isPattern()?512:0)&&!be.canOpen(),"Only the pattern unit has slots; unformed modules open no menu");
        }
        var encoded=goldPattern(h);modules.getFirst().patterns.setItemDirect(511,encoded);
        h.runAtTickTime(20,()->{
            for(var be:modules)for(var direction:Direction.values()){
                var host=GridHelper.getNodeHost(level,be.getBlockPos());
                h.assertTrue(host==be&&GridHelper.getExposedNode(level,be.getBlockPos(),direction)==be.node.getNode(),"Real AE node capability available on all six sides");
            }
            for(int i=0;i<32;i++){
                var endpoint=GridHelper.createManagedNode(new Object(),new IGridNodeListener<Object>(){
                    @Override public void onSaveChanges(Object host,IGridNode node){}
                }).setFlags(GridFlags.REQUIRE_CHANNEL).setIdlePowerUsage(0);
                endpoint.create(level,origin.east(5));endpoints.add(endpoint);
                GridHelper.createConnection(modules.getLast().node.getNode(),endpoint.getNode());
            }
        });
        h.runAtTickTime(90,()->{
            var source=GridHelper.getNodeHost(level,origin).getGridNode(Direction.EAST);
            for(int i=0;i<modules.size();i++){
                var node=modules.get(i).node.getNode();
                h.assertTrue(node.getGrid()==source.getGrid()&&node.getMaxChannels()==32&&node.getUsedChannels()==32
                        &&!node.hasFlag(GridFlags.REQUIRE_CHANNEL),"32 actual device channels cross each unit, with no channel consumed by the conductor");
                var connection=node.getInWorldConnections().get(Direction.WEST);
                h.assertTrue(connection!=null&&connection.isInWorld()&&connection.getUsedChannels()==32,"32 channels use physical adjacent faces, without internal shortcut links");
            }
            h.assertTrue(endpoints.stream().allMatch(IManagedGridNode::isActive),"All 32 downstream devices are active through all three unit types");
            var old=modules.get(1);var state=old.getBlockState();level.setBlock(old.getBlockPos(),Blocks.AIR.defaultBlockState(),3);
            h.runAfterDelay(6,()->{
                h.assertTrue(old.isRemoved()&&!old.node.isReady()&&modules.getLast().node.getGrid()!=source.getGrid(),"Removing one unit destroys its node and splits the actual grid");
                level.setBlock(old.getBlockPos(),state,3);
                h.runAfterDelay(70,()->{
                    try{
                        var restored=(SpatialModuleBlockEntity)level.getBlockEntity(old.getBlockPos());
                        h.assertTrue(restored!=old&&restored.node.getNode().getUsedChannels()==32&&endpoints.stream().allMatch(IManagedGridNode::isActive),"Replacement reconnects all 32 real channels");
                        h.assertTrue(ItemStack.matches(modules.getFirst().patterns.getStackInSlot(511),encoded),"Conduction changes preserve actual pattern inventory");h.succeed();
                    }finally{endpoints.forEach(IManagedGridNode::destroy);}
                });
            });
        });
    }
    @GameTest(template="empty",batch="spatial_dense_migration",timeoutTicks=90)
    public static void existingPassiveUnitStatesGainNodesWithoutReplacement(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(LOCAL);var positions=new ArrayList<BlockPos>();
        var upgrades=List.of(AeUnitRegistration.ZHONGTIAN_ASSEMBLY,AeUnitRegistration.INSTANT_EXECUTION);
        for(int i=0;i<upgrades.size();i++){
            var pos=origin.east(i);positions.add(pos);level.setBlock(pos,upgrades.get(i).block().get().defaultBlockState(),3);
        }
        var patternPos=origin.east(3);level.setBlock(patternPos,AeUnitRegistration.SPACETIME_PATTERN.block().get().defaultBlockState(),3);
        var pattern=(SpatialModuleBlockEntity)level.getBlockEntity(patternPos);var encoded=goldPattern(h);pattern.patterns.setItemDirect(511,encoded);
        // Mimic an old chunk: the block states exist, but have no saved block-entity entries.
        for(var pos:positions)level.getChunkAt(pos).removeBlockEntity(pos);
        int recovered=0;var chunks=new HashSet<net.minecraft.world.level.chunk.LevelChunk>();for(var pos:positions)chunks.add(level.getChunkAt(pos));
        for(var chunk:chunks)recovered+=SpatialModuleMigration.recover(chunk);
        h.assertTrue(recovered==2,"Old placed units acquire missing block entities without replacing their states");
        for(var chunk:chunks)h.assertTrue(SpatialModuleMigration.recover(chunk)==0,"Repeated chunk loads never duplicate or overwrite nodes");
        h.runAfterDelay(6,()->{
            for(var pos:positions){
                var be=(SpatialModuleBlockEntity)level.getBlockEntity(pos);
                h.assertTrue(be.node.isReady()&&be.node.getNode().getMaxChannels()==32,"Migrated nodes initialize through the normal server ticker");
                h.assertTrue(be.patterns.size()==0&&!be.isVisibleInTerminal()&&!be.canOpen()
                        &&!be.saveWithoutMetadata(level.registryAccess()).contains("Patterns"),"Conductor-only units expose no pattern inventory or menu");
            }
            h.assertTrue(level.getBlockEntity(patternPos)==pattern&&ItemStack.matches(pattern.patterns.getStackInSlot(511),encoded),"Migration leaves existing pattern block entity and slot 511 intact");h.succeed();
        });
    }
    private static ItemStack pattern(GameTestHelper h,String id,ItemStack[] input,ItemStack output){
        @SuppressWarnings("unchecked") var recipe=(RecipeHolder<CraftingRecipe>)(Object)h.getLevel().getRecipeManager().byKey(ResourceLocation.parse(id)).orElseThrow();
        return PatternDetailsHelper.encodeCraftingPattern(recipe,input,output,false,false);
    }
    private static ItemStack goldPattern(GameTestHelper h){var items=new ItemStack[9];Arrays.fill(items,ItemStack.EMPTY);items[0]=new ItemStack(Items.GOLD_BLOCK);return pattern(h,"minecraft:gold_ingot_from_gold_block",items,new ItemStack(Items.GOLD_INGOT,9));}
    private static List<BlockPos> corePositions(BlockPos origin){
        var list=new ArrayList<BlockPos>();
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)if(x!=0||y!=0||z!=0)list.add(origin.offset(x,y,z));return list;
    }
    static AccessPortBlockEntity build(GameTestHelper h,int assemblers){
        var level=h.getLevel();var origin=h.absolutePos(LOCAL);
        for(int x=(origin.getX()+SpatialStructure.MIN_OFFSET)>>4;x<=(origin.getX()+SpatialStructure.MAX_OFFSET)>>4;x++)for(int z=(origin.getZ()+SpatialStructure.MIN_OFFSET)>>4;z<=(origin.getZ()+SpatialStructure.MAX_OFFSET)>>4;z++)level.getChunkSource().updateChunkForced(new net.minecraft.world.level.ChunkPos(x,z),true);
        level.setBlock(origin,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);
        for(var cell:SpatialStructure.cells())level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),2);
        int count=0;
        for(var pos:corePositions(origin)){
            var offset=pos.subtract(origin);
            var block=SpatialCapacity.face(offset.getX(),offset.getY(),offset.getZ())?ProgressiveSpatialCoreRegistration.BLOCK.get()
                    :count++<assemblers?AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get():AeUnitRegistration.SPACETIME_PATTERN.block().get();
            level.setBlock(pos,block.defaultBlockState(),3);
        }
        return (AccessPortBlockEntity)level.getBlockEntity(origin);
    }
    @GameTest(template="empty",batch="spatial_core",timeoutTicks=90)
    public static void coreWhitelistsAndLongParallel(GameTestHelper h){
        var port=build(h,7);var origin=port.getBlockPos();
        h.assertTrue(SpatialStructure.cells().size()==3792&&SpatialStructure.shell(h.getLevel(),origin),"Approved full-size outer blueprint");
        h.assertTrue(SpatialStructure.referenceGroundHeight()==30&&SpatialStructure.materials().values().stream().mapToInt(Integer::intValue).sum()==3792,"JEI ground reference and material totals derive from validated server blueprint");
        var cap=SpatialStructure.inspect(h.getLevel(),origin);
        h.assertTrue(SpatialCapacity.parallel(0)==100_000_000L,"Zero assembly units retain base 0.1G parallel");
        h.assertTrue(SpatialCapacity.parallel(1)==350_000_000L&&SpatialCapacity.parallel(26)==6_600_000_000L,"Each module adds exactly 2G/8 without an eight-module capacity jump");
        h.assertTrue(cap.complete()&&cap.assemblers()==7&&cap.parallel()==1_850_000_000L&&cap.slots()==13*512,"Seven units add 1.75G to the 0.1G base");
        var patternPos=corePositions(origin).stream().filter(p->h.getLevel().getBlockState(p).is(AeUnitRegistration.SPACETIME_PATTERN.block().get())).findFirst().orElseThrow();
        h.getLevel().setBlock(patternPos,AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get().defaultBlockState(),3);
        h.assertTrue(SpatialStructure.inspect(h.getLevel(),origin).parallel()==2_100_000_000L,"Eight units provide 2.1G parallel");
        h.getLevel().setBlock(origin.relative(Direction.UP),AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get().defaultBlockState(),3);
        h.assertTrue(SpatialStructure.inspect(h.getLevel(),origin).parallel()==2_350_000_000L,"Nine units provide 2.35G parallel");
        h.getLevel().setBlock(origin.relative(Direction.UP),AeUnitRegistration.SPACETIME_PATTERN.block().get().defaultBlockState(),3);
        h.assertTrue(!SpatialStructure.inspect(h.getLevel(),origin).complete(),"Pattern module forbidden directly on a core face");
        h.getLevel().setBlock(origin.relative(Direction.UP),AeUnitRegistration.INSTANT_EXECUTION.block().get().defaultBlockState(),3);
        h.assertTrue(!SpatialStructure.inspect(h.getLevel(),origin).complete(),"Instant module belongs exclusively to the recursive time array");
        h.getLevel().setBlock(origin.relative(Direction.UP),ProgressiveSpatialCoreRegistration.BLOCK.get().defaultBlockState(),3);
        h.getLevel().setBlock(patternPos,ProgressiveSpatialCoreRegistration.BLOCK.get().defaultBlockState(),3);
        h.assertTrue(!SpatialStructure.inspect(h.getLevel(),origin).complete(),"Progressive core forbidden in a corner");
        h.getLevel().setBlock(patternPos,Blocks.AIR.defaultBlockState(),3);
        h.assertTrue(!SpatialStructure.inspect(h.getLevel(),origin).complete(),"All 26 positions are mandatory");h.succeed();
    }
    @GameTest(template="empty",batch="spatial_size60",timeoutTicks=120)
    public static void sixtyCubeBoundsAndOuterCellChangesInvalidateFormation(GameTestHelper h){
        var port=build(h,8);var level=h.getLevel();var origin=port.getBlockPos();
        h.assertTrue(SpatialStructure.SIZE==60&&SpatialStructure.MIN_OFFSET==-30&&SpatialStructure.MAX_OFFSET==29,"Even 60 cube uses exact offsets -30 through 29");
        for(var axis:Direction.Axis.values()){
            h.assertTrue(SpatialStructure.cells().stream().mapToInt(c->axis.choose(c.offset().getX(),c.offset().getY(),c.offset().getZ())).min().orElseThrow()==-30,"Minimum static extent is -30");
            h.assertTrue(SpatialStructure.cells().stream().mapToInt(c->axis.choose(c.offset().getX(),c.offset().getY(),c.offset().getZ())).max().orElseThrow()==29,"Maximum static extent is 29");
        }
        h.assertTrue(SpatialStructure.cells().stream().allMatch(c->SpatialStructure.withinBounds(c.offset())),"No shell requirement remains at old 100-cube extent");
        h.assertTrue(SpatialStructure.materials().get(Blocks.QUARTZ_BLOCK)==120,"Scaled quartz accents remain represented");
        var edge=SpatialStructure.cells().stream().filter(c->c.offset().getX()==29).findFirst().orElseThrow();
        h.runAtTickTime(25,()->{
            port.spatial().refresh();h.assertTrue(port.spatial().formed()&&port.spatialVisualFormed(),"60 cube forms and starts actual visual state");
            level.setBlock(origin.offset(edge.offset()),Blocks.AIR.defaultBlockState(),3);
            h.runAfterDelay(25,()->{
                h.assertTrue(!port.spatial().formed()&&!port.spatialVisualFormed(),"Changed outer boundary cell invalidates formation and motion");
                level.setBlock(origin.offset(edge.offset()),edge.block().defaultBlockState(),3);
                h.runAfterDelay(25,()->{
                    h.assertTrue(port.spatial().formed(),"Restoring one boundary cube reforms without old shell");
                    level.setBlock(origin.offset(49,0,0),Blocks.DIRT.defaultBlockState(),3);port.spatial().refresh();
                    h.assertTrue(port.spatial().formed(),"Old 100-cube boundary is irrelevant to new formation");h.succeed();
                });
            });
        });
    }
    private static void setup(GameTestHelper h,java.util.function.Consumer<Fixture> ready){
        var port=build(h,8);var level=h.getLevel();var origin=port.getBlockPos();
        var pos=corePositions(origin).stream().filter(p->level.getBlockEntity(p) instanceof SpatialModuleBlockEntity be&&be.isPattern()).findFirst().orElseThrow();
        var module=(SpatialModuleBlockEntity)level.getBlockEntity(pos);var encoded=goldPattern(h);module.patterns.setItemDirect(511,encoded);
        var energyPos=origin.offset(3,0,0);level.setBlock(energyPos,AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        level.setBlock(origin.offset(3,0,1),AEBlocks.CRAFTING_STORAGE_64K.block().defaultBlockState(),3);
        h.runAtTickTime(20,()->{
            var energy=GridHelper.getNodeHost(level,energyPos).getGridNode(Direction.EAST);h.assertTrue(energy!=null,"Creative cell has a live node at "+energyPos);h.assertTrue(port.mainNode().getNode()!=null,"Port has a live node");GridHelper.createConnection(port.mainNode().getNode(),energy);
        });
        h.runAtTickTime(70,()->{
            var stored=new KeyCounter();var refuse=new boolean[1];
            mount(port,stored,refuse);
            h.assertTrue(port.spatial().online(),"Full real structure has powered active AE controller");
            h.assertTrue(module.node.getNode().getMaxChannels()==32&&module.node.getGrid()==port.mainNode().getGrid(),"512-slot module carries actual 32 channels and joins formed network");
            h.assertTrue(port.spatial().getAvailablePatterns().size()==1,"Pattern in slot 511 is advertised to real AE service");
            ready.accept(new Fixture(port,module,PatternDetailsHelper.decodePattern(encoded,level),stored,refuse));
        });
    }
    private static void mount(AccessPortBlockEntity port,KeyCounter stored,boolean[] refuse){
            port.mainNode().getGrid().getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                @Override public Component getDescription(){return Component.literal("Spatial test inventory");}
                @Override public long insert(AEKey key,long amount,Actionable mode,IActionSource source){long n=refuse[0]?0:Math.min(amount,Long.MAX_VALUE-stored.get(key));if(mode==Actionable.MODULATE)stored.add(key,n);return n;}
                @Override public long extract(AEKey key,long amount,Actionable mode,IActionSource source){long n=Math.min(amount,stored.get(key));if(mode==Actionable.MODULATE)stored.remove(key,n);return n;}
                @Override public void getAvailableStacks(KeyCounter result){result.addAll(stored);}
            }));
    }
    private static KeyCounter[] inputs(IPatternDetails pattern){
        var array=new KeyCounter[pattern.getInputs().length];for(int i=0;i<array.length;i++){array[i]=new KeyCounter();var item=pattern.getInputs()[i].getPossibleInputs()[0];array[i].add(item.what(),item.amount()*pattern.getInputs()[i].getMultiplier());}return array;
    }
    @SuppressWarnings("unchecked")
    @GameTest(template="empty",batch="spatial_pattern_types",timeoutTicks=180)
    public static void acceptsThreeAssemblyTypesAndRejectsProcessingEverywhere(GameTestHelper h){setup(h,f->{
        var level=h.getLevel();var group=SpatialPatternGroup.find(f.module);var module=group.modules().getFirst();
        for(var member:group.modules())member.patterns.clear();
        var smithRecipe=(RecipeHolder<SmithingRecipe>)(Object)level.getRecipeManager().byKey(ResourceLocation.parse("minecraft:netherite_sword_smithing")).orElseThrow();
        var stoneRecipe=(RecipeHolder<StonecutterRecipe>)(Object)level.getRecipeManager().byKey(ResourceLocation.parse("minecraft:stone_bricks_from_stone_stonecutting")).orElseThrow();
        var smith=PatternDetailsHelper.encodeSmithingTablePattern(smithRecipe,AEItemKey.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
                AEItemKey.of(Items.DIAMOND_SWORD),AEItemKey.of(Items.NETHERITE_INGOT),AEItemKey.of(Items.NETHERITE_SWORD),false);
        var stone=PatternDetailsHelper.encodeStonecuttingPattern(stoneRecipe,AEItemKey.of(Items.STONE),AEItemKey.of(Items.STONE_BRICKS),false);
        var processing=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.IRON_ORE),1)),List.of(new GenericStack(AEItemKey.of(Items.IRON_INGOT),1)));
        var allowed=List.of(goldPattern(h),smith,stone);
        var terminal=module.getTerminalPatternInventory();
        for(int i=0;i<allowed.size();i++){
            h.assertTrue(terminal.insertItem(i,allowed.get(i).copy(),true).isEmpty()&&terminal.getStackInSlot(i).isEmpty(),"Terminal simulation accepts allowed type without mutation");
            h.assertTrue(terminal.insertItem(i,allowed.get(i).copy(),false).isEmpty(),"Terminal inventory accepts each of the three assembly pattern types");
        }
        for(var forbidden:List.of(processing,appeng.core.definitions.AEItems.BLANK_PATTERN.stack(),new ItemStack(Items.DIAMOND))){
            h.assertTrue(ItemStack.matches(terminal.insertItem(3,forbidden.copy(),true),forbidden)
                    &&ItemStack.matches(group.inventory().insertItem(3,forbidden.copy(),false),forbidden)
                    &&terminal.getStackInSlot(3).isEmpty(),"Terminal and shared inventory refuse processing, blank patterns and ordinary items");
        }
        // A legacy save is preserved verbatim and must remain removable, even though it cannot be published.
        module.patterns.setItemDirect(3,processing.copy());var tag=module.saveWithoutMetadata(level.registryAccess());module.loadWithComponents(tag,level.registryAccess());
        h.assertTrue(ItemStack.matches(module.patterns.getStackInSlot(3),processing),"Legacy processing pattern survives NBT without deletion");
        var player=GameTestPlayers.create(h);player.setPos(module.getBlockPos().getCenter());player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.getInventory().clearContent();
        try {
            var menu=new SpatialPatternMenu(1,player.getInventory(),module);
            menu.setCarried(processing.copy());menu.clicked(4,0,net.minecraft.world.inventory.ClickType.PICKUP,player);
            h.assertTrue(ItemStack.matches(menu.getCarried(),processing)&&menu.slots.get(4).getItem().isEmpty(),"Manual click rejects processing without losing cursor item");menu.setCarried(ItemStack.EMPTY);
            player.getInventory().setItem(0,processing.copy());menu.clicked(4,0,net.minecraft.world.inventory.ClickType.SWAP,player);
            h.assertTrue(ItemStack.matches(player.getInventory().getItem(0),processing)&&menu.slots.get(4).getItem().isEmpty(),"Hotbar swap cannot bypass whitelist");
            player.getInventory().setItem(9,processing.copy());h.assertTrue(menu.quickMoveStack(player,SpatialPatternMenu.VISIBLE).isEmpty()
                    &&ItemStack.matches(player.getInventory().getItem(9),processing),"Shift insertion rejects processing and retains player item");
            for(int i=0;i<allowed.size();i++){
                menu.setCarried(allowed.get(i).copy());menu.clicked(4+i,0,net.minecraft.world.inventory.ClickType.PICKUP,player);
                h.assertTrue(menu.getCarried().isEmpty()&&ItemStack.matches(menu.slots.get(4+i).getItem(),allowed.get(i)),"Manual click accepts each permitted pattern type");
            }
            player.getInventory().setItem(9,smith.copy());h.assertTrue(!menu.quickMoveStack(player,SpatialPatternMenu.VISIBLE).isEmpty()
                    &&player.getInventory().getItem(9).isEmpty(),"Shift insertion accepts smithing pattern");
            player.getInventory().clearContent();menu.quickMoveStack(player,3);
            h.assertTrue(module.patterns.getStackInSlot(3).isEmpty()&&player.getInventory().countItem(processing.getItem())==1,"Legacy processing pattern can be extracted normally");
        } finally {player.discard();}
        module.patterns.setItemDirect(3,processing.copy());f.port.spatial().refresh();
        var published=f.port.spatial().getAvailablePatterns();
        h.assertTrue(published.size()==3&&published.stream().allMatch(SpatialPatternRules::supports),"Exactly three permitted recipes published, legacy processing excluded");
        var processingDetails=PatternDetailsHelper.decodePattern(processing,level);var rejected=inputs(processingDetails);
        h.assertTrue(!f.port.spatial().pushPattern(processingDetails,rejected)&&rejected[0].get(AEItemKey.of(Items.IRON_ORE))==1,"Processing execution rejected without consuming input");
        for(var encoded:allowed){
            var details=PatternDetailsHelper.decodePattern(encoded,level);var supplied=inputs(details);
            h.assertTrue(f.port.spatial().pushPattern(details,supplied)&&Arrays.stream(supplied).allMatch(KeyCounter::isEmpty),"Each allowed recipe executes against actual input exactly once");
        }
        h.runAfterDelay(15,()->{
            h.assertTrue(f.stored.get(AEItemKey.of(Items.GOLD_INGOT))==9&&f.stored.get(AEItemKey.of(Items.STONE_BRICKS))==1
                    &&f.stored.get(AEItemKey.of(Items.NETHERITE_SWORD))==1&&f.stored.get(AEItemKey.of(Items.IRON_INGOT))==0,
                    "Real crafting, smithing and stonecutting products returned; processing produces nothing");h.succeed();
        });
    });}
    @GameTest(template="empty",batch="spatial_work",timeoutTicks=250)
    public static void realCraftingBackpressurePauseAndPersistence(GameTestHelper h){setup(h,f->{
        var engine=f.port.spatial();var batch=inputs(f.pattern);f.refuse[0]=true;
        long start=System.nanoTime();long accepted=engine.pushCopies(f.pattern,batch,1_000_000_000L);
        h.assertTrue(accepted>0&&accepted<=1_000_000_000L,"Large arithmetic batch accepted under real available energy");
        h.assertTrue((System.nanoTime()-start)<1_000_000_000L,"Billion-sized request must not loop per craft");
        var registries=h.getLevel().registryAccess();var saved=f.port.saveWithoutMetadata(registries);f.port.loadWithComponents(saved,registries);
        h.assertTrue(engine.activeCrafts()==accepted,"NBT retains real paid work count");
        var cell=SpatialStructure.cells().getFirst();var broken=f.port.getBlockPos().offset(cell.offset());h.getLevel().setBlock(broken,Blocks.AIR.defaultBlockState(),3);
        h.assertTrue(!engine.formed(),"Direct world edit immediately invalidates controller");
        var rejected=inputs(f.pattern);h.assertTrue(!engine.pushPattern(f.pattern,rejected)&&rejected[0].get(AEItemKey.of(Items.GOLD_BLOCK))==1,"Invalid structure refuses without consuming materials");
        h.runAfterDelay(15,()->{
            h.assertTrue(engine.activeCrafts()==accepted&&f.stored.isEmpty(),"Incomplete structure pauses paid work");
            h.getLevel().setBlock(broken,cell.block().defaultBlockState(),3);
            h.runAfterDelay(80,()->{
                h.assertTrue(engine.activeCrafts()==0&&f.stored.get(AEItemKey.of(Items.GOLD_INGOT))==0,"Full storage preserves all finished products locally: active="+engine.activeCrafts()+", online="+engine.online()+", formed="+engine.formed());
                var data=f.port.saveWithoutMetadata(registries);f.port.loadWithComponents(data,registries);f.refuse[0]=false;
                h.runAfterDelay(5,()->{h.assertTrue(f.stored.get(AEItemKey.of(Items.GOLD_INGOT))==accepted*9,"All products return once after recovery");h.succeed();});
            });
        });
    });}
    @GameTest(template="empty",timeoutTicks=100)
    public static void paginated512SlotsAndSafeQuickMove(GameTestHelper h){
        h.setBlock(new BlockPos(2,1,2),AeUnitRegistration.SPACETIME_PATTERN.block().get());
        var be=(SpatialModuleBlockEntity)h.getBlockEntity(new BlockPos(2,1,2));var player=GameTestPlayers.create(h);player.setPos(be.getBlockPos().getCenter());player.getInventory().clearContent();
        try {
            var encoded=goldPattern(h);be.patterns.setItemDirect(511,encoded.copy());
            var tag=be.saveWithoutMetadata(h.getLevel().registryAccess());be.loadWithComponents(tag,h.getLevel().registryAccess());
            var menu=new SpatialPatternMenu(1,player.getInventory(),be);
            h.assertTrue(be.patterns.size()==512&&ItemStack.matches(be.patterns.getStackInSlot(511),encoded),"Unformed module keeps all real inventory through NBT");
            h.assertTrue(!be.canOpen()&&be.createMenu(2,player.getInventory(),player)==null&&!menu.stillValid(player)&&menu.totalSlots()==0,"Standalone module has no accessible menu or inventory view");
            h.assertTrue(!menu.clickMenuButton(player,1)&&menu.quickMoveStack(player,0).isEmpty(),"Forged standalone menu cannot page or extract");
            h.assertTrue(be.patterns.insertItem(0,new ItemStack(Items.DIAMOND),false).is(Items.DIAMOND),"Physical inventory still enforces encoded pattern whitelist");
            h.succeed();
        }finally{player.discard();}
    }
    @GameTest(template="empty",batch="spatial_cpu",timeoutTicks=180)
    public static void nativeCpuReallyConsumesMillionInputsAndCompletes(GameTestHelper h){setup(h,f->{
        var service=(CraftingService)f.port.mainNode().getGrid().getCraftingService();
        var cpu=(CraftingCPUCluster)service.getCpus().stream().filter(c->c instanceof CraftingCPUCluster).findFirst().orElseThrow();
        h.assertTrue(service.getCraftingFor(AEItemKey.of(Items.GOLD_INGOT)).contains(f.pattern),"Real AE crafting cache knows central pattern");
        var materials=new KeyCounter();materials.add(AEItemKey.of(Items.GOLD_BLOCK),1_000_000);f.stored.addAll(materials);
        var plan=new CraftingPlan(new GenericStack(AEItemKey.of(Items.GOLD_INGOT),9_000_000),64,false,false,materials,new KeyCounter(),new KeyCounter(),Map.of(f.pattern,1_000_000L));
        var result=service.submitJob(plan,null,cpu,false,IActionSource.empty());
        h.assertTrue(result.successful(),"Actual native CPU accepts matrix plan: "+result.errorCode());
        h.runAfterDelay(30,()->{
            h.assertTrue(!cpu.isBusy(),"Million-copy matrix job really completes on native CPU");
            h.assertTrue(f.stored.get(AEItemKey.of(Items.GOLD_BLOCK))==0&&f.stored.get(AEItemKey.of(Items.GOLD_INGOT))==9_000_000,"Million blocks consumed once; nine million ingots returned once");h.succeed();
        });
    });}
    @GameTest(template="empty",batch="spatial_exact",timeoutTicks=180)
    public static void exactCpuOrderUsesRealBillionBatch(GameTestHelper h){setup(h,f->{
        var service=(CraftingService)f.port.mainNode().getGrid().getCraftingService();
        var cpu=(CraftingCPUCluster)service.getCpus().iterator().next();
        var input=AEItemKey.of(Items.GOLD_BLOCK);var output=AEItemKey.of(Items.GOLD_INGOT);
        f.stored.add(input,1_000_000_000L);
        var plan=new org.ae2ts.ae2ts.crafting.amount.ExactCraftingPlan(output,org.ae2ts.ae2ts.crafting.amount.ExactCount.of(9_000_000_000L),org.ae2ts.ae2ts.crafting.amount.ExactCount.of(64),Map.of(input,org.ae2ts.ae2ts.crafting.amount.ExactCount.of(1_000_000_000L)),Map.of(),Map.of(),Map.of(f.pattern,org.ae2ts.ae2ts.crafting.amount.ExactCount.of(1_000_000_000L)),Map.of(),false);
        var result=org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.submit(cpu,cpu.getGrid(),plan,IActionSource.empty());
        h.assertTrue(result.successful(),"Real exact-count CPU job accepted: "+result.errorCode());
        h.runAfterDelay(35,()->{
            h.assertTrue(!cpu.isBusy()&&f.stored.get(input)==0&&f.stored.get(output)==9_000_000_000L,"One billion exact crafts return nine billion products, no int truncation");h.succeed();
        });
    });}
    @GameTest(template="empty",batch="spatial_remainders",timeoutTicks=180)
    public static void bucketRemaindersAndOfflineResume(GameTestHelper h){setup(h,f->{
        var items=new ItemStack[9];Arrays.fill(items,ItemStack.EMPTY);
        items[0]=new ItemStack(Items.MILK_BUCKET);items[1]=new ItemStack(Items.MILK_BUCKET);items[2]=new ItemStack(Items.MILK_BUCKET);
        items[3]=new ItemStack(Items.SUGAR);items[4]=new ItemStack(Items.EGG);items[5]=new ItemStack(Items.SUGAR);
        items[6]=new ItemStack(Items.WHEAT);items[7]=new ItemStack(Items.WHEAT);items[8]=new ItemStack(Items.WHEAT);
        var encoded=pattern(h,"minecraft:cake",items,new ItemStack(Items.CAKE));f.module.patterns.setItemDirect(0,encoded);f.port.spatial().refresh();
        var cake=PatternDetailsHelper.decodePattern(encoded,h.getLevel());
        h.assertTrue(f.port.spatial().pushPattern(cake,inputs(cake)),"Cake accepted using actual crafting recipe");
        // Detach the actual source, preserving controller and paid job.
        h.getLevel().setBlock(f.port.getBlockPos().offset(3,0,0),Blocks.AIR.defaultBlockState(),3);
        h.runAfterDelay(20,()->{
            h.assertTrue(!f.port.spatial().online()&&f.port.spatial().activeCrafts()==1,"Disconnected network pauses paid crafting");
            h.getLevel().setBlock(f.port.getBlockPos().offset(3,0,0),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
            h.runAfterDelay(5,()->{
                var energy=GridHelper.getNodeHost(h.getLevel(),f.port.getBlockPos().offset(3,0,0)).getGridNode(Direction.EAST);
                if(energy.getGrid()!=f.port.mainNode().getGrid())GridHelper.createConnection(f.port.mainNode().getNode(),energy);
                // Global test inventories belong to a grid service; splitting/merging grids discards this test-only mount.
                mount(f.port,f.stored,f.refuse);
            });
            h.runAfterDelay(65,()->{
                h.assertTrue(f.stored.get(AEItemKey.of(Items.CAKE))==1&&f.stored.get(AEItemKey.of(Items.BUCKET))==3,"Recipe-defined three buckets and cake return once after power resumes: cake="+f.stored.get(AEItemKey.of(Items.CAKE))+", buckets="+f.stored.get(AEItemKey.of(Items.BUCKET)));h.succeed();
            });
        });
    });}
    @GameTest(template="empty",batch="spatial_energy",timeoutTicks=180)
    public static void consumesExactlyAssemblerEnergyAndPacksPaidWork(GameTestHelper h){setup(h,f->{
        var port=f.port;var level=h.getLevel();var node=port.mainNode().getNode();
        var energyPos=port.getBlockPos().offset(3,0,0);
        for(var connection:new ArrayList<>(node.getConnections()))if(connection.getOtherSide(node).getOwner() instanceof appeng.blockentity.networking.CreativeEnergyCellBlockEntity)connection.destroy();
        level.setBlock(energyPos,AEBlocks.ENERGY_CELL.block().defaultBlockState(),3);
        var energy=(appeng.blockentity.networking.EnergyCellBlockEntity)level.getBlockEntity(energyPos);energy.injectAEPower(1000,Actionable.MODULATE);
        h.runAfterDelay(5,()->GridHelper.createConnection(node,energy.getMainNode().getNode()));
        h.runAfterDelay(45,()->{
            h.assertTrue(port.spatial().online(),"Finite-energy grid is online");
            double before=energy.getAECurrentPower();
            h.assertTrue(port.spatial().pushPattern(f.pattern,inputs(f.pattern)),"Single real craft accepted");
            h.assertTrue(Math.abs(before-energy.getAECurrentPower()-100)<0.00001,"Exactly 100 configured AE consumed, matching unupgraded molecular assembler");
            var box=new net.minecraft.world.phys.AABB(port.getBlockPos()).inflate(1);
            level.destroyBlock(port.getBlockPos(),true);
            var drops=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,box).stream().filter(e->e.getItem().is(AccessPortRegistration.SPATIAL_GEOMETRY.item().get())).toList();
            h.assertTrue(drops.size()==1&&drops.getFirst().getItem().getCount()==1,"Controller with paid work drops one packed item, not an extra empty controller");
            var packed=drops.getFirst().getItem().copy();drops.getFirst().discard();
            level.setBlock(port.getBlockPos(),AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);
            h.assertTrue(BlockItem.updateCustomBlockEntityTag(level,null,port.getBlockPos(),packed),"Ordinary player item data restores paid work");
            var restored=(AccessPortBlockEntity)level.getBlockEntity(port.getBlockPos());
            h.assertTrue(restored.spatial().activeCrafts()==1,"Packed controller retains real paid work exactly once");h.succeed();
        });
    });}
    @GameTest(template="empty",batch="spatial_scheduler",timeoutTicks=110)
    public static void schedulerPreservesModulesAndOnlyChargesMissingCells(GameTestHelper h){
        var port=build(h,8);var level=h.getLevel();var origin=port.getBlockPos();var player=GameTestPlayers.create(h);player.setPos(origin.getCenter());player.getInventory().clearContent();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        try {
            var first=SpatialStructure.cells().getFirst();var missing=origin.offset(first.offset());
            level.setBlock(missing,Blocks.AIR.defaultBlockState(),3);
            h.assertTrue(!SpatialScheduler.build(player,port)&&level.getBlockState(missing).isAir(),"Insufficient materials leave missing shell untouched");
            player.getInventory().setItem(0,new ItemStack(first.block(),1));
            h.assertTrue(SpatialScheduler.build(player,port)&&level.getBlockState(missing).is(first.block())&&player.getInventory().getItem(0).isEmpty(),"Scheduler spends only actual one missing cell");
            h.assertTrue(SpatialStructure.inspect(level,origin).complete(),"Scheduler preserves all 26 configured central modules");
            level.setBlock(missing,Blocks.DIRT.defaultBlockState(),3);player.getInventory().setItem(0,new ItemStack(first.block(),1));
            h.assertTrue(!SpatialScheduler.build(player,port)&&player.getInventory().getItem(0).getCount()==1&&level.getBlockState(missing).is(Blocks.DIRT),"Obstruction never replaced and materials never charged");h.succeed();
        }finally{player.discard();}
    }

    private static List<BuildObstructionNetwork.Update> obstructionPackets(net.minecraft.server.level.ServerPlayer player) {
        var packets = new ArrayList<BuildObstructionNetwork.Update>();
        var channel = (io.netty.channel.embedded.EmbeddedChannel)player.connection.getConnection().channel();
        channel.runPendingTasks();
        Object packet;
        while ((packet = channel.readOutbound()) != null) {
            if (packet instanceof net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket custom
                    && custom.payload() instanceof BuildObstructionNetwork.Update update) packets.add(update);
            io.netty.util.ReferenceCountUtil.release(packet);
        }
        return packets;
    }

    @GameTest(template="empty",batch="build_obstruction_highlight",timeoutTicks=200)
    public static void bothSchedulersHighlightOnlyFirstObstruction(GameTestHelper h) {
        var level=h.getLevel();var origin=h.absolutePos(LOCAL);var player=GameTestPlayers.create(h);
        player.setPos(origin.getCenter());player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        for(int x=(origin.getX()+SpatialStructure.MIN_OFFSET)>>4;x<=(origin.getX()+SpatialStructure.MAX_OFFSET)>>4;x++)for(int z=(origin.getZ()+SpatialStructure.MIN_OFFSET)>>4;z<=(origin.getZ()+SpatialStructure.MAX_OFFSET)>>4;z++)
            level.getChunkSource().updateChunkForced(new net.minecraft.world.level.ChunkPos(x,z),true);
        try {
            for(boolean spatial:new boolean[]{false,true}) {
                var cells=spatial?SpatialStructure.cells():RecursiveTimeEntropyBlueprint.cells().stream()
                        .map(c->new SpatialStructure.Cell(c.offset(),c.block())).toList();
                level.setBlock(origin,(spatial?AccessPortRegistration.SPATIAL_GEOMETRY:AccessPortRegistration.TIME_CUBE)
                        .block().get().defaultBlockState(),3);
                var port=(AccessPortBlockEntity)level.getBlockEntity(origin);
                for(var cell:cells)level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),2);
                var gap=origin.offset(cells.get(0).offset());
                var first=origin.offset(cells.get(1).offset());var second=origin.offset(cells.get(2).offset());
                level.setBlock(gap,Blocks.AIR.defaultBlockState(),2);
                level.setBlock(first,Blocks.DIRT.defaultBlockState(),2);level.setBlock(second,Blocks.STONE.defaultBlockState(),2);
                player.getInventory().clearContent();player.getInventory().setItem(0,new ItemStack(cells.getFirst().block(),1));
                obstructionPackets(player);
                for(int attempt=0;attempt<2;attempt++) {
                    boolean built=spatial?SpatialScheduler.build(player,port):RecursiveTimeEntropyArrayStructure.tryBuild(player,port);
                    var packets=obstructionPackets(player);
                    h.assertTrue(!built&&packets.size()==2&&packets.getFirst().expectedState()==-1,
                            "Each failed attempt clears stale marker and sends only one new position, spatial="+spatial);
                    var update=packets.getLast();var expected=cells.get(attempt+1);
                    h.assertTrue(update.pos().equals(attempt==0?first:second)
                            &&update.dimension().equals(level.dimension().location())
                            &&net.minecraft.world.level.block.Block.stateById(update.expectedState()).is(expected.block()),
                            "Marker identifies actual first obstruction, then next after repair, spatial="+spatial);
                    h.assertTrue(level.getBlockState(gap).isAir()&&player.getInventory().getItem(0).getCount()==1,
                            "Precheck highlights without placing earlier missing cells or charging materials");
                    var buf=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),level.registryAccess());
                    try {
                        BuildObstructionNetwork.Update.CODEC.encode(buf,update);
                        h.assertTrue(BuildObstructionNetwork.Update.CODEC.decode(buf).equals(update),"Marker payload survives network codec");
                    } finally {buf.release();}
                    level.setBlock(update.pos(),expected.block().defaultBlockState(),2);
                }
                h.assertTrue(spatial?SpatialScheduler.build(player,port):RecursiveTimeEntropyArrayStructure.tryBuild(player,port),
                        "Repairing both obstructions lets building proceed");
                var cleared=obstructionPackets(player);
                h.assertTrue(cleared.size()==1&&cleared.getFirst().expectedState()==-1
                        &&player.getInventory().getItem(0).isEmpty(),"Successful build clears marker and charges only actual missing cell");
                for(var cell:cells)level.setBlock(origin.offset(cell.offset()),Blocks.AIR.defaultBlockState(),2);
                level.setBlock(origin,Blocks.AIR.defaultBlockState(),3);
            }
            h.succeed();
        } finally {player.discard();}
    }
    @GameTest(template="empty",batch="spatial_lifecycle",timeoutTicks=200)
    public static void recreatedNodesRetainPatternsAndPaidWork(GameTestHelper h){setup(h,f->{
        var oldModule=f.module.node.getNode();var oldController=f.port.mainNode().getNode();
        h.assertTrue(f.port.spatial().pushPattern(f.pattern,inputs(f.pattern)),"Paid craft accepted before lifecycle restart");
        f.module.onChunkUnloaded();f.module.setRemoved();f.module.clearRemoved();
        f.port.onChunkUnloaded();f.port.setRemoved();f.port.clearRemoved();
        for(var direction:Direction.values())h.getLevel().setBlock(f.port.getBlockPos().relative(direction),AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get().defaultBlockState(),3);
        h.assertTrue(f.module.patterns.getStackInSlot(511).getItem()==goldPattern(h).getItem()&&f.port.spatial().activeCrafts()==1,"Unload retains pattern and paid work");
        h.runAfterDelay(6,()->{
            h.assertTrue(f.module.node.getNode()!=oldModule&&f.port.mainNode().getNode()!=oldController,"Destroyed AE nodes are recreated");
            var energy=GridHelper.getNodeHost(h.getLevel(),f.port.getBlockPos().offset(3,0,0)).getGridNode(Direction.EAST);
            if(energy.getGrid()!=f.module.node.getGrid())GridHelper.createConnection(f.module.node.getNode(),energy);
        });
        h.runAfterDelay(45,()->{
            mount(f.port,f.stored,f.refuse);
            h.assertTrue(f.port.spatial().online()&&f.module.node.getNode().getMaxChannels()==32&&f.module.node.getGrid()==f.port.mainNode().getGrid(),"Recreated nodes rejoin actual 32-channel grid through pattern unit, even with six passive face modules");
            h.runAfterDelay(12,()->{h.assertTrue(f.stored.get(AEItemKey.of(Items.GOLD_INGOT))==9&&f.port.spatial().activeCrafts()==0,"Paid work returns exactly once after node recreation");h.succeed();});
        });
    });}
    @GameTest(template="empty",timeoutTicks=65)
    public static void timePortRetainsSeparateService(GameTestHelper h){
        var pos=new BlockPos(2,2,2);h.setBlock(pos,AccessPortRegistration.TIME_CUBE.block().get());
        h.runAfterDelay(25,()->{
            var port=(AccessPortBlockEntity)h.getBlockEntity(pos);
            h.assertTrue(!port.isSpatialPort()&&port.spatial()==null&&port.mainNode().getNode()!=null,"Existing time port creates its own live node without spatial engine");
            h.assertTrue(port.mainNode().getNode().getService(appeng.api.networking.crafting.ICraftingProvider.class)==null,"Time port gains no spatial crafting provider");
            var tag=port.saveWithoutMetadata(h.getLevel().registryAccess());port.loadWithComponents(tag,h.getLevel().registryAccess());
            h.assertTrue(!port.deviceOnline()&&!port.refreshCubeAnimation(),"Existing incomplete time array remains offline after save/load");h.succeed();
        });
    }
    @GameTest(template="empty",batch="spatial_shared_patterns",timeoutTicks=180)
    public static void allPatternEntriesShareRealSlotsAndRejectChangedMembership(GameTestHelper h){setup(h,f->{
        var level=h.getLevel();var group=SpatialPatternGroup.find(f.module);var modules=group.modules();
        h.assertTrue(group.controller()==f.port&&modules.size()==12,"Twelve pattern modules belong to one actual formed structure");
        var player=GameTestPlayers.create(h);player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setPos(f.module.getBlockPos().getCenter());player.getInventory().clearContent();
        var menus=new ArrayList<SpatialPatternMenu>();
        for(var module:modules){
            var menu=new SpatialPatternMenu(1,player.getInventory(),module);menus.add(menu);
            h.assertTrue(menu.totalSlots()==6144&&menu.moduleCount()==12&&menu.maxRow()==679&&menu.stillValid(player),"Every entry opens one 6144-slot inventory with identical row scroll range");
            menu.clickMenuButton(player,1054);
        }
        var encoded=goldPattern(h);var first=menus.getFirst();var second=menus.getLast();
        first.slots.get(25).set(encoded.copy());first.slots.get(26).set(encoded.copy());
        h.assertTrue(modules.get(0).patterns.getStackInSlot(511).getItem()==encoded.getItem()&&modules.get(1).patterns.getStackInSlot(0).getItem()==encoded.getItem(),"One page crosses physical module boundary 511/512");
        h.assertTrue(ItemStack.isSameItemSameComponents(second.slots.get(25).getItem(),encoded)&&ItemStack.isSameItemSameComponents(second.slots.get(26).getItem(),encoded),"Another entry sees the same two physical patterns");
        second.quickMoveStack(player,26);
        h.assertTrue(first.slots.get(26).getItem().isEmpty()&&modules.get(1).patterns.getStackInSlot(0).isEmpty()&&player.getInventory().countItem(encoded.getItem())==1,"Extraction through another entry removes exactly one shared pattern");
        player.getInventory().clearContent();
        for(int i=0;i<512;i++)modules.get(0).patterns.setItemDirect(i,encoded.copy());
        player.getInventory().setItem(9,encoded.copy());first.quickMoveStack(player,SpatialPatternMenu.VISIBLE);
        h.assertTrue(player.getInventory().getItem(9).isEmpty()&&modules.get(1).patterns.getStackInSlot(0).getItem()==encoded.getItem(),"Shift insertion spills from full first module into next module");
        first.clickMenuButton(player,3);
        h.assertTrue(first.page()==679&&first.slots.get(32).isActive()&&!first.slots.get(33).isActive(),"Last page exposes precisely 33 of the final four rows");
        first.slots.get(32).set(encoded.copy());
        h.assertTrue(modules.getLast().patterns.getStackInSlot(511).getItem()==encoded.getItem(),"Final aggregate slot maps to last real module slot");
        var tag=modules.getLast().saveWithoutMetadata(level.registryAccess());modules.getLast().loadWithComponents(tag,level.registryAccess());
        h.assertTrue(first.slots.get(32).getItem().getItem()==encoded.getItem(),"Existing per-module NBT preserves aggregate final slot");
        var isolatedPos=f.port.getBlockPos().offset(5,0,0);level.setBlock(isolatedPos,AeUnitRegistration.SPACETIME_PATTERN.block().get().defaultBlockState(),3);
        var isolated=(SpatialModuleBlockEntity)level.getBlockEntity(isolatedPos);
        h.assertTrue(new SpatialPatternMenu(2,player.getInventory(),isolated).totalSlots()==0&&!isolated.canOpen(),"Unformed nearby module cannot open or join this structure");
        var removed=modules.get(1);level.destroyBlock(removed.getBlockPos(),true);
        h.assertTrue(!first.stillValid(player)&&!second.stillValid(player),"Removing a member invalidates all old aggregate menus before slots can remap");
        var box=new net.minecraft.world.phys.AABB(removed.getBlockPos()).inflate(.75);
        long dropped=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,box).stream().filter(e->e.getItem().is(encoded.getItem())).mapToLong(e->e.getItem().getCount()).sum();
        h.assertTrue(dropped==1&&modules.get(0).patterns.getStackInSlot(511).getItem()==encoded.getItem(),"Breaking one module drops only its actual pattern; other modules stay intact");
        level.setBlock(removed.getBlockPos(),AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get().defaultBlockState(),3);
        h.runAfterDelay(30,()->{
            try{
                var updated=new SpatialPatternMenu(3,player.getInventory(),f.module);
                h.assertTrue(updated.stillValid(player)&&updated.totalSlots()==5632&&updated.moduleCount()==11&&!first.stillValid(player),"Reformed structure opens new reduced capacity; old snapshot remains invalid");
                h.succeed();
            }finally{player.discard();}
        });
    });}
    @GameTest(template="empty",batch="spatial_motion",timeoutTicks=100)
    public static void approvedMotionMatchesPreviewAndCoversExactShell(GameTestHelper h){
        var definition=SpatialMotion.definition();h.assertTrue(definition.duration()==72&&definition.parts().size()==18,"Approved 72-second 18-part motion installed");
        var cells=new HashSet<BlockPos>();var expected=new HashSet<BlockPos>();for(var cell:SpatialStructure.cells())expected.add(cell.offset());
        var bounds=definition.bounds();
        for(var part:definition.parts()){
            for(var cell:part.cells())h.assertTrue(cells.add(new BlockPos(cell[0],cell[1],cell[2])),"Rigid pieces never share a real cube");
            for(var check:part.checks()){
                var actual=SpatialMotion.pose(part,check.time()).get(new float[16]);
                for(int i=0;i<16;i++)h.assertTrue(Math.abs(actual[i]-check.matrix()[i])<.00004,"Java transform matches confirmed JS preview at "+part.name()+" / "+check.time());
            }
            var first=SpatialMotion.pose(part,0);var last=SpatialMotion.pose(part,72);
            h.assertTrue(first.equals(new org.joml.Matrix4f(),.00004f)&&last.equals(first,.00004f),"Loop closes exactly at its original geometry");
            for(int frame=0;frame<=2160;frame++){
                var pose=SpatialMotion.pose(part,frame/30.0);h.assertTrue(Math.abs(pose.determinant()-1)<.00001,"All parts remain rigid, with no scale or reflection");
                for(var cell:part.cells()){
                    // One sample from each cell over a sparse cycle; all corners at all key checks above.
                    if(frame%90!=0)break;
                    var point=pose.transformPosition(new org.joml.Vector3f(cell[0]+.5f,cell[1]+.5f,cell[2]+.5f));
                    h.assertTrue(point.x>=bounds[0]&&point.y>=bounds[1]&&point.z>=bounds[2]&&point.x<=bounds[3]&&point.y<=bounds[4]&&point.z<=bounds[5],"Animation remains within declared render bounds");
                }
            }
        }
        h.assertTrue(cells.equals(expected)&&cells.size()==3792&&!cells.contains(BlockPos.ZERO),"Only the exact formal shell is animated; central 27 cells are omitted");
        var loop=SpatialMotion.sample(72);for(var pose:loop)h.assertTrue(pose.equals(new org.joml.Matrix4f(),.00004f),"Animation loops without drift");h.succeed();
    }
    @GameTest(template="empty",batch="spatial_motion",timeoutTicks=100)
    public static void motionUsesContinuousPartialTicksAndReusableTransforms(GameTestHelper h){
        var parts=SpatialMotion.definition().parts();var target=new org.joml.Matrix4f();var rotation=new org.joml.Quaternionf();
        double time=24.001,delta=1.0/240;var before=SpatialMotion.sample(time);var after=SpatialMotion.sample(time+delta);int moving=0;
        for(int i=0;i<parts.size();i++){
            var part=parts.get(i);
            h.assertTrue(before.get(i).equals(SpatialMotion.pose(part,time),.000001f),"Frame uses exact partial-tick time, without 30 Hz rounding");
            if(!before.get(i).equals(after.get(i),.000001f))moving++;
            for(var check:part.checks()){
                h.assertTrue(SpatialMotion.pose(part,check.time(),target,rotation)==target,"Transform storage is reused");
                var actual=target.get(new float[16]);for(int j=0;j<16;j++)h.assertTrue(Math.abs(actual[j]-check.matrix()[j])<.00004,"Allocation-free transform matches original approved preview");
            }
            h.assertTrue(SpatialMotion.sample(time+72).get(i).equals(before.get(i),.00001f),"Continuous phase survives loop boundary");
        }
        h.assertTrue(moving>=12,"Active parts advance even within one former 30 Hz sample");
        h.assertTrue(SpatialMotion.loopTime(-1)==0&&SpatialMotion.loopTime(144)==0,"Negative start and full cycles remain stable");h.succeed();
    }
    @GameTest(template="empty",batch="spatial_motion",timeoutTicks=100)
    public static void movingPartsConnectOnlyTheirOwnCoplanarMaterial(GameTestHelper h){
        var materials=new HashMap<BlockPos,net.minecraft.world.level.block.Block>();
        for(var cell:SpatialStructure.cells())materials.put(cell.offset(),cell.block());
        int connected=0,isolatedOtherParts=0;
        for(var part:SpatialMotion.definition().parts()){
            var view=new SpatialPartView(part,materials);var own=new HashSet<BlockPos>();for(var c:part.cells())own.add(new BlockPos(c[0],c[1],c[2]));
            for(var pos:own){
                var state=view.getBlockState(pos);h.assertTrue(state.is(materials.get(pos)),"Baked neighborhood retains formal material");
                for(var face:Direction.values()){
                    var neighbor=pos.relative(face);
                    if(!own.contains(neighbor)&&materials.containsKey(neighbor)){
                        isolatedOtherParts++;h.assertTrue(view.getBlockState(neighbor).isAir(),"Separate moving part never erases a split-end rim");
                    }
                    if(own.contains(neighbor))continue;
                    int mask=ConstraintCubeConnections.mask(view,pos,state,face);if(mask!=0)connected++;
                    var right=ConstraintCubeConnections.right(face);var down=ConstraintCubeConnections.down(face);
                    var edges=new Direction[]{right.getOpposite(),right,down.getOpposite(),down};
                    for(int edge=0;edge<4;edge++){
                        var beside=pos.relative(edges[edge]);
                        boolean joins=own.contains(beside)&&materials.get(beside)==state.getBlock()
                                &&!(own.contains(beside.relative(face))&&materials.get(beside.relative(face))==state.getBlock());
                        h.assertTrue(((mask>>edge)&1)==(joins?1:0),"Same-type exposed faces merge; unlike materials and raised steps preserve borders");
                    }
                }
            }
        }
        h.assertTrue(connected>1000&&isolatedOtherParts>0,"Regression covers actual joined surfaces and actual split boundaries");
        // A complete 3x3 face must erase all four rims and all four inner corner seams, in every UV orientation.
        for(var face:Direction.values()){
            var cells=new ArrayList<int[]>();var grid=new HashMap<BlockPos,net.minecraft.world.level.block.Block>();
            for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++){
                var pos=BlockPos.ZERO.relative(ConstraintCubeConnections.right(face),a).relative(ConstraintCubeConnections.down(face),b);
                cells.add(new int[]{pos.getX(),pos.getY(),pos.getZ()});grid.put(pos,Blocks.QUARTZ_BLOCK);
            }
            var part=new SpatialMotion.Part("test",cells.toArray(int[][]::new),new double[3],new SpatialMotion.Key[0],new SpatialMotion.Check[0]);
            var view=new SpatialPartView(part,grid);
            h.assertTrue(ConstraintCubeConnections.mask(view,BlockPos.ZERO,Blocks.QUARTZ_BLOCK.defaultBlockState(),face)==255,"Complete face removes internal edges and corners for "+face);
        }
        h.succeed();
    }
    @GameTest(template="empty",batch="spatial_filter",timeoutTicks=180)
    public static void searchMapsRealOutputSlotsAndSynchronizesRunningCount(GameTestHelper h){setup(h,f->{
        var player=GameTestPlayers.create(h);player.setPos(f.module.getBlockPos().getCenter());player.getInventory().clearContent();
        try{
            var menu=(SpatialPatternMenu)f.module.createMenu(5,player.getInventory(),player);
            h.assertTrue(menu!=null&&menu.slots.size()==72,"Formed module opens reference-style 36 pattern plus 36 player slots");
            menu.setView(player,"gold_ingot",false);
            h.assertTrue(menu.matchedSlots()==1&&ItemStack.matches(menu.slots.getFirst().getItem(),f.module.patterns.getStackInSlot(511)),"Search finds the recipe output across all module slots");
            var localized=java.util.Set.of(ResourceLocation.parse("minecraft:gold_ingot"));
            var payload=new SpatialPatternNetwork.View(5,"金锭",false,java.util.List.copyOf(localized));
            var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
            try{
                SpatialPatternNetwork.View.CODEC.encode(buffer,payload);
                var decoded=SpatialPatternNetwork.View.CODEC.decode(buffer);h.assertTrue(decoded.equals(payload),"Localized query and item IDs survive actual network codec");
                menu.setView(player,decoded.query(),decoded.hideEmpty(),java.util.Set.copyOf(decoded.localizedItems()));
                h.assertTrue(menu.matchedSlots()==1&&menu.slots.getFirst().hasItem(),"Localized Chinese query still maps to actual recipe output slot");
            }finally{buffer.release();}
            menu.quickMoveStack(player,0);menu.broadcastChanges();
            h.assertTrue(menu.matchedSlots()==0&&f.module.patterns.getStackInSlot(511).isEmpty()&&player.getInventory().countItem(f.pattern.getDefinition().toStack().getItem())==1,"Filtered extraction addresses real slot and refreshes without duplication");
            menu.setView(player,"",true);h.assertTrue(menu.matchedSlots()==0,"Hide-empty view has no invented slots");
            player.getInventory().setItem(9,goldPattern(h));menu.quickMoveStack(player,SpatialPatternMenu.VISIBLE);menu.broadcastChanges();
            h.assertTrue(menu.matchedSlots()==1&&menu.slots.getFirst().hasItem(),"Shift insertion targets combined inventory even with an empty filtered view");
            menu.setView(player,"",false);h.assertTrue(menu.totalSlots()==6144&&menu.matchedSlots()==6144,"Clearing filters restores full real capacity");
            var supplied=inputs(f.pattern);long accepted=f.port.spatial().pushCopies(f.pattern,supplied,1_000_000);
            menu.broadcastChanges();h.assertTrue(accepted>65535&&menu.active()==accepted,"Running count carries actual long value across 16-bit sync fields");
            h.assertTrue(!menu.clickMenuButton(player,32767),"Out-of-range scrollbar requests are rejected");h.succeed();
        }finally{player.discard();}
    });}
    @GameTest(template="empty",batch="spatial_visual_state",timeoutTicks=180)
    public static void formedVisualSyncPreservesCoreAndRestoresOnStructureLoss(GameTestHelper h){setup(h,f->{
        var level=h.getLevel();long start=f.port.spatialVisualStart();
        h.assertTrue(f.port.spatialVisualFormed()&&start>=0,"Server synchronizes formed visual flag and shared start tick");
        var tag=f.port.getUpdateTag(level.registryAccess());
        h.assertTrue(tag.getBoolean("SpatialVisualFormed")&&tag.getLong("SpatialVisualStart")==start&&!tag.contains("SpatialWork")&&!tag.contains("SpatialReturns"),"Visual update never transmits task or inventory NBT");
        h.assertTrue(corePositions(f.port.getBlockPos()).stream().allMatch(p->!level.getBlockState(p).isAir())&&level.getBlockEntity(f.port.getBlockPos())==f.port,"All 27 actual core blocks survive visual hiding");
        var pos=f.module.getBlockPos();var state=f.module.getBlockState();level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
        h.runAfterDelay(25,()->{
            h.assertTrue(!f.port.spatialVisualFormed()&&!f.port.getUpdateTag(level.registryAccess()).getBoolean("SpatialVisualFormed"),"Structure loss restores stationary visuals on clients");
            level.setBlock(pos,state,3);
            h.runAfterDelay(30,()->{
                h.assertTrue(f.port.spatialVisualFormed()&&f.port.spatialVisualStart()>start,"Reformation starts a new shared animation");h.succeed();
            });
        });
    });}

}
