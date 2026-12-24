package org.ae2ts.ae2ts.mixin;

import appeng.blockentity.storage.IOPortBlockEntity;
import org.ae2ts.ae2ts.io.SpacetimeIOPortBlockEntity;
import org.ae2ts.ae2ts.io.SpacetimeIOPortRegistration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(IOPortBlockEntity.class)
public abstract class SpacetimeIOPortMixin {
    @ModifyArgs(method="<init>",at=@At(value="INVOKE",target="Lappeng/api/upgrades/UpgradeInventories;forMachine(Lnet/minecraft/world/level/ItemLike;ILappeng/api/upgrades/MachineUpgradesChanged;)Lappeng/api/upgrades/IUpgradeInventory;"))
    private void spacetimeUpgrades(Args args){
        if((Object)this instanceof SpacetimeIOPortBlockEntity){args.set(0,SpacetimeIOPortRegistration.ITEM.get());args.set(1,4);}
    }
}
