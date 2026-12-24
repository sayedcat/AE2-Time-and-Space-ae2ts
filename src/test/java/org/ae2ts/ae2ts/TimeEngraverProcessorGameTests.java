package org.ae2ts.ae2ts;

import appeng.core.definitions.AEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import appeng.api.util.AECableType;
import org.ae2ts.ae2ts.engraver.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeEngraverProcessorGameTests {
    private static final String[][] RECIPES={
        {"engineering_processor","minecraft:diamond_block","ae2:engineering_processor","9",""},
        {"calculation_processor","ae2:quartz_block","ae2:calculation_processor","4",""},
        {"logic_processor","minecraft:gold_block","ae2:logic_processor","9",""},
        {"concurrent_processor","extendedae:entro_block","extendedae:concurrent_processor","4","extendedae"},
        {"quantum_processor","advanced_ae:quantum_alloy_block","advanced_ae:quantum_processor","9","advanced_ae"},
        {"overload_processor","ae2cs:charged_overload_crystal_block","ae2lt:overload_processor","4","ae2lt,ae2cs"},
        {"resonating_processor","ae2cs:resonating_crystal_block","ae2cs:resonating_processor","9","ae2cs"},
        {"simple_processor","minecraft:quartz_block","ae2cs:simple_processor","4","ae2cs"},
        {"omni_link_processor","ae2omnicells:ender_ingot_block","ae2omnicells:omni_link_processor","9","ae2omnicells"},
        {"complex_link_processor","ae2omnicells:netherite_scrap_block","ae2omnicells:complex_link_processor","9","ae2omnicells"},
        {"multidimensional_expansion_processor","ae2omnicells:singularity_block","ae2omnicells:multidimensional_expansion_processor","9","ae2omnicells"},
        {"accumulation_processor","megacells:sky_steel_block","megacells:accumulation_processor","9","megacells"},
        {"energy_processor","appflux:charged_redstone_block","appflux:energy_processor","9","appflux"}
    };
    private static void work(GameTestHelper h,TimeEngraverBlockEntity be,int ticks) {
        for(int i=0;i<ticks;i++)TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void blockRatiosOptionalLoadingAndFullBatchProcessing(GameTestHelper h) {
        var pos=new BlockPos(2,1,1);h.setBlock(pos,TimeEngraverRegistration.BLOCK.get());
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.runAtTickTime(40,()->{
            var be=(TimeEngraverBlockEntity)h.getBlockEntity(pos);var inv=be.inventory();int expected=0;
            var front=be.getBlockState().getValue(TimeEngraverBlock.FACING);
            h.assertTrue(be.getCableConnectionType(front)==AECableType.NONE && be.getCableConnectionType(front.getOpposite())==AECableType.COVERED,"Processor machine rear must connect while the front stays blocked");
            h.assertTrue(be.getGridNode(front)==null && be.getGridNode(front.getOpposite())!=null,"Processor machine must expose its AE node at the rear only among front and back");
            var manager=h.getLevel().getRecipeManager();
            for(var row:RECIPES) {
                boolean loaded=row[4].isEmpty() || java.util.Arrays.stream(row[4].split(",")).allMatch(id->ModList.get().isLoaded(id));
                var holder=manager.byKey(ResourceLocation.parse("ae2ts:time_engraving/"+row[0]));
                h.assertTrue(holder.isPresent()==loaded,"Recipe follows optional mod presence: "+row[0]);
                if(!loaded)continue;expected++;
                var recipe=(TimeEngravingRecipe)holder.orElseThrow().value();
                var input=BuiltInRegistries.ITEM.get(ResourceLocation.parse(row[1]));
                var output=BuiltInRegistries.ITEM.get(ResourceLocation.parse(row[2]));int ratio=Integer.parseInt(row[3]);
                h.assertTrue(input!=Items.AIR && output!=Items.AIR && recipe.ingredient().test(new ItemStack(input)) && recipe.result().is(output) && recipe.result().getCount()==ratio && recipe.ticks()==160,"Exact block, output ratio and duration: "+row[0]);
                if(row[0].equals("time_processor"))h.assertTrue(!recipe.ingredient().test(new ItemStack(Ae2ts.TIME_CRYSTAL_BLOCK_ITEM.get())) && !recipe.ingredient().test(new ItemStack(Item.ModItem.TIME_INFUSED_CIRCUIT.get())),"Time processors require injected blocks rather than untreated blocks or circuits");
                inv.setStackInSlot(0,new ItemStack(input,2049));inv.setStackInSlot(1,ItemStack.EMPTY);
                work(h,be,159);
                h.assertTrue(inv.getStackInSlot(1).isEmpty() && be.data.get(0)==159 && be.data.get(2)==2048,"No early output for full processor batch");
                work(h,be,1);
                h.assertTrue(inv.getStackInSlot(0).getCount()==1 && inv.getStackInSlot(1).is(output) && inv.getStackInSlot(1).getCount()==2048*ratio,"2048 input blocks produce exact multiplied processors");
                work(h,be,160);
                h.assertTrue(inv.getStackInSlot(0).isEmpty() && inv.getStackInSlot(1).getCount()==2049*ratio,"Remaining block processes in its own task");
                inv.setStackInSlot(0,new ItemStack(input,2048));inv.setStackInSlot(1,new ItemStack(output,65536-2048*ratio+1));
                work(h,be,160);
                h.assertTrue(be.data.get(3)==3 && be.data.get(0)==0 && inv.getStackInSlot(0).getCount()==2048,"Multiplied output must respect 65536 capacity");
                inv.setStackInSlot(0,ItemStack.EMPTY);inv.setStackInSlot(1,ItemStack.EMPTY);
            }
            h.assertTrue(manager.getAllRecipesFor(TimeEngraverRegistration.RECIPE_TYPE.get()).size()==expected,"Exactly the available processor recipes must load");h.succeed();
        });
    }
}
