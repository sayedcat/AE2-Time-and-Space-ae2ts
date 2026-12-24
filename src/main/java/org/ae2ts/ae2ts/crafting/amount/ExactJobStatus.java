package org.ae2ts.ae2ts.crafting.amount;

import appeng.menu.me.crafting.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import java.util.*;

public final class ExactJobStatus extends CraftingStatus {
    public ExactJobStatus(ExactCpuJob job,boolean suspended){
        super(true,Math.min(job.elapsed,Long.MAX_VALUE/50_000_000L)*50_000_000L,
                ExactCpuJob.display(job.remaining),ExactCpuJob.display(job.requested),entries(job),suspended);
    }
    private static List<CraftingStatusEntry> entries(ExactCpuJob job){
        var entries=new ArrayList<CraftingStatusEntry>();
        for(var key:job.keys())entries.add(new ExactStatusEntry(job.statusSerial(key),key,
                job.inventory.getOrDefault(key,ExactCount.ZERO),job.waiting.getOrDefault(key,ExactCount.ZERO),job.pending(key),false));
        return entries;
    }
    public boolean writeAndValidate(RegistryAccess registries){
        var b=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),registries);
        try{write(b);if(b.writerIndex()>ExactPlanSummary.MAX_PACKET_BYTES)throw new IllegalArgumentException("Exact monitoring exceeds packet budget");return true;}
        finally{b.release();}
    }
}
