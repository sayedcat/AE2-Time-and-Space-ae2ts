package org.ae2ts.ae2ts.mixin;
import com.brandon3055.brandonscore.blocks.TileBCore;
import com.brandon3055.draconicevolution.api.crafting.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.draconic.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.injector.wrapoperation.*;

@Pseudo @Mixin(targets="com.brandon3055.draconicevolution.blocks.tileentity.TileFusionCraftingCore",remap=false)
public abstract class DraconicTimeFusionMixin extends TileBCore implements TimeFusionHost {
    protected DraconicTimeFusionMixin(BlockEntityType<?> t,BlockPos p,BlockState s){super(t,p,s);}
    @Unique private TimeFusionState ae2ts$fusion;
    @Override public TimeFusionState ae2ts$timeFusion(){if(ae2ts$fusion==null)ae2ts$fusion=new TimeFusionState(this);return ae2ts$fusion;}
    @Inject(method="writeExtraNBT",at=@At("TAIL")) private void save(HolderLookup.Provider registries,CompoundTag tag,CallbackInfo ci){ae2ts$timeFusion().write(tag,registries,level!=null&&level.isClientSide);}
    @Inject(method="readExtraNBT",at=@At("TAIL")) private void load(HolderLookup.Provider registries,CompoundTag tag,CallbackInfo ci){ae2ts$timeFusion().read(tag,registries,level!=null&&level.isClientSide);}
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){var tag=super.getUpdateTag(registries);ae2ts$timeFusion().write(tag,registries,true);return tag;}
    @Inject(method="tick",at=@At("TAIL")) private void tick(CallbackInfo ci){if(level!=null&&!level.isClientSide)TimeFusionNative.afterTick(this);}
    @WrapOperation(method="tick",at=@At(value="INVOKE",target="Lcom/brandon3055/draconicevolution/api/crafting/IFusionRecipe;tickFusionState(Lcom/brandon3055/draconicevolution/api/crafting/IFusionStateMachine;Lcom/brandon3055/draconicevolution/api/crafting/IFusionInventory;Lnet/minecraft/world/level/Level;)V"))
    private void energy(IFusionRecipe recipe,IFusionStateMachine machine,IFusionInventory inventory,net.minecraft.world.level.Level level,Operation<Void> original){
        if(TimeFusionNative.beforeRecipe(this))original.call(recipe,machine,inventory,level);
    }
    @Inject(method="inventoryChanged",at=@At("HEAD"),cancellable=true) private void transaction(CallbackInfo ci){if(TimeFusionNative.filling())ci.cancel();}
    @Inject(method="receivePacketFromClient",at=@At("HEAD"),cancellable=true)
    private void patterns(codechicken.lib.data.MCDataInput data,ServerPlayer player,int id,CallbackInfo ci){
        if(id!=81)return;ci.cancel();
        if(ae2ts$timeFusion().installed()&&player.mayBuild()&&player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(worldPosition))<=64
                &&player.containerMenu instanceof com.brandon3055.draconicevolution.inventory.FusionCraftingCoreMenu menu&&menu.tile==(Object)this&&menu.stillValid(player))
            openMenu(player,appeng.menu.locator.MenuLocators.forBlockEntity(this));
    }
    @Override public void setRemoved(){ae2ts$timeFusion().destroy();super.setRemoved();}
    @Override public void onChunkUnloaded(){ae2ts$timeFusion().destroy();super.onChunkUnloaded();}
}
