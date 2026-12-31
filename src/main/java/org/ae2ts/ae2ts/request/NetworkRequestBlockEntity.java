package org.ae2ts.ae2ts.request;

import appeng.api.networking.*;
import appeng.api.networking.security.IActionHost;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.util.AECableType;
import appeng.util.inv.AppEngInternalInventory;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

public final class NetworkRequestBlockEntity extends BlockEntity implements IInWorldGridNodeHost,IActionHost {
    public static final int CLEAR_TICKS=2400;
    private static final int RETRY_INTERVAL=20, RETRY_BUDGET=32, CACHE_LIMIT=256;
    public static final int RULES_PER_SIDE=32, RULE_COUNT=RULES_PER_SIDE*2;
    public IManagedGridNode node=createNode();
    private CompoundTag nodeSnapshot;
    public final AppEngInternalInventory markers=new AppEngInternalInventory(null,RULE_COUNT,1){
        @Override protected void onContentsChanged(int slot){super.onContentsChanged(slot);keyValid[slot]=false;setChanged();}
    };
    private final AEKey[] markerKeys=new AEKey[RULE_COUNT];
    private final boolean[] keyValid=new boolean[RULE_COUNT];
    private final NetworkRequestRule[] rules=new NetworkRequestRule[RULE_COUNT];
    private final long[] targets=new long[RULE_COUNT];
    private final boolean[] enabled=new boolean[RULE_COUNT];
    private final LinkedHashMap<AEKey,Long> cache=new LinkedHashMap<>();
    // Keep the menu in insertion order. New arrivals wait for the next pass instead of extending this one.
    private final LinkedHashSet<AEKey> pendingRetries=new LinkedHashSet<>();
    private int clearRemaining=CLEAR_TICKS;
    private appeng.me.storage.NetworkStorage tracked;
    private IManagedGridNode createNode(){return GridHelper.createManagedNode(this,new IGridNodeListener<NetworkRequestBlockEntity>(){
        @Override public void onSaveChanges(NetworkRequestBlockEntity host,IGridNode n){host.setChanged();}
        @Override public void onGridChanged(NetworkRequestBlockEntity host,IGridNode n){host.refreshTracking();}
        @Override public void onStateChanged(NetworkRequestBlockEntity host,IGridNode n,State state){host.refreshTracking();}
    }).setInWorldNode(true).setFlags(GridFlags.REQUIRE_CHANNEL).setIdlePowerUsage(1)
            .setExposedOnSides(EnumSet.allOf(Direction.class));}
    public NetworkRequestBlockEntity(BlockPos pos,BlockState state){
        super(NetworkRequestRegistration.ENTITY.get(),pos,state);
        for(int i=0;i<RULE_COUNT;i++){rules[i]=i%2==0?NetworkRequestRule.AT_MOST:NetworkRequestRule.AT_LEAST;enabled[i]=true;}
    }
    public AEKey key(int side){
        if(!keyValid[side]){var stack=GenericStack.fromItemStack(markers.getStackInSlot(side));markerKeys[side]=stack==null?null:stack.what();keyValid[side]=true;}
        return markerKeys[side];
    }
    public NetworkRequestRule rule(int side){return rules[side];}
    public long target(int side){return targets[side];}
    public boolean enabled(int index){return enabled[index];}
    public void toggle(int index){if(index>=0&&index<RULE_COUNT){enabled[index]=!enabled[index];setChanged();}}
    public void configure(int side,int rule,long target){
        if(side<0||side>=RULE_COUNT||rule<0||rule>2||target<0)return;
        rules[side]=NetworkRequestRule.at(rule);targets[side]=target;setChanged();
    }
    public boolean tracks(appeng.me.storage.NetworkStorage storage){
        return !isRemoved()&&node.isActive()&&node.getGrid()!=null&&node.getGrid().getStorageService().getInventory()==storage;
    }
    private void refreshTracking(){
        if(level==null||level.isClientSide||node==null)return;
        var storage=node.isActive()&&node.getGrid()!=null&&node.getGrid().getStorageService().getInventory() instanceof appeng.me.storage.NetworkStorage n?n:null;
        if(tracked!=storage){NetworkRequestGate.detach(this);tracked=storage;if(storage!=null)NetworkRequestGate.attach(this,storage);}
    }
    public long buffer(AEKey key,long requested,boolean simulate){
        // There is no ordinary retry left in this cycle. Return withheld stock to the sender.
        if(clearRemaining<=RETRY_INTERVAL)return 0;
        return addToCache(key,requested,simulate);
    }
    private long addToCache(AEKey key,long requested,boolean simulate){
        if(key==null||requested<=0)return 0;
        long old=cache.getOrDefault(key,0L),accepted=Math.min(requested,Long.MAX_VALUE-old);
        // A bounded number of distinct saved keys; full buffers return the remainder to the sender.
        if(!cache.containsKey(key)&&cache.size()>=CACHE_LIMIT)return 0;
        if(accepted>0&&!simulate){cache.put(key,old+accepted);setChanged();}return accepted;
    }
    public long cached(AEKey key){return cache.getOrDefault(key,0L);}
    public Map<AEKey,Long> cacheEntries(){return Collections.unmodifiableMap(cache);}
    public void clearCache(AEKey key){if(cache.remove(key)!=null){pendingRetries.remove(key);setChanged();}}
    /** A deliberate one-shot override of this device's admission rules; never recreates rejected cache. */
    public long admitCache(AEKey key){
        refreshTracking();long amount=cached(key);if(tracked==null||amount<=0)return 0;
        long sent=NetworkRequestGate.admit(this,tracked,key,amount);
        deductReleased(key,amount,sent);
        return sent;
    }
    private void deductReleased(AEKey key,long amount,long sent){
        if(sent==amount)clearCache(key);
        else if(sent>0){cache.put(key,amount-sent);setChanged();}
    }
    private void retryCache(int budget){
        if(tracked==null||cache.isEmpty())return;
        if(pendingRetries.isEmpty())pendingRetries.addAll(cache.keySet());
        for(int i=0;i<budget&&!pendingRetries.isEmpty();i++){
            var key=pendingRetries.removeFirst();
            long amount=cached(key);
            deductReleased(key,amount,NetworkRequestGate.release(this,tracked,key,amount));
        }
    }
    public java.math.BigInteger cacheTotal(){var sum=java.math.BigInteger.ZERO;for(long count:cache.values())sum=sum.add(java.math.BigInteger.valueOf(count));return sum;}
    public int clearRemaining(){return clearRemaining;}
    public static void tick(Level level,BlockPos pos,BlockState state,NetworkRequestBlockEntity be){
        if(!be.node.isReady()){be.node.setVisualRepresentation(state.getBlock().asItem());be.node.create(level,pos);}
        be.refreshTracking();
        if(--be.clearRemaining<=0){
            // One last rule-respecting pass before the documented global purge, including newly eligible keys.
            be.pendingRetries.clear();
            be.retryCache(CACHE_LIMIT);
            be.cache.clear();
            be.clearRemaining=CLEAR_TICKS;
            be.setChanged();
        }else if(be.clearRemaining%RETRY_INTERVAL==0){
            be.retryCache(RETRY_BUDGET);
            be.setChanged();
        }
    }
    @Override public IGridNode getGridNode(Direction side){return node.getNode();}
    @Override public IGridNode getActionableNode(){return node.getNode();}
    @Override public AECableType getCableConnectionType(Direction side){return AECableType.SMART;}
    public CompoundTag itemData(){var tag=new CompoundTag();writeConfig(tag,level.registryAccess());return tag;}
    private void writeConfig(CompoundTag tag,HolderLookup.Provider registries){
        markers.writeToNBT(tag,"Markers",registries);
        for(int i=0;i<RULE_COUNT;i++){tag.putInt("Rule"+i,rules[i].ordinal());tag.putLong("Target"+i,targets[i]);tag.putBoolean("Enabled"+i,enabled[i]);}
        tag.putInt("RequestVersion",2);
        tag.putInt("ClearRemaining",clearRemaining);
        var list=new ListTag();for(var entry:cache.entrySet()){
            var row=new CompoundTag();row.put("Key",entry.getKey().toTagGeneric(registries));row.putLong("Amount",entry.getValue());
            if(pendingRetries.contains(entry.getKey()))row.putBoolean("RetryPending",true);
            list.add(row);
        }tag.put("Cache",list);
    }
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){super.saveAdditional(tag,registries);node.saveToNBT(tag);writeConfig(tag,registries);}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.loadAdditional(tag,registries);if(!node.isReady())node.loadFromNBT(tag);
        for(int i=0;i<RULE_COUNT;i++)markers.setItemDirect(i,net.minecraft.world.item.ItemStack.EMPTY);
        markers.readFromNBT(tag,"Markers",registries);
        for(int i=0;i<RULE_COUNT;i++){rules[i]=tag.contains("Rule"+i)?NetworkRequestRule.at(tag.getInt("Rule"+i)):i%2==0?NetworkRequestRule.AT_MOST:NetworkRequestRule.AT_LEAST;targets[i]=Math.max(0,tag.getLong("Target"+i));}
        for(int i=0;i<RULE_COUNT;i++)enabled[i]=!tag.contains("Enabled"+i)||tag.getBoolean("Enabled"+i);
        clearRemaining=tag.contains("ClearRemaining")?Math.clamp(tag.getInt("ClearRemaining"),1,CLEAR_TICKS):CLEAR_TICKS;
        pendingRetries.clear();
        cache.clear();for(var value:tag.getList("Cache",Tag.TAG_COMPOUND)){
            var row=(CompoundTag)value;var key=tag.getInt("RequestVersion")>=2?AEKey.fromTagGeneric(registries,row.getCompound("Key")):appeng.api.stacks.AEItemKey.fromTag(registries,row.getCompound("Key"));long amount=row.getLong("Amount");
            if(addToCache(key,amount,false)>0&&row.getBoolean("RetryPending"))pendingRetries.add(key);
        }
    }
    private void stop(){NetworkRequestGate.detach(this);tracked=null;if(node.isReady()){nodeSnapshot=new CompoundTag();node.saveToNBT(nodeSnapshot);}node.destroy();}
    @Override public void clearRemoved(){super.clearRemoved();if(nodeSnapshot!=null){node=createNode();node.loadFromNBT(nodeSnapshot);nodeSnapshot=null;}}
    @Override public void setRemoved(){stop();super.setRemoved();}
    @Override public void onChunkUnloaded(){stop();super.onChunkUnloaded();}
}
