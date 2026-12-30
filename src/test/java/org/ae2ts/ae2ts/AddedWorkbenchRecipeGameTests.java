package org.ae2ts.ae2ts;

import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class AddedWorkbenchRecipeGameTests {
    private static ItemStack stack(String id){
        var key=ResourceLocation.parse(id);
        if(!BuiltInRegistries.ITEM.containsKey(key))throw new AssertionError("Unknown recipe item "+id);
        return new ItemStack(BuiltInRegistries.ITEM.get(key));
    }
    private static void check(GameTestHelper h,String id,int width,int height,List<ItemStack> slots,int count){
        var input=CraftingInput.of(width,height,slots);var level=h.getLevel();
        var recipe=level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,level).orElseThrow();
        h.assertTrue(recipe.id().equals(ResourceLocation.parse("ae2ts:"+id)),"Workbench discovers "+id);
        var output=recipe.value().assemble(input,level.registryAccess());
        h.assertTrue(output.is(stack("ae2ts:"+id).getItem())&&output.getCount()==count,"Correct output quantity "+id);
        h.assertTrue(recipe.value().getRemainingItems(input).stream().allMatch(ItemStack::isEmpty),"Materials consumed "+id);
        var missing=new ArrayList<>(slots);missing.set(0,ItemStack.EMPTY);
        h.assertFalse(recipe.value().matches(CraftingInput.of(width,height,missing),level),"Missing material rejected "+id);
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void photosensitivePortFromOpticalComponents(GameTestHelper h){
        check(h,"photosensitive_port",3,3,List.of(
                stack("ae2ts:shimmering_glass"),stack("ae2ts:triangular_prism"),stack("ae2ts:shimmering_glass"),
                stack("ae2ts:lux_crystal"),stack("minecraft:daylight_detector"),stack("ae2ts:lux_crystal"),
                stack("ae2ts:time_ingot"),stack("ae2:logic_processor"),stack("ae2ts:time_ingot")),4);
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void actualWorkbenchDiscoveryAndCounts(GameTestHelper h){
        for(boolean reverse:new boolean[]{false,true})check(h,"spacetime_inventory_management_terminal",2,1,
                List.of(stack(reverse?"ae2ts:time_processor":"ae2:crafting_terminal"),stack(reverse?"ae2:crafting_terminal":"ae2ts:time_processor")),1);
        check(h,"polished_time_crystal_block",2,2,List.of(stack("ae2ts:time_crystal"),stack("ae2ts:time_crystal"),stack("ae2ts:time_crystal"),stack("ae2ts:time_crystal")),4);
        check(h,"spacetime_network_access_point",3,3,Arrays.stream(new String[]{"ae2ts:time_processor","ae2:drive","ae2ts:time_processor","ae2:drive","ae2:calculation_processor","ae2:drive","ae2ts:time_processor","ae2ts:time_crystal_block","ae2ts:time_processor"}).map(AddedWorkbenchRecipeGameTests::stack).toList(),1);
        check(h,"spacetime_logic_gate",3,3,Arrays.stream(new String[]{"ae2:logic_processor","ae2ts:time_processor","ae2:logic_processor","ae2:chest","ae2:drive","ae2:chest","ae2ts:time_processor","ae2:calculation_processor","ae2ts:time_processor"}).map(AddedWorkbenchRecipeGameTests::stack).toList(),1);
        h.succeed();
    }
}
