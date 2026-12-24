package org.ae2ts.ae2ts.mixin;

import appeng.blockentity.AEBaseBlockEntity;
import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.util.SettingsFrom;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.CustomData;
import org.ae2ts.ae2ts.compat.CraftingComponentOrigins;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AEBaseBlockEntity.class)
public abstract class CraftingComponentBlockEntityMixin {
    @Unique private CompoundTag ae2ts$receipt=new CompoundTag();
    @Inject(method="importSettings",at=@At("TAIL"))
    private void ae2ts$import(SettingsFrom mode,DataComponentMap input,Player player,CallbackInfo ci){
        if((Object)this instanceof CraftingBlockEntity&&mode==SettingsFrom.DISMANTLE_ITEM){
            var data=input.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();ae2ts$receipt=new CompoundTag();
            if(data.contains(CraftingComponentOrigins.KEY))ae2ts$receipt.put(CraftingComponentOrigins.KEY,data.get(CraftingComponentOrigins.KEY).copy());
            ((AEBaseBlockEntity)(Object)this).setChanged();
        }
    }
    @Inject(method="exportSettings(Lappeng/util/SettingsFrom;Lnet/minecraft/core/component/DataComponentMap$Builder;Lnet/minecraft/world/entity/player/Player;)V",at=@At("TAIL"))
    private void ae2ts$export(SettingsFrom mode,DataComponentMap.Builder builder,Player player,CallbackInfo ci){
        if(mode==SettingsFrom.DISMANTLE_ITEM&&!ae2ts$receipt.isEmpty()){
            var data=builder.build().getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
            data.put(CraftingComponentOrigins.KEY,ae2ts$receipt.get(CraftingComponentOrigins.KEY).copy());builder.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
        }
    }
    @Inject(method="saveAdditional",at=@At("TAIL"))
    private void ae2ts$save(CompoundTag tag,HolderLookup.Provider registries,CallbackInfo ci){if(!ae2ts$receipt.isEmpty())tag.put(CraftingComponentOrigins.KEY,ae2ts$receipt.get(CraftingComponentOrigins.KEY).copy());}
    @Inject(method="loadTag",at=@At("TAIL"))
    private void ae2ts$load(CompoundTag tag,HolderLookup.Provider registries,CallbackInfo ci){ae2ts$receipt=new CompoundTag();if((Object)this instanceof CraftingBlockEntity&&tag.contains(CraftingComponentOrigins.KEY))ae2ts$receipt.put(CraftingComponentOrigins.KEY,tag.get(CraftingComponentOrigins.KEY).copy());}
}
