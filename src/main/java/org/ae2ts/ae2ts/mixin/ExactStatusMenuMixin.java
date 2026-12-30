package org.ae2ts.ae2ts.mixin;

import appeng.menu.me.crafting.*;
import appeng.api.stacks.*;
import appeng.core.network.clientbound.CraftingStatusPacket;
import org.ae2ts.ae2ts.crafting.SelectedCraftingCpu;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

@Mixin(value=CraftingCPUMenu.class,remap=false,priority=900)
public abstract class ExactStatusMenuMixin {
    @Unique private ExactCpuJob ae2ts$lastExact;
    @Unique private long ae2ts$lastRevision=-1,ae2ts$lastStatusTick=Long.MIN_VALUE;
    @Unique private boolean ae2ts$lastSuspended;
    @Inject(method="cancelCrafting",at=@At("HEAD"))
    private void ae2ts$recordCancel(CallbackInfo ci) {
        if(!((CraftingCPUMenu)(Object)this).isClientSide())
            PlannerDebug.manualCancel(((SelectedCraftingCpu)this).ae2ts$getSelectedCraftingCpu());
    }
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="broadcastChanges",at=@At(value="INVOKE",target="Lappeng/menu/me/crafting/CraftingCPUMenu;sendPacketToClient(Lappeng/core/network/ClientboundPacket;)V"))
    private void ae2ts$singleStatus(CraftingCPUMenu menu,appeng.core.network.ClientboundPacket packet,Operation<Void> original){
        var cpu=((SelectedCraftingCpu)this).ae2ts$getSelectedCraftingCpu();
        var job=cpu==null?null:ExactCpuJob.get(cpu);
        if(packet instanceof CraftingStatusPacket&&job!=null&&!job.recovering)return;
        original.call(menu,packet);
    }
    // Exact jobs publish one authoritative full snapshot; native bookkeeping still runs.
    @WrapMethod(method="broadcastChanges")
    private void exactStatus(Operation<Void> original){
        original.call();
        var menu=(CraftingCPUMenu)(Object)this;
        if(menu.isClientSide())return;
        var cpu=((SelectedCraftingCpu)this).ae2ts$getSelectedCraftingCpu();
        if(cpu==null)return;
        var job=ExactCpuJob.get(cpu);if(job==null||job.recovering)return;
        var logic=ExactCpuJob.logic(cpu);
        boolean suspended=(boolean)MachineReflection.call(logic,"isJobSuspended");
        long tick=menu.getPlayer().level().getGameTime();
        if(job==ae2ts$lastExact&&job.revision==ae2ts$lastRevision&&suspended==ae2ts$lastSuspended
                &&tick>=ae2ts$lastStatusTick&&tick-ae2ts$lastStatusTick<20)return;
        if(job.internalSettlement&&job==ae2ts$lastExact&&suspended==ae2ts$lastSuspended&&tick>=ae2ts$lastStatusTick&&tick-ae2ts$lastStatusTick<5)return;
        var internal=org.ae2ts.ae2ts.crafting.InternalCpuSettlement.status(logic,suspended);
        var status=internal==null?job.status(suspended):internal;
        // Validate before sending; unusually complex ledgers must never disconnect a viewer.
        var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),menu.getPlayer().registryAccess());
        try {status.write(buffer);if(buffer.writerIndex()>ExactPlanSummary.MAX_PACKET_BYTES)return;}
        catch(IllegalArgumentException tooLarge){return;}finally{buffer.release();}
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer((net.minecraft.server.level.ServerPlayer)menu.getPlayer(),
                new CraftingStatusPacket(menu.containerId,status));
        ae2ts$lastExact=job;ae2ts$lastRevision=job.revision;ae2ts$lastSuspended=suspended;ae2ts$lastStatusTick=tick;
    }
}
