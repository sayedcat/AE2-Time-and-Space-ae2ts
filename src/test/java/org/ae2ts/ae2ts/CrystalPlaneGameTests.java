package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.behaviors.PickupStrategy;
import appeng.api.config.Actionable;
import appeng.api.stacks.AEItemKey;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crystal.TimeCrystalGrowthRegistration;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class CrystalPlaneGameTests {
 @GameTest(template="empty",timeoutTicks=100)
 public static void immatureDustSilkFortuneAndMatureDrops(GameTestHelper h){MiningRulesGameTests.immatureCrystalsDropDustAndClustersIgnoreFortune(h);}
 @GameTest(template="empty",timeoutTicks=180)
 public static void immatureDropsMustNotBypassPlaneFilters(GameTestHelper h){
  var l=h.getLevel();var cable=h.absolutePos(new BlockPos(2,2,2));
  appeng.api.parts.PartHelper.setPart(l,cable,null,null,appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
  var smart=(appeng.api.parts.IPartItem<?>)net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("extendedae:smart_annihilation_plane"));
  var normal=appeng.api.parts.PartHelper.setPart(l,cable,Direction.EAST,null,appeng.core.definitions.AEParts.ANNIHILATION_PLANE.get());
  var enhanced=appeng.api.parts.PartHelper.setPart(l,cable,Direction.WEST,null,smart);
  l.setBlock(cable.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
  h.runAtTickTime(40,()->{
   for(var part:List.of(normal,enhanced)){
    var pos=cable.relative(((appeng.parts.AEBasePart)part).getSide());l.setBlock(pos.below(),Blocks.STONE.defaultBlockState(),3);
    var stages=List.of(TimeCrystalGrowthRegistration.SPORE.get(),TimeCrystalGrowthRegistration.SPROUT.get(),TimeCrystalGrowthRegistration.PLANT.get(),
     org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration.BUD.get(),org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration.SEEDLING.get(),org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration.PLANT.get(),
     org.ae2ts.ae2ts.crystal.LuxCrystalGrowthRegistration.BUD.block().get(),org.ae2ts.ae2ts.crystal.LuxCrystalGrowthRegistration.SEEDLING.block().get(),org.ae2ts.ae2ts.crystal.LuxCrystalGrowthRegistration.PLANT.block().get());
    for(var block:stages){
     var id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath();
     var dust=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2ts:"+(id.contains("lux")?"lux":id.contains("spatial")?"spatial":"time")+"_crystal_dust"));
     for(int fortune=0;fortune<=5;fortune++){
      var tool=new ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE);if(fortune>0)tool.enchant(l.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FORTUNE),fortune);
      var drops=net.minecraft.world.level.block.Block.getDrops(block.defaultBlockState(),l,pos,null,null,tool);
      h.assertTrue(drops.size()==1&&drops.getFirst().is(dust)&&drops.getFirst().getCount()==1,"Exact corresponding dust, fortune "+fortune+" "+block);
     }
     var silk=new ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE);silk.enchant(l.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH),1);
     var drops=net.minecraft.world.level.block.Block.getDrops(block.defaultBlockState(),l,pos,null,null,silk);h.assertTrue(drops.size()==1&&drops.getFirst().is(block.asItem())&&drops.getFirst().getCount()==1,"Silk returns stage only "+block);

     l.setBlock(pos,block.defaultBlockState().setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING,Direction.UP),3);
     var strategies=(List<PickupStrategy>)org.ae2ts.ae2ts.crafting.MachineReflection.call(part,"getPickupStrategies");
     h.assertTrue(strategies.stream().anyMatch(s->s instanceof appeng.parts.automation.ItemPickupStrategy),"Real normal/smart shared item pickup strategy");
     for(var strategy:strategies){strategy.reset();strategy.tryPickup((amount,mode,multiplier)->amount,(key,n,mode)->key.equals(AEItemKey.of(Item.ModItem.Time_Crystal.get()))?n:0);}
     h.assertTrue(l.getBlockState(pos).is(block),"Immature dust rejected by crystal-only filter: "+block+" "+part.getClass());
    }
    var cluster=TimeCrystalGrowthRegistration.CLUSTER.get();l.setBlock(pos,cluster.defaultBlockState().setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING,Direction.UP),3);
    var strategies=(List<PickupStrategy>)org.ae2ts.ae2ts.crafting.MachineReflection.call(part,"getPickupStrategies");
    for(var strategy:strategies){strategy.reset();strategy.tryPickup((amount,mode,multiplier)->amount,(key,n,mode)->0);}
    h.assertTrue(l.getBlockState(pos).is(cluster),"Mature rejected drop preserves block");
    long[] collected={0};for(var strategy:strategies){strategy.reset();strategy.tryPickup((amount,mode,multiplier)->amount,(key,n,mode)->{if(mode==Actionable.MODULATE)collected[0]+=n;return n;});}
    h.assertTrue(l.isEmptyBlock(pos)&&collected[0]>0,"Mature accepted drops harvested normally");
   }
   h.succeed();
  });
 }
}
