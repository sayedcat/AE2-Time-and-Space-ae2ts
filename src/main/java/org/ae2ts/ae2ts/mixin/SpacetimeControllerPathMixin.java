package org.ae2ts.ae2ts.mixin;

import java.util.LinkedHashSet;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.me.pathfinding.PathingCalculation;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.ae2ts.ae2ts.block.SpacetimeControllerEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PathingCalculation.class)
public abstract class SpacetimeControllerPathMixin {
    @Shadow @Final private IGrid grid;

    // Only pathfinding needs our subclass added to AE2's controller roots. Leave
    // Grid.getMachineNodes intact so Thunderbolt can supply its own controller types.
    @ModifyExpressionValue(method = {"<init>", "propagateAssignments"}, at = @At(value = "INVOKE",
            target = "Lappeng/api/networking/IGrid;getMachineNodes(Ljava/lang/Class;)Ljava/lang/Iterable;"))
    private Iterable<IGridNode> ae2ts$controllerRoots(Iterable<IGridNode> nodes) {
        var extra = grid.getMachineNodes(SpacetimeControllerEntity.class);
        if (!extra.iterator().hasNext()) return nodes;
        var roots = new LinkedHashSet<IGridNode>();
        nodes.forEach(roots::add);
        extra.forEach(roots::add);
        roots.removeIf(node -> node.getOwner() instanceof SpacetimeControllerEntity s && s.fallback());
        return roots;
    }

    @WrapOperation(method = {"<init>", "propagateAssignments"}, at = @At(value = "INVOKE",
            target = "Lappeng/api/networking/IGridNode;getOwner()Ljava/lang/Object;"))
    private Object ae2ts$owner(IGridNode node, Operation<Object> original) {
        Object owner = original.call(node);
        return owner instanceof SpacetimeControllerEntity s && s.fallback() ? node : owner;
    }
}
