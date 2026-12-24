package org.ae2ts.ae2ts.yggdrasil;

import appeng.api.config.Actionable;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.ticking.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

public final class YggdrasilProduction implements IGridTickable {
    public static final long AMOUNT=1_000_000_000L;
    private final YggdrasilHeartcoreBlockEntity heart;
    private long nextAttempt;
    public YggdrasilProduction(YggdrasilHeartcoreBlockEntity heart){this.heart=heart;}
    @Override public TickingRequest getTickingRequest(IGridNode node){return new TickingRequest(20,20,false);}
    @Override public TickRateModulation tickingRequest(IGridNode node,int elapsed){attempt();return TickRateModulation.SAME;}
    public void attempt(){
        if(!(heart.getLevel() instanceof ServerLevel level)||heart.isRemoved()
                ||!heart.networkConnected()||!heart.getMainNode().isActive())return;
        var tree=YggdrasilGrowth.get(level).forHeart(heart.getBlockPos());
        if(tree==null||tree.growing())return;
        long now=level.getGameTime();if(now<nextAttempt)return;
        nextAttempt=now+20;heart.setChanged();
        var storage=heart.getMainNode().getGrid().getStorageService().getInventory();
        var source=IActionSource.ofMachine(heart);
        var present=storage.getAvailableStacks();
        for(var key:YggdrasilProducts.resources(level.registryAccess())){
            long count=present.get(key);
            if(count<0||count==Long.MAX_VALUE)continue;
            long amount=Math.min(AMOUNT,Long.MAX_VALUE-count);
            // Insert directly: storage owns only its actual accepted amount. No buffer or debt.
            storage.insert(key,amount,Actionable.MODULATE,source);
        }
    }
    void save(CompoundTag tag){tag.putLong("YggdrasilNextOutput",nextAttempt);}
    void load(CompoundTag tag){nextAttempt=tag.getLong("YggdrasilNextOutput");}
}
