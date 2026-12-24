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
        var port=SpatialEntropyGameTests.build(h,assemblers);var level=h.getLevel();var origin=port.getBlockPos();
        if(matter!=0)throw new IllegalArgumentException("Retired matter route");
        var module=(SpatialModuleBlockEntity)java.util.stream.IntStream.range(0,27).mapToObj(i->origin.offset(i/9-1,i/3%3-1,i%3-1))
            .map(level::getBlockEntity).filter(be->be instanceof SpatialModuleBlockEntity m&&m.isPattern()).findFirst().orElseThrow();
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
