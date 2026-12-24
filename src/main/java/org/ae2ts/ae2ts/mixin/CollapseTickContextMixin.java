package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(ServerLevel.class)
public abstract class CollapseTickContextMixin {
 @WrapMethod(method="tick") private void levelScope(java.util.function.BooleanSupplier time,Operation<Void> original){CollapseRules.in((ServerLevel)(Object)this,()->original.call(time));}
 @WrapMethod(method="tickNonPassenger") private void scope(Entity e,Operation<Void> original){if(e instanceof ItemEntity item)CollapseRules.owner(item.getItem(),e);CollapseRules.in((ServerLevel)(Object)this,()->original.call(e));}
}
