package org.ae2ts.ae2ts.compat.anomalous;

import com.blakebr0.mysticalagriculture.api.*;
import com.blakebr0.mysticalagriculture.api.crop.*;
import com.blakebr0.mysticalagriculture.api.lib.*;
import com.blakebr0.mysticalagriculture.api.registry.ICropRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;

@MysticalAgriculturePlugin
public final class AnomalousCropPlugin implements IMysticalAgriculturePlugin {
 public static final Crop CROP=new Crop(ResourceLocation.parse("ae2ts:anomalous"),CropTier.ONE,CropType.RESOURCE,0xDAFF22,LazyIngredient.EMPTY)
  .setDisplayName(Component.translatable("crop.ae2ts.anomalous")).setBaseSecondaryChance(0)
  .setEssenceItem(Item.ModItem.ANOMALOUS_ESSENCE,false)
  .setSeedsItem(()->(net.minecraft.world.item.ItemNameBlockItem)Item.ModItem.ANOMALOUS_SEEDS.get(),false)
  .setCropBlock(()->(net.minecraft.world.level.block.CropBlock)AnomalousCropRegistration.crop(),false);
 @Override public void configure(PluginConfig config){config.setModId("ae2ts");config.disableDynamicSeedCraftingRecipes();config.disableDynamicSeedInfusionRecipes();config.disableDynamicSeedReprocessingRecipes();}
 @Override public void onRegisterCrops(ICropRegistry registry){if(AnomalousConversion.cropEnabled())registry.register(CROP);}
}
