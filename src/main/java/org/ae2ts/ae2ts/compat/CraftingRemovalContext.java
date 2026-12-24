package org.ae2ts.ae2ts.compat;

import java.util.*;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import appeng.blockentity.AEBaseBlockEntity;

public final class CraftingRemovalContext {
    public static final ThreadLocal<List<ItemStack>> REFUND=new ThreadLocal<>();
    private CraftingRemovalContext(){}
    public static List<ItemStack> capture(Level level,BlockPos pos){
        if(!(level.getBlockEntity(pos) instanceof AEBaseBlockEntity be))return List.of();
        var stack=new ItemStack(level.getBlockState(pos).getBlock());stack.applyComponents(be.exportSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,null));
        return CraftingComponentOrigins.receipt(stack,level.registryAccess());
    }
    public static boolean refund(Inventory inventory){
        var list=REFUND.get();if(list==null||list.isEmpty())return false;
        // A crafting receipt's base is retained by the world transformation; only its added inputs return.
        boolean skippedBase=false;
        for(var item:list){if(!skippedBase&&CraftingComponentOrigins.supported(item)){skippedBase=true;continue;}inventory.placeItemBackInInventory(item.copy());}
        return true;
    }
    public static ItemStack base(){var list=REFUND.get();if(list!=null)for(var item:list)if(CraftingComponentOrigins.supported(item))return item;return ItemStack.EMPTY;}
    public static net.minecraft.world.level.block.state.BlockState target(net.minecraft.world.level.block.state.BlockState state){
        var base=base();if(base.isEmpty())return state;
        if(state.getBlock() instanceof appeng.block.crafting.AbstractCraftingUnitBlock<?> unit&&unit.type.getStorageBytes()==0&&unit.type.getAcceleratorThreads()==0)
            return ((net.minecraft.world.item.BlockItem)base.getItem()).getBlock().defaultBlockState();
        return state;
    }
    public static void restoreBase(Level level,BlockPos pos){var base=base();if(!base.isEmpty()&&level.getBlockState(pos).getBlock()==((BlockItem)base.getItem()).getBlock()&&level.getBlockEntity(pos) instanceof AEBaseBlockEntity be)be.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,base.getComponents(),null);}
    public static ItemStack upgradeBase(Level level,BlockPos pos){
        for(var item:capture(level,pos))if(CraftingComponentOrigins.supported(item))return item.copy();
        var current=new ItemStack(level.getBlockState(pos).getBlock());
        if(level.getBlockState(pos).getBlock() instanceof appeng.block.crafting.AbstractCraftingUnitBlock<?> unit&&unit.type.getStorageBytes()==0&&unit.type.getAcceleratorThreads()==0)return current;
        // Ordinary unmarked upgrades retain the mod's existing base family.
        var id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(current.getItem());
        String baseId=id.getNamespace().equals("megacells")?"megacells:mega_crafting_unit":"ae2:crafting_unit";
        if(id.getNamespace().equals("ae2omnicells")){var path=id.getPath();baseId="ae2omnicells:"+(path.startsWith("complex_")?"complex":path.startsWith("quantum_")?"quantum":"omni")+"_crafting_unit_block";}
        return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(baseId)));
    }
    public static void upgraded(Level level,BlockPos pos,ItemStack base,ItemStack component){
        if(level.getBlockEntity(pos) instanceof AEBaseBlockEntity be){var result=CraftingComponentOrigins.assemble(net.minecraft.world.item.crafting.CraftingInput.of(2,1,List.of(base,component)),new ItemStack(level.getBlockState(pos).getBlock()),level.registryAccess());be.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,result.getComponents(),null);}
    }
}
