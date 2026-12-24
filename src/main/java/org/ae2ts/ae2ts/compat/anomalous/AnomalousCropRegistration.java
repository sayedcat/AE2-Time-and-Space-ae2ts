package org.ae2ts.ae2ts.compat.anomalous;

import net.minecraft.world.level.block.CropBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

/** The outer bridge must load without any Mystical Agriculture classes. */
public final class AnomalousCropRegistration {
 public static net.minecraft.world.level.block.Block crop(){return Loaded.CROP.get();}
 public static net.minecraft.world.item.Item seeds(){return Loaded.seeds();}
 public static void register(IEventBus bus){if(AnomalousConversion.cropEnabled())Loaded.BLOCKS.register(bus);}
 private static final class Loaded {
  static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("ae2ts");
  static final DeferredBlock<CropBlock> CROP=BLOCKS.register("anomalous_crop",()->new com.blakebr0.mysticalagriculture.block.MysticalCropBlock(AnomalousCropPlugin.CROP));
  static net.minecraft.world.item.Item seeds(){return new com.blakebr0.mysticalagriculture.item.MysticalSeedsItem(AnomalousCropPlugin.CROP);}
 }
}
