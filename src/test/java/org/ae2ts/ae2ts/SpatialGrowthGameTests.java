package org.ae2ts.ae2ts;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class SpatialGrowthGameTests {
 @GameTest(template="empty") public static void registeredCreativeOrderAndNativePlacement(GameTestHelper h){
  var blocks=List.of(SpatialCrystalRegistration.BUD.get(),SpatialCrystalRegistration.SEEDLING.get(),SpatialCrystalRegistration.PLANT.get());
  var ids=List.of("spatial_crystal_bud","spatial_crystal_seedling","spatial_crystal_plant");
  CreativeModeTabs.tryRebuildTabContents(h.getLevel().enabledFeatures(),true,h.getLevel().registryAccess());
  var items=Ae2ts.EXAMPLE_TAB.get().getDisplayItems().stream().map(ItemStack::getItem).toList();
  for(int i=0;i<3;i++){
   var block=blocks.get(i);var id=ResourceLocation.parse("ae2ts:"+ids.get(i));
   h.assertTrue(BuiltInRegistries.BLOCK.get(id)==block&&BuiltInRegistries.ITEM.get(id)==block.asItem(),"Unique block/item registration "+id);
   h.assertTrue(block.asItem().getDefaultInstance().getMaxStackSize()==64&&items.stream().filter(x->x==block.asItem()).count()==1,"64 stack and one creative entry");
   h.assertTrue(items.indexOf(block.asItem())+1==items.indexOf(i==2?SpatialCrystalRegistration.CLUSTER_ITEM.get():blocks.get(i+1).asItem()),"Growth order immediately precedes mature cluster");
   h.assertTrue(!block.defaultBlockState().isRandomlyTicking()&&!block.defaultBlockState().hasBlockEntity(),"Pure visual native stage without growth ticker");
   h.assertTrue(block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)&&block.defaultBlockState().is(BlockTags.NEEDS_IRON_TOOL),"Same iron pickaxe tags as mature crystal");
   for(var face:Direction.values()){
    var pos=h.absolutePos(new BlockPos(2+i*3,3,2));var backing=pos.relative(face.getOpposite());h.getLevel().setBlock(backing,Blocks.STONE.defaultBlockState(),3);
    var state=block.defaultBlockState().setValue(BlockStateProperties.FACING,face).setValue(BlockStateProperties.WATERLOGGED,true);
    h.getLevel().setBlock(pos,state,3);h.assertTrue(state.canSurvive(h.getLevel(),pos),"All six attached faces survive "+face);
    h.assertTrue(state.getFluidState().isSource(),"Native waterlogging retained");
    h.getLevel().removeBlock(pos,false);h.getLevel().removeBlock(backing,false);
   }
  }h.succeed();
 }
 @GameTest(template="empty") public static void silkDropsNativeStagesWithoutFreeCrystals(GameTestHelper h){
  var silk=new ItemStack(Items.IRON_PICKAXE);silk.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH),1);
  var pos=h.absolutePos(new BlockPos(2,2,2));
  for(var block:List.of(SpatialCrystalRegistration.BUD.get(),SpatialCrystalRegistration.SEEDLING.get(),SpatialCrystalRegistration.PLANT.get())){
   for(boolean enchanted:new boolean[]{false,true}){
    var builder=new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN,Vec3.atCenterOf(pos)).withParameter(LootContextParams.TOOL,enchanted?silk:new ItemStack(Items.IRON_PICKAXE));
    var loot=block.defaultBlockState().getDrops(builder);
    h.assertTrue(enchanted?loot.size()==1&&loot.getFirst().is(block.asItem())&&loot.getFirst().getCount()==1:loot.size()==1&&loot.getFirst().is(SpatialCrystalRegistration.SPATIAL_DUST.get())&&loot.getFirst().getCount()==1,"Native Certus-style recovery, fixed dust without fortune");
   }
  }h.succeed();
 }
}
