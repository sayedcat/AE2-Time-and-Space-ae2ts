package org.ae2ts.ae2ts.mixin;

import java.util.List;
import dev.ftb.mods.ftbchunks.client.map.WaypointImpl;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.misc.AbstractGroupedButtonListScreen;
import dev.ftb.mods.ftblibrary.ui.misc.AbstractGroupedButtonListScreen.GroupData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.genesis.GenesisFtbWaypoints;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo @Mixin(targets="dev.ftb.mods.ftbchunks.client.gui.WaypointEditorScreen",remap=false)
public abstract class GenesisFtbWaypointScreenMixin {
    @Inject(method="getGroups",at=@At("RETURN"))
    private void foreignGroups(CallbackInfoReturnable<List<GroupData<ResourceKey<Level>,WaypointImpl>>> ci){GenesisFtbWaypoints.groups(ci.getReturnValue());}
}
