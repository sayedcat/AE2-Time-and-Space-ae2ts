package org.ae2ts.ae2ts.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.ae2ts.ae2ts.block.SpacetimeControllerEntity;
@Mixin(appeng.me.pathfinding.PathingCalculation.class)
public abstract class SpacetimeControllerPathMixin {
 @ModifyExpressionValue(method={"<init>","propagateAssignments"},at=@At(value="INVOKE",target="Lappeng/api/networking/IGrid;getMachineNodes(Ljava/lang/Class;)Ljava/lang/Iterable;"))
 private Iterable<appeng.api.networking.IGridNode> controllers(Iterable<appeng.api.networking.IGridNode> nodes){
  var result=new java.util.ArrayList<appeng.api.networking.IGridNode>();for(var n:nodes)if(!(n.getOwner() instanceof SpacetimeControllerEntity s)||!s.fallback())result.add(n);return result;
 }
 @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method={"<init>","propagateAssignments"},at=@At(value="INVOKE",target="Lappeng/api/networking/IGridNode;getOwner()Ljava/lang/Object;"))
 private Object owner(appeng.api.networking.IGridNode node,com.llamalad7.mixinextras.injector.wrapoperation.Operation<Object> original){Object owner=original.call(node);return owner instanceof SpacetimeControllerEntity s&&s.fallback()?node:owner;}
}
