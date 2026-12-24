package org.ae2ts.ae2ts;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.assembly.*;
import org.ae2ts.ae2ts.machine.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class AssemblyBoardsGameTests {
    static BatchRecipe recipe(GameTestHelper h,String id){return (BatchRecipe)h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("ae2ts:progression/"+id)).orElseThrow().value();}
    static void tick(GameTestHelper h,SpacetimeAssemblyBlockEntity be,int count){for(int i=0;i<count;i++)SpacetimeAssemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    static void charge(SpacetimeAssemblyBlockEntity be){var tag=new CompoundTag();tag.putDouble("StoredEnergyFE",be.energyBuffer().getMaxEnergyStored());be.energyBuffer().load(tag);}
    static void fill(SpacetimeAssemblyBlockEntity be,BatchRecipe r){for(int i=0;i<14;i++)be.inventory().setStackInSlot(i,ItemStack.EMPTY);for(int i=0;i<r.inputs().size();i++)be.inventory().setStackInSlot(i,r.inputs().get(i).ingredient().getItems()[0].copyWithCount(r.inputs().get(i).count()));}
    @GameTest(template="empty",timeoutTicks=80)
    public static void threeAssemblyRecipesExactOutputCostsAndPersistence(GameTestHelper h){
        var pos=new BlockPos(2,1,1);h.setBlock(pos,SpacetimeAssemblyRegistration.BLOCK.get());
        var be=(SpacetimeAssemblyBlockEntity)h.getBlockEntity(pos);
        for(String id:List.of("i04","l02","e01")){
            var r=recipe(h,id);h.assertTrue(r.machine().equals("assembly")&&r.time()==0,"Assembly stage with original zero time fee: "+id);
            if(!id.equals("e01")){
                String block=id.equals("i04")?"ae2ts:spatial_crystal_block":"ae2ts:lux_crystal_block";
                var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse(block));
                h.assertTrue(r.inputs().size()==1&&r.inputs().getFirst().count()==1&&r.inputs().getFirst().ingredient().test(new ItemStack(item))&&r.result().getCount()==9&&r.ticks()==80&&r.energy()==10240,"One crystal block makes nine boards: "+id);
            }else{
                var expected=Map.of("ae2ts:optical_circuit_board",16,"ae2ts:spatial_circuit_board",16,"ae2ts:time_processor",16,"minecraft:redstone",16);
                h.assertTrue(r.inputs().size()==4&&r.result().getCount()==16&&r.ticks()==160&&r.energy()==163840,"Topology parameters unchanged");
                for(var in:r.inputs())h.assertTrue(expected.get(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(in.ingredient().getItems()[0].getItem()).toString())==in.count(),"Original topological materials retained");
            }
            fill(be,r);charge(be);double initial=be.energyBuffer().storedFE();
            tick(h,be,r.ticks()/2);var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());be.loadWithComponents(saved,h.getLevel().registryAccess());
            tick(h,be,r.ticks()/2-1);h.assertTrue(be.inventory().getStackInSlot(9).isEmpty(),"No early output: "+id);
            tick(h,be,1);h.assertTrue(ItemStack.matches(be.inventory().getStackInSlot(9),r.result()),"Exact result after NBT: "+id);
            for(int i=0;i<9;i++)h.assertTrue(be.inventory().getStackInSlot(i).isEmpty(),"Only exact recipe inputs consumed: "+id);
            h.assertTrue(Math.abs(initial-be.energyBuffer().storedFE()-r.energy())<0.0001,"Exact original energy cost: "+id);
            fill(be,r);charge(be);be.inventory().setStackInSlot(9,r.result().copyWithCount(65536-r.result().getCount()+1));
            tick(h,be,r.ticks());h.assertTrue(be.inventory().getStackInSlot(0).getCount()==r.inputs().getFirst().count()&&be.energyBuffer().storedFE()==be.energyBuffer().getMaxEnergyStored(),"One output space short blocks spending: "+id);
            if(id.equals("e01")){
                fill(be,r);charge(be);be.inventory().getStackInSlot(0).shrink(1);tick(h,be,r.ticks());
                h.assertTrue(be.inventory().getStackInSlot(9).isEmpty()&&be.energyBuffer().storedFE()==be.energyBuffer().getMaxEnergyStored(),"Missing topology ingredient blocks spending");
            }
        }
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void assemblyBootstrapNoLongerRequiresItsOwnStage(GameTestHelper h){
        var r=recipe(h,"e21");
        var names=r.inputs().stream().flatMap(in->Arrays.stream(in.ingredient().getItems())).map(st->net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()).toString()).toList();
        h.assertTrue(r.machine().equals("engraver")&&names.contains("ae2:pattern_provider")&&!names.contains("ae2ts:spacetime_pattern_unit"),"First assembly uses native AE pattern provider");
        h.assertTrue(r.inputs().get(1).count()==1,"Replacement preserves one provider");
        var batch=h.getLevel().getRecipeManager().getAllRecipesFor(BatchRegistration.TYPE.get());
        var byOutput=new HashMap<net.minecraft.world.item.Item,List<BatchRecipe>>();for(var row:batch)byOutput.computeIfAbsent(row.value().result().getItem(),k->new ArrayList<>()).add(row.value());
        checkBootstrap(h,r,byOutput,new HashSet<>());
        h.succeed();
    }
    static void checkBootstrap(GameTestHelper h,BatchRecipe r,Map<net.minecraft.world.item.Item,List<BatchRecipe>> producers,Set<net.minecraft.world.item.Item> visited){
        h.assertTrue(!r.machine().equals("assembly"),"Bootstrap dependency must precede assembly: "+r.result());
        if(!visited.add(r.result().getItem()))return;
        for(var in:r.inputs())for(var item:in.ingredient().getItems()){
            var routes=producers.getOrDefault(item.getItem(),List.of());
            if(routes.isEmpty())continue;
            var earlier=routes.stream().filter(dep->!dep.machine().equals("assembly")).findFirst();
            h.assertTrue(earlier.isPresent(),"Bootstrap needs a route before assembly: "+item);
            checkBootstrap(h,earlier.orElseThrow(),producers,visited);
        }
    }
}
