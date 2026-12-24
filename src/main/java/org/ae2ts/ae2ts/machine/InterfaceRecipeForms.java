package org.ae2ts.ae2ts.machine;

import java.util.List;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class InterfaceRecipeForms {
    private static final List<String> NAMES=List.of("me_time_interface","me_catchup_interface","me_surpass_interface");
    public static List<ItemStack> alternatives(AEItemKey key){
        var stack=key.toStack(1);
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if(!id.getNamespace().equals("ae2ts")||!ItemStack.isSameItemSameComponents(stack,new ItemStack(stack.getItem())))return List.of(stack);
        String path=id.getPath();String base=path.endsWith("_part")?path.substring(0,path.length()-5):path;
        if(!NAMES.contains(base))return List.of(stack);
        return List.of(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("ae2ts",base))),
                new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("ae2ts",base+"_part"))));
    }
    /** Resolve actual keys before extraction so rollback returns the exact forms spent. */
    public static KeyCounter plan(List<GenericStack> inputs,MEStorage storage,IActionSource source){
        var needed=new KeyCounter();
        for(var input:inputs){
            var key=input.what();
            if(key instanceof AEItemKey item)key=AEItemKey.of(alternatives(item).getFirst());
            needed.add(key,input.amount());
        }
        var result=new KeyCounter();
        for(var entry:needed){
            long left=entry.getLongValue();
            if(entry.getKey() instanceof AEItemKey item){
                for(var form:alternatives(item)){
                    var key=AEItemKey.of(form);
                    long amount=Math.min(left,storage.extract(key,left,Actionable.SIMULATE,source));
                    if(amount>0)result.add(key,amount);
                    left-=amount;if(left==0)break;
                }
            }else{
                long amount=storage.extract(entry.getKey(),left,Actionable.SIMULATE,source);
                if(amount>0)result.add(entry.getKey(),amount);left-=amount;
            }
            if(left!=0)return null;
        }
        return result;
    }
    private InterfaceRecipeForms(){}
}
