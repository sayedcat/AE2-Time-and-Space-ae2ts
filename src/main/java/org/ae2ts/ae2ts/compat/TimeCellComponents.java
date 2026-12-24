package org.ae2ts.ae2ts.compat;

import java.util.List;
import appeng.items.storage.BasicStorageCell;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;

public final class TimeCellComponents {
    private static final String KEY="ae2ts:time_cell_component";
    private TimeCellComponents() {}

    private static String id(ItemStack stack){return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}
    public static boolean isCell(ItemStack stack){
        if(stack.isEmpty())return false;
        if(stack.getItem() instanceof BasicStorageCell)return true;
        // Optional mods use separate cell interfaces and dismantling methods, not BasicStorageCell.
        for(Class<?> type=stack.getItem().getClass();type!=null;type=type.getSuperclass()) {
            if(switch(type.getName()) {
                case "com.wintercogs.ae2omnicells.common.items.AEUniversalCellItem",
                     "com.glodblock.github.appflux.common.items.ItemFECell",
                     "com.sts15.enderdrives.items.AbstractEnderDiskItem" -> true;
                default -> false;
            })return true;
        }
        return false;
    }
    private static String origin(ItemStack cell){return cell.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getString(KEY);}
    private static void setOrigin(ItemStack cell,String component){
        var tag=cell.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        tag.remove(KEY);if(component!=null)tag.putString(KEY,component);
        if(tag.isEmpty())cell.remove(DataComponents.CUSTOM_DATA);else cell.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
    }
    private static boolean isTimeComponent(ItemStack stack){
        var name=id(stack);
        return name.startsWith("ae2ts:time_storage_component_")
                &&name.equals(TimeComponentRecipes.replacement("ae2:cell_component_"+name.substring("ae2ts:time_storage_component_".length())));
    }
    public static ItemStack assembled(CraftingInput input,ItemStack result){
        if(!isCell(result))return result;
        String component=null;
        for(int i=0;i<input.size();i++)if(isTimeComponent(input.getItem(i))){component=id(input.getItem(i));break;}
        // Only copies made through a real time-component input gain provenance.
        if(component==null)return result;
        var copy=result.copy();setOrigin(copy,component);return copy;
    }
    public static ItemStack upgraded(ItemStack result,ItemStack newComponent){
        if(!isCell(result))return result;
        var copy=result.copy();setOrigin(copy,isTimeComponent(newComponent)?id(newComponent):null);return copy;
    }
    public static ItemStack refund(ItemStack cell,ItemStack ordinary){
        var time=TimeComponentRecipes.replacement(id(ordinary));
        if(time==null||!time.equals(origin(cell)))return ordinary;
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(time)),ordinary.getCount());
    }
    public static List<ItemStack> disassembly(ItemStack cell,List<ItemStack> ordinary){
        return ordinary.stream().map(s->refund(cell,s)).toList();
    }
}
