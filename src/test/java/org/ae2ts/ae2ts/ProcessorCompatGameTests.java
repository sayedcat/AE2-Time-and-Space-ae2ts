package org.ae2ts.ae2ts;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.engraver.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class ProcessorCompatGameTests {
    private static final String[][] ROWS={
        {"simple_processor","minecraft:quartz_block","ae2cs:simple_processor","4","ae2cs"},
        {"omni_link_processor","ae2omnicells:ender_ingot_block","ae2omnicells:omni_link_processor","9","ae2omnicells"},
        {"complex_link_processor","ae2omnicells:netherite_scrap_block","ae2omnicells:complex_link_processor","9","ae2omnicells"},
        {"multidimensional_expansion_processor","ae2omnicells:singularity_block","ae2omnicells:multidimensional_expansion_processor","9","ae2omnicells"},
        {"accumulation_processor","megacells:sky_steel_block","megacells:accumulation_processor","9","megacells"},
        {"energy_processor","appflux:charged_redstone_block","appflux:energy_processor","9","appflux"},
        {"overload_processor","ae2cs:charged_overload_crystal_block","ae2lt:overload_processor","4","ae2lt,ae2cs"}
    };
    private static void energy(TimeEngraverBlockEntity be){var tag=new CompoundTag();tag.putDouble("StoredEnergyFE",16_000_000);be.energyBuffer().load(tag);}
    private static void work(GameTestHelper h,TimeEngraverBlockEntity be,int ticks){for(int i=0;i<ticks;i++)TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    @GameTest(template="empty",timeoutTicks=120)
    public static void actualOptionalRecipesFullBatchesEnergyAndNbt(GameTestHelper h){
        var pos=new BlockPos(2,1,1);h.setBlock(pos,TimeEngraverRegistration.BLOCK.get());
        var be=(TimeEngraverBlockEntity)h.getBlockEntity(pos);var inv=be.inventory();
        for(var row:ROWS){
            boolean loaded=Arrays.stream(row[4].split(",")).allMatch(id->ModList.get().isLoaded(id));
            var holder=h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("ae2ts:time_engraving/"+row[0]));
            h.assertTrue(holder.isPresent()==loaded,"Optional mod gating: "+row[0]);
            if(!loaded)continue;
            var recipe=(TimeEngravingRecipe)holder.orElseThrow().value();
            var input=BuiltInRegistries.ITEM.get(ResourceLocation.parse(row[1]));var output=BuiltInRegistries.ITEM.get(ResourceLocation.parse(row[2]));int ratio=Integer.parseInt(row[3]);
            h.assertTrue(input!=Items.AIR&&output!=Items.AIR&&recipe.ingredient().test(new ItemStack(input))&&recipe.result().is(output)&&recipe.result().getCount()==ratio&&recipe.ticks()==160,"Exact materials, output and duration: "+row[0]);
            if(row[0].equals("overload_processor"))h.assertFalse(recipe.ingredient().test(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2lt:overload_crystal_block")))),"Uncharged overload block is no longer accepted");
            for(int i=0;i<6;i++)inv.setStackInSlot(TimeEngraverBlockEntity.inputSlot(i),ItemStack.EMPTY);
            inv.setStackInSlot(1,ItemStack.EMPTY);inv.setStackInSlot(0,new ItemStack(input,2049));energy(be);
            work(h,be,80);var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());
            be.loadWithComponents(saved,h.getLevel().registryAccess());work(h,be,79);
            h.assertTrue(inv.getStackInSlot(1).isEmpty()&&be.data.get(0)==159,"No early output after NBT: "+row[0]);
            work(h,be,1);
            h.assertTrue(inv.getStackInSlot(0).getCount()==1&&inv.getStackInSlot(1).is(output)&&inv.getStackInSlot(1).getCount()==2048*ratio,"2048 block batch exact result: "+row[0]);
            h.assertTrue(be.energyBuffer().getEnergyStored()==0,"Original sixteen-million FE batch charge: "+row[0]);
            energy(be);work(h,be,160);
            h.assertTrue(inv.getStackInSlot(0).isEmpty()&&inv.getStackInSlot(1).getCount()==2049*ratio,"One remaining block completes separately: "+row[0]);
            inv.setStackInSlot(0,new ItemStack(input,2048));inv.setStackInSlot(1,new ItemStack(output,65536-2048*ratio+1));energy(be);work(h,be,160);
            h.assertTrue(inv.getStackInSlot(0).getCount()==2048&&be.energyBuffer().getEnergyStored()==16_000_000,"Full output blocks material and energy consumption: "+row[0]);
            inv.setStackInSlot(0,ItemStack.EMPTY);inv.setStackInSlot(1,ItemStack.EMPTY);
        }
        h.succeed();
    }
}
