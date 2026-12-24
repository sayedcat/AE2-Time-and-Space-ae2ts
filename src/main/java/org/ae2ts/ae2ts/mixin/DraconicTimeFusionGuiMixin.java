package org.ae2ts.ae2ts.mixin;
import codechicken.lib.gui.modular.ModularGui;
import com.brandon3055.brandonscore.client.gui.GuiToolkit;
import codechicken.lib.gui.modular.lib.Constraints;
import codechicken.lib.gui.modular.lib.container.ContainerScreenAccess;
import com.brandon3055.draconicevolution.inventory.FusionCraftingCoreMenu;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.compat.draconic.TimeFusionHost;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo @Mixin(targets="com.brandon3055.draconicevolution.client.gui.FusionCraftingCoreGui",remap=false)
public abstract class DraconicTimeFusionGuiMixin {
    @Inject(method="buildGui",at=@At("TAIL"))
    private void patterns(ModularGui gui,ContainerScreenAccess<FusionCraftingCoreMenu> access,CallbackInfo ci){
        var tile=access.getMenu().tile;var root=gui.getRoot();
        var button=new GuiToolkit().createFlat3DButton(root,()->Component.translatable("gui.ae2ts.time_fusion.patterns"))
                .onPress(()->tile.sendPacketToServer(e->{},81));
        button.setEnabled(()->tile instanceof TimeFusionHost h&&h.ae2ts$timeFusion().installed());
        Constraints.size(button,52,14);Constraints.placeInside(button,root,Constraints.LayoutPos.TOP_RIGHT,-7,110);
    }
}
