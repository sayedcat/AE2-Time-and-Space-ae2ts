package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
@Pseudo @Mixin(targets="io.github.lounode.ae2cs.common.block.entity.CrystalGrowthChamberBlockEntity",remap=false)
public abstract class CrystalGrowthWorkMixin {
 @WrapOperation(method={"serverTick()V"},at=@At(value="INVOKE",target="Lio/github/lounode/ae2cs/common/item/CrystalSeedItem;grow(Lnet/minecraft/world/item/ItemStack;I)Lnet/minecraft/world/item/ItemStack;"),require=0)
 private ItemStack work(ItemStack stack,int growth,Operation<ItemStack> original){var seed=stack.getItem();long before=AddonWorkReports.call(seed,"getOvergrowTick",0);Object ticks=AddonWorkReports.invoke(seed,"getGrowTicks",stack);long remaining=ticks instanceof Number n?Math.max(0,before-n.longValue()):0;var result=original.call(stack,growth);long actual=Math.min(Math.max(0,growth),remaining);if(actual>0)WorkTimeCollection.progressedMilliBuckets((BlockEntity)(Object)this,actual*500L);return result;}
}
