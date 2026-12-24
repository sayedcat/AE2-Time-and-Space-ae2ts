package org.ae2ts.ae2ts.compat;

import java.util.*;
import appeng.block.crafting.CraftingBlockItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;

public final class CraftingComponentOrigins {
    public static final String KEY="ae2ts:crafting_components";
    private CraftingComponentOrigins(){}
    public static boolean supported(ItemStack stack){
        if(!(stack.getItem() instanceof BlockItem item)||!(item.getBlock() instanceof appeng.block.crafting.AbstractCraftingUnitBlock<?>))return false;
        return Set.of("ae2","megacells","ae2omnicells","extendedae_plus").contains(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }
    public static ItemStack assemble(CraftingInput input,ItemStack output,HolderLookup.Provider registries){
        if(!supported(output)||output.getCount()!=1)return output;
        boolean tracked=false;
        for(int i=0;i<input.size();i++){
            var s=input.getItem(i);
            tracked|=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString().startsWith("ae2ts:time_storage_component_")||data(s).contains(KEY);
        }
        if(!tracked)return output;
        var receipt=new ListTag();
        for(int i=0;i<input.size();i++)if(!input.getItem(i).isEmpty())receipt.add(input.getItem(i).copyWithCount(1).save(registries));
        var result=output.copy();var data=data(result);data.put(KEY,receipt);result.set(DataComponents.CUSTOM_DATA,CustomData.of(data));return result;
    }
    public static CompoundTag data(ItemStack stack){return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();}
    public static List<ItemStack> receipt(ItemStack stack,HolderLookup.Provider registries){
        if(!supported(stack))return List.of();
        var list=data(stack).getList(KEY,Tag.TAG_COMPOUND);if(list.isEmpty()||list.size()>9)return List.of();
        var result=new ArrayList<ItemStack>();for(var tag:list){var item=ItemStack.parse(registries,tag).orElse(ItemStack.EMPTY);if(item.isEmpty())return List.of();result.add(item);}return result;
    }
}
