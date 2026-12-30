package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.*;
import appeng.api.crafting.*;
import appeng.api.networking.*;
import appeng.api.networking.security.*;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.*;
import appeng.api.storage.*;
import appeng.core.definitions.AEBlocks;
import appeng.crafting.CraftingPlan;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.me.service.CraftingService;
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
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.crafting.amount.*;

public final class EquivalentMatterGameTests {
    private static int fixtureIndex;
    static final class AmountHost extends net.minecraft.world.level.block.entity.BlockEntity implements ISubMenuHost,IActionHost {
        final AccessPortBlockEntity port;int returned;
        AmountHost(AccessPortBlockEntity port){super(AccessPortRegistration.ENTITY.get(),port.getBlockPos(),port.getBlockState());this.port=port;setLevel(port.getLevel());}
        public IGridNode getActionableNode(){return port.getActionableNode();}
        public ItemStack getMainMenuIcon(){return new ItemStack(Items.CHEST);}
        public void returnToMainMenu(net.minecraft.world.entity.player.Player player,appeng.menu.ISubMenu sub){returned++;player.containerMenu=player.inventoryMenu;}
    }
    record Fixture(AccessPortBlockEntity port,SpatialModuleBlockEntity module,KeyCounter stock,boolean[] refuse){
        IGrid grid(){return port.mainNode().getGrid();}
        boolean order(Item item,long n){return EquivalentMatter.order(grid(),IActionSource.empty(),port.getLevel(),AEItemKey.of(item),ExactCount.of(n));}
        IPatternDetails publish(ItemStack stack){module.patterns.setItemDirect(module.patterns.getStackInSlot(0).isEmpty()?0:1,stack);port.spatial().refresh();return PatternDetailsHelper.decodePattern(stack,port.getLevel());}
    }
    static void setup(GameTestHelper h,int matter,java.util.function.Consumer<Fixture> action){
        setup(h,matter,7,action);
    }
    static void setup(GameTestHelper h,int matter,int assemblers,java.util.function.Consumer<Fixture> action){
        setup(h,matter,assemblers,true,action);
    }
    static void setup(GameTestHelper h,int matter,int assemblers,boolean cpu,java.util.function.Consumer<Fixture> action){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(2+256*fixtureIndex++,80,2));
        if(matter!=0)throw new IllegalArgumentException("Retired matter route");
        for(int x=(origin.getX()+SpatialStructure.MIN_OFFSET)>>4;x<=(origin.getX()+SpatialStructure.MAX_OFFSET)>>4;x++)
            for(int z=(origin.getZ()+SpatialStructure.MIN_Z)>>4;z<=(origin.getZ()+SpatialStructure.MAX_Z)>>4;z++){
                level.getChunkSource().updateChunkForced(new net.minecraft.world.level.ChunkPos(x,z),true);
                level.getChunk(x,z);
            }
        level.setBlock(origin,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);
        for(var cell:SpatialStructure.constructionCells())level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),2);
        int remaining=assemblers;
        for(var cell:SpatialStructure.optionalCells()){
            var block=cell.block();
            if(block==AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get() && remaining--<=0)block=ConstraintCubeRegistration.TIME.get();
            level.setBlock(origin.offset(cell.offset()),block.defaultBlockState(),2);
        }
        var port=(AccessPortBlockEntity)level.getBlockEntity(origin);
        var module=(SpatialModuleBlockEntity)level.getBlockEntity(origin.offset(SpatialStructure.patternOffsets().getFirst()));
        level.setBlock(origin.offset(3,0,0),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        if(cpu)level.setBlock(origin.offset(3,0,1),AEBlocks.CRAFTING_STORAGE_64K.block().defaultBlockState(),3);
        h.runAtTickTime(20,()->GridHelper.createConnection(port.mainNode().getNode(),GridHelper.getNodeHost(level,origin.offset(3,0,0)).getGridNode(Direction.EAST)));
        h.runAtTickTime(70,()->{
            var stock=new KeyCounter();var refuse=new boolean[1];
            port.mainNode().getGrid().getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Equivalent material test");}
                public long insert(AEKey k,long n,Actionable mode,IActionSource source){long accepted=refuse[0]?0:Math.min(n,Long.MAX_VALUE-stock.get(k));if(mode==Actionable.MODULATE)stock.add(k,accepted);return accepted;}
                public long extract(AEKey k,long n,Actionable mode,IActionSource source){long got=Math.min(n,stock.get(k));if(mode==Actionable.MODULATE)stock.remove(k,got);return got;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
            }));
            h.assertTrue(port.spatial().online(),"Actual full-size spatial structure is online");action.accept(new Fixture(port,module,stock,refuse));
        });
    }
    @SuppressWarnings("unchecked")
    static ItemStack craft(GameTestHelper h,String id,ItemStack[] items,ItemStack output){
        return PatternDetailsHelper.encodeCraftingPattern((RecipeHolder<CraftingRecipe>)(Object)h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("minecraft:"+id)).orElseThrow(),items,output,false,false);
    }
    static ItemStack[] slots(){var a=new ItemStack[9];Arrays.fill(a,ItemStack.EMPTY);return a;}
    static ItemStack gold(GameTestHelper h){var a=slots();a[0]=new ItemStack(Items.GOLD_BLOCK);return craft(h,"gold_ingot_from_gold_block",a,new ItemStack(Items.GOLD_INGOT,9));}
    static ItemStack cake(GameTestHelper h){var a=slots();a[0]=a[1]=a[2]=new ItemStack(Items.MILK_BUCKET);a[3]=a[5]=new ItemStack(Items.SUGAR);a[4]=new ItemStack(Items.EGG);a[6]=a[7]=a[8]=new ItemStack(Items.WHEAT);return craft(h,"cake",a,new ItemStack(Items.CAKE));}
    static CraftingCPUCluster cpu(Fixture f){return (CraftingCPUCluster)f.grid().getCraftingService().getCpus().iterator().next();}
}
