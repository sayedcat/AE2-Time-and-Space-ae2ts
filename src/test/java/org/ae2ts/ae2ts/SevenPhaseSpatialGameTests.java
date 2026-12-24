package org.ae2ts.ae2ts;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.spatial.*;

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
public final class SevenPhaseSpatialGameTests {
    @GameTest(template="empty",timeoutTicks=240)
    public static void actualTopologyFramesInventoriesAndStaticVisuals(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(2,80,2));
        for(int x=(origin.getX()-47)>>4;x<=(origin.getX()+47)>>4;x++)
            for(int z=(origin.getZ()-34)>>4;z<=(origin.getZ()+34)>>4;z++){
                level.getChunkSource().updateChunkForced(new net.minecraft.world.level.ChunkPos(x,z),true);level.getChunk(x,z);
            }
        h.assertTrue(SpatialStructure.cells().size()==31685,"Approved seven-phase shell has 31685 real blocks");
        h.assertTrue(SpatialStructure.patternOffsets().size()==68&&SpatialStructure.optionalCells().size()==44,"Both cube edge frames have exact unique counts");
        h.assertTrue(SpatialStructure.referenceGroundHeight()==47&&!SpatialStructure.withinBounds(new BlockPos(0,0,35)),"Noncubic bounds and ground reference");
        level.setBlock(origin,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);
        for(var cell:SpatialStructure.constructionCells())level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),2);
        var port=(AccessPortBlockEntity)level.getBlockEntity(origin);
        h.assertTrue(SpatialStructure.shell(level,origin),"Actual full-size topology validates");
        var base=SpatialStructure.inspect(level,origin);
        h.assertTrue(base.complete()&&base.patterns()==68&&base.slots()==34816&&base.parallel()==100000000L,"Mandatory frame supplies actual base capacity without optional frame");
        var target=origin.offset(SpatialStructure.patternOffsets().getFirst());
        level.setBlock(target,Blocks.AIR.defaultBlockState(),3);
        h.assertTrue(!SpatialStructure.inspect(level,origin).complete(),"Missing mandatory corner rejects formation");
        level.setBlock(target,AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get().defaultBlockState(),3);
        h.assertTrue(!SpatialStructure.inspect(level,origin).complete(),"Assembly cannot substitute mandatory pattern unit");
        level.setBlock(target,AeUnitRegistration.SPACETIME_PATTERN.block().get().defaultBlockState(),3);
        var optional=SpatialStructure.optionalCells();
        for(var cell:optional)level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),3);
        var upgraded=SpatialStructure.inspect(level,origin);
        h.assertTrue(upgraded.complete()&&upgraded.assemblers()==8&&upgraded.parallel()==2100000000L,"Complete optional frame enables eight corner units");
        var edge=optional.stream().filter(c->c.block()==ConstraintCubeRegistration.TIME.get()).findFirst().orElseThrow();
        level.setBlock(origin.offset(edge.offset()),Blocks.AIR.defaultBlockState(),3);
        h.assertTrue(SpatialStructure.inspect(level,origin).complete()&&SpatialStructure.inspect(level,origin).assemblers()==0,"Incomplete optional frame removes upgrade but preserves base");
        level.setBlock(origin.offset(edge.offset()),edge.block().defaultBlockState(),3);
        var shellCell=SpatialStructure.cells().getFirst();
        level.setBlock(origin.offset(shellCell.offset()),Blocks.AIR.defaultBlockState(),2);
        h.assertTrue(!SpatialStructure.shell(level,origin),"Missing outer phase rejects shell");
        level.setBlock(origin.offset(shellCell.offset()),shellCell.block().defaultBlockState(),2);
        h.runAfterDelay(45,()->{
            port.spatial().invalidate();port.spatial().refresh();
            h.assertTrue(port.spatial().formed(),"Real engine forms after normal module tick initialization");
            var module=(SpatialModuleBlockEntity)level.getBlockEntity(target);
            var group=SpatialPatternGroup.find(module);
            h.assertTrue(group.controller()==port&&group.modules().size()==68&&group.inventory().size()==34816&&group.intact(),"Far frame corner discovers port and combines all real inventories");
            var player=GameTestPlayers.create(h);player.setPos(target.getCenter());
            try{
                var menu=new SpatialPatternMenu(1,player.getInventory(),module);
                menu.setData(1,(short)34816);menu.setData(3,(short)34816);
                h.assertTrue(menu.totalSlots()==34816&&menu.matchedSlots()==34816&&menu.maxRow()==3865,"All 34816 slots survive signed-short menu synchronization and remain scrollable");
            }finally{player.discard();}
            module.patterns.setItemDirect(511,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND));
            h.assertTrue(group.inventory().getStackInSlot(511).is(net.minecraft.world.item.Items.DIAMOND),"Group directly accesses module slot 511 without copying");
            port.spatial().tick();h.assertTrue(port.spatialVisualFormed(),"Formed array synchronizes the new effects-only visual state");
            port.spatial().tick();h.assertTrue(port.getUpdateTag(level.registryAccess()).getBoolean("SpatialVisualFormed"),"Server publishes the new effect without moving shell blocks");
            h.succeed();
        });
    }
    @GameTest(template="empty",batch="seven_scheduler",timeoutTicks=120)
    public static void schedulerOnlyConsumesMissingBlocksAndPreservesPatterns(GameTestHelper h){
        var port=build(h);var level=h.getLevel();var origin=port.getBlockPos();
        var player=GameTestPlayers.create(h);player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setPos(origin.getCenter());player.getInventory().clearContent();
        try{
            var module=(SpatialModuleBlockEntity)level.getBlockEntity(origin.offset(SpatialStructure.patternOffsets().getFirst()));
            module.patterns.setItemDirect(511,new ItemStack(Items.DIAMOND));
            var cell=SpatialStructure.cells().getFirst();var missing=origin.offset(cell.offset());
            level.setBlock(missing,Blocks.AIR.defaultBlockState(),3);player.getInventory().setItem(0,new ItemStack(cell.block()));
            h.assertTrue(SpatialAccess.mayEdit(player,origin)&&SpatialAccess.mayEdit(player,missing),"Test player can edit controller and missing cell");
            var mismatches=SpatialStructure.constructionCells().stream().filter(c->!level.getBlockState(origin.offset(c.offset())).is(c.block())).toList();
            h.assertTrue(mismatches.size()==1,"Exactly one missing construction cell before scheduler: "+mismatches.size()+" first="+mismatches.stream().limit(3).toList());
            boolean built=SpatialScheduler.build(player,port);
            h.assertTrue(built&&player.getInventory().getItem(0).isEmpty(),"Only one missing outer block is charged: built="+built+" inventory="+player.getInventory().getItem(0)+" state="+level.getBlockState(missing));
            h.assertTrue(module.patterns.getStackInSlot(511).is(Items.DIAMOND),"Existing mandatory pattern inventory remains untouched");
            var pattern=origin.offset(SpatialStructure.patternOffsets().getLast());
            level.setBlock(pattern,Blocks.AIR.defaultBlockState(),3);player.getInventory().setItem(0,new ItemStack(AeUnitRegistration.SPACETIME_PATTERN.block().get()));
            h.assertTrue(SpatialScheduler.build(player,port)&&player.getInventory().getItem(0).isEmpty()&&SpatialStructure.inspect(level,origin).complete(),"Scheduler also builds and charges missing mandatory pattern block");
            level.setBlock(missing,Blocks.DIRT.defaultBlockState(),3);player.getInventory().setItem(0,new ItemStack(cell.block()));
            h.assertTrue(!SpatialScheduler.build(player,port)&&player.getInventory().getItem(0).getCount()==1&&level.getBlockState(missing).is(Blocks.DIRT),"Obstruction preserves block and materials");
            h.succeed();
        }finally{player.discard();}
    }
    private static final BlockPos LOCAL=new BlockPos(2,80,2);
    private static int fixtureNumber;
    private record Fixture(AccessPortBlockEntity port,SpatialModuleBlockEntity module,IPatternDetails pattern,KeyCounter stored,boolean[] refuse){}
    private static AccessPortBlockEntity build(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(LOCAL.offset(512*(++fixtureNumber),0,0));
        for(int x=(origin.getX()-47)>>4;x<=(origin.getX()+47)>>4;x++)for(int z=(origin.getZ()-34)>>4;z<=(origin.getZ()+34)>>4;z++){
            level.getChunkSource().updateChunkForced(new net.minecraft.world.level.ChunkPos(x,z),true);level.getChunk(x,z);
        }
        level.setBlock(origin,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);
        for(var cell:SpatialStructure.constructionCells())level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),2);
        for(var cell:SpatialStructure.optionalCells())level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),3);
        return (AccessPortBlockEntity)level.getBlockEntity(origin);
    }
    private static ItemStack pattern(GameTestHelper h,String id,ItemStack[] input,ItemStack output){
        @SuppressWarnings("unchecked") var recipe=(RecipeHolder<CraftingRecipe>)(Object)h.getLevel().getRecipeManager().byKey(ResourceLocation.parse(id)).orElseThrow();
        return PatternDetailsHelper.encodeCraftingPattern(recipe,input,output,false,false);
    }
    private static ItemStack goldPattern(GameTestHelper h){var items=new ItemStack[9];Arrays.fill(items,ItemStack.EMPTY);items[0]=new ItemStack(Items.GOLD_BLOCK);return pattern(h,"minecraft:gold_ingot_from_gold_block",items,new ItemStack(Items.GOLD_INGOT,9));}
    private static void setup(GameTestHelper h,java.util.function.Consumer<Fixture> ready){
        var port=build(h);var level=h.getLevel();var origin=port.getBlockPos();
        var pos=SpatialStructure.patternOffsets().stream().map(origin::offset).filter(p->level.getBlockEntity(p) instanceof SpatialModuleBlockEntity be&&be.isPattern()).findFirst().orElseThrow();
        var module=(SpatialModuleBlockEntity)level.getBlockEntity(pos);var encoded=goldPattern(h);module.patterns.setItemDirect(511,encoded);
        var energyPos=origin.offset(4,0,0);level.setBlock(energyPos,AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        level.setBlock(origin.offset(4,0,1),AEBlocks.CRAFTING_STORAGE_64K.block().defaultBlockState(),3);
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
    @GameTest(template="empty",batch="seven_realCraftingBackpressurePauseAndPersistence",timeoutTicks=300)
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
    @GameTest(template="empty",batch="seven_consumesExactlyAssemblerEnergyAndPacksPaidWork",timeoutTicks=300)
    public static void consumesExactlyAssemblerEnergyAndPacksPaidWork(GameTestHelper h){setup(h,f->{
        var port=f.port;var level=h.getLevel();var node=port.mainNode().getNode();
        var energyPos=port.getBlockPos().offset(4,0,0);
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
}



