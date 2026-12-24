package org.ae2ts.ae2ts.mixin;

import appeng.menu.me.crafting.CraftingStatusMenu;
import appeng.api.networking.crafting.ICraftingCPU;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=CraftingStatusMenu.class,remap=false)
public abstract class ExactCpuListMenuMixin {
    @Unique private long ae2ts$lastTick=Long.MIN_VALUE;
    @Unique private java.util.Map<Integer,ExactCpuListNetwork.Entry> ae2ts$last=java.util.Map.of();
    @Inject(method="broadcastChanges",at=@At("TAIL"))
    private void exactList(CallbackInfo ci){
        var menu=(CraftingStatusMenu)(Object)this;if(menu.isClientSide())return;
        long now=menu.getPlayer().level().getGameTime();if(now>=ae2ts$lastTick&&now-ae2ts$lastTick<3)return;
        ae2ts$lastTick=now;
        @SuppressWarnings("unchecked") var serials=(java.util.Map<ICraftingCPU,Integer>)MachineReflection.get(this,"cpuSerialMap");
        var entries=new java.util.HashMap<Integer,ExactCpuListNetwork.Entry>();
        serials.forEach((cpu,serial)->{var job=ExactCpuJob.get(cpu);if(job!=null&&!job.recovering)entries.put(serial,new ExactCpuListNetwork.Entry(job.requested,job.remaining));});
        if(entries.isEmpty()&&ae2ts$last.isEmpty())return;
        ae2ts$last=entries;
        var update=new ExactCpuListNetwork.Update(menu.containerId,entries);
        var b=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),menu.getPlayer().registryAccess());
        try{ExactCpuListNetwork.Update.CODEC.encode(b,update);if(b.writerIndex()>ExactPlanSummary.MAX_PACKET_BYTES)return;}finally{b.release();}
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer((net.minecraft.server.level.ServerPlayer)menu.getPlayer(),update);
    }
}
