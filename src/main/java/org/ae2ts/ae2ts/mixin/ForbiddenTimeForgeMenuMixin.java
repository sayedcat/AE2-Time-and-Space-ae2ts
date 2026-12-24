package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import org.ae2ts.ae2ts.compat.faa.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo @Mixin(targets="com.stal111.forbidden_arcanus.common.inventory.HephaestusForgeMenu",remap=false)
public abstract class ForbiddenTimeForgeMenuMixin extends AbstractContainerMenu implements TimeForgeMenuAccess {
    protected ForbiddenTimeForgeMenuMixin(MenuType<?> t,int id){super(t,id);}
    @Shadow @Final private ContainerLevelAccess levelAccess;
    @Unique private TimeForgeHost ae2ts$host;
    @Unique private final DataSlot ae2ts$tier=DataSlot.standalone();
    @Override public int ae2ts$forgeTier(){return ae2ts$tier.get();}
    @Inject(method="<init>(ILnet/neoforged/neoforge/items/ItemStackHandler;Lnet/minecraft/world/inventory/ContainerData;Lnet/valhelsia/valhelsia_core/api/common/block/entity/MenuCreationContext;Lcom/stal111/forbidden_arcanus/common/block/entity/forge/HephaestusForgeLevel;)V",at=@At("TAIL"))
    private void addButtonData(CallbackInfo ci){
        levelAccess.execute((l,p)->{if(l.getBlockEntity(p) instanceof TimeForgeHost host)ae2ts$host=host;});
        if(ae2ts$host!=null)ae2ts$tier.set(ae2ts$host.ae2ts$timeForge().tier());
        addDataSlot(ae2ts$tier);
    }
    @Override public void broadcastChanges(){if(ae2ts$host!=null)ae2ts$tier.set(ae2ts$host.ae2ts$timeForge().tier());super.broadcastChanges();}
    @Override public boolean clickMenuButton(Player player,int id){
        if(id==81&&ae2ts$host!=null&&ae2ts$host.ae2ts$timeForge().installed()&&stillValid(player)){
            ae2ts$host.openMenu(player,appeng.menu.locator.MenuLocators.forBlockEntity(ae2ts$host.getBlockEntity()));return true;
        }
        return false;
    }
}
