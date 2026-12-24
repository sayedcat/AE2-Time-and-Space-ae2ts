package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.CraftingRemovalContext;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
@Pseudo @Mixin(targets="com.wintercogs.ae2omnicells.common.blocks.OmniCraftingUnitBlock",remap=false)
public abstract class OmniCraftingComponentWorldMixin {
 @WrapOperation(method="upgrade",at=@At(value="INVOKE",target="Lappeng/recipes/game/CraftingUnitTransformRecipe;getUpgradedBlock(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/level/block/Block;"))
 private net.minecraft.world.level.block.Block ae2ts$embed(Level level,ItemStack held,Operation<net.minecraft.world.level.block.Block> original){
  return org.ae2ts.ae2ts.compat.TimeCraftingEmbedding.timeComponent(held)?org.ae2ts.ae2ts.compat.TimeCraftingEmbedding.target(level,(net.minecraft.world.level.block.Block)(Object)this,held):original.call(level,held);
 }
 @WrapMethod(method="upgrade")
 private boolean ae2ts$upgrade(ItemStack held,BlockState state,Level level,BlockPos pos,Player player,net.minecraft.world.phys.BlockHitResult hit,Operation<Boolean> original){
  var base=CraftingRemovalContext.upgradeBase(level,pos);var component=held.copyWithCount(1);var old=level.getBlockState(pos);
  boolean result=original.call(held,state,level,pos,player,hit);
  if(result&&!level.isClientSide()&&level.getBlockState(pos).getBlock()!=old.getBlock())CraftingRemovalContext.upgraded(level,pos,base,component);
  return result;
 }
 @WrapMethod(method="removeUpgrade")
 private InteractionResult ae2ts$scope(Level level,Player player,BlockPos pos,BlockState state,Operation<InteractionResult> original){
  var previous=CraftingRemovalContext.REFUND.get();CraftingRemovalContext.REFUND.set(CraftingRemovalContext.capture(level,pos));
  try{var result=original.call(level,player,pos,CraftingRemovalContext.target(state));if(result==InteractionResult.SUCCESS)CraftingRemovalContext.restoreBase(level,pos);return result;}finally{if(previous==null)CraftingRemovalContext.REFUND.remove();else CraftingRemovalContext.REFUND.set(previous);}
 }
 @WrapOperation(method="removeUpgrade",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Inventory;placeItemBackInInventory(Lnet/minecraft/world/item/ItemStack;)V"))
 private void ae2ts$refund(Inventory inventory,ItemStack stack,Operation<Void> original){if(!CraftingRemovalContext.refund(inventory))original.call(inventory,stack);}
 @WrapOperation(method="removeUpgrade",at=@At(value="INVOKE",target="Lappeng/recipes/game/CraftingUnitTransformRecipe;getRemovedUpgrade(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/Block;)Lnet/minecraft/world/item/ItemStack;"))
 private ItemStack ae2ts$available(Level level,net.minecraft.world.level.block.Block block,Operation<ItemStack> original){var result=original.call(level,block);var receipt=CraftingRemovalContext.REFUND.get();if(result.isEmpty()&&!CraftingRemovalContext.base().isEmpty()&&receipt!=null)for(var item:receipt)if(!org.ae2ts.ae2ts.compat.CraftingComponentOrigins.supported(item))return item.copy();return result;}
}

