package org.ae2ts.ae2ts.mixin;

import java.util.List;
import appeng.api.networking.IGridNode;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.ae2ts.ae2ts.block.SpacetimeControllerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.moakiee.thunderbolt.core.channel.HighCapacityChannelSupport", remap = false)
public abstract class ThunderboltControllerSourcesMixin {
    // Thunderbolt also enumerates subclasses directly for its flow solver and GUI.
    // A downgraded spacetime controller must not contribute a second channel supply.
    @ModifyReturnValue(method = "getAllControllerNodes(Lappeng/api/networking/IGrid;)Ljava/util/List;",
            at = @At("RETURN"), require = 0)
    private static List<IGridNode> ae2ts$activeControllers(List<IGridNode> nodes) {
        for (var node : nodes) {
            if (node.getOwner() instanceof SpacetimeControllerEntity s && s.fallback()) {
                var active = new java.util.ArrayList<>(nodes);
                active.removeIf(n -> n.getOwner() instanceof SpacetimeControllerEntity c && c.fallback());
                return active;
            }
        }
        return nodes;
    }
}
