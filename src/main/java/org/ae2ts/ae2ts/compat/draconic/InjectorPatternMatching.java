package org.ae2ts.ae2ts.compat.draconic;

import appeng.api.stacks.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import java.util.List;

public final class InjectorPatternMatching {
    public static boolean injector(AEKey key){
        if(!(key instanceof AEItemKey item))return false;
        var id=BuiltInRegistries.ITEM.getKey(item.getItem());
        return id.getNamespace().equals("draconicevolution")&&switch(id.getPath()){
            case "basic_crafting_injector","wyvern_crafting_injector","awakened_crafting_injector","chaotic_crafting_injector"->true;
            default->false;
        };
    }
    public static boolean same(AEKey a,AEKey b){return injector(a)&&b instanceof AEItemKey bi&&((AEItemKey)a).getItem()==bi.getItem();}
    public static AEKey plain(AEKey key){return injector(key)?((AEItemKey)key).dropSecondary():key;}
    public static GenericStack plain(GenericStack stack){return stack==null?null:new GenericStack(plain(stack.what()),stack.amount());}
    public static List<GenericStack> outputs(List<GenericStack> stacks){return stacks.stream().map(InjectorPatternMatching::plain).toList();}
    public static boolean result(ItemStack a,ItemStack b){return ItemStack.isSameItemSameComponents(a,b)||same(AEItemKey.of(a),AEItemKey.of(b));}
}
