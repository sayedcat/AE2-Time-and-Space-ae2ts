package org.ae2ts.ae2ts.storage.cosmic;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import java.math.BigInteger;
import java.util.UUID;

public class CosmicCellInventory implements StorageCell {
    public static final String DATA="Ae2tsCosmicDisk";
    private static final BigInteger LONG=BigInteger.valueOf(Long.MAX_VALUE);
    private final ItemStack stack;
    private final ISaveProvider host;
    private CustomData lastData;
    private CompoundTag lastMetadata;
    public CosmicCellInventory(ItemStack stack,ISaveProvider host){this.stack=stack;this.host=host;}
    public static CompoundTag metadata(ItemStack stack){return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(DATA);}
    private CompoundTag meta(){
        var data=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY);
        if(data!=lastData){lastData=data;lastMetadata=metadata(stack);}
        return lastMetadata;
    }
    private static String filename(UUID id){return "ae2ts_cosmic_"+id.toString().replace("-","");}
    private CosmicLedger ledger(boolean create) {
        var server=ServerLifecycleHooks.getCurrentServer();
        if(server==null || !server.isSameThread())return null;
        var data=meta();
        var storage=server.overworld().getDataStorage();
        if(data.hasUUID("Id"))return storage.get(CosmicLedger.FACTORY,filename(data.getUUID("Id")));
        if(!data.isEmpty() || !create)return null;
        var id=UUID.randomUUID();
        var ledger=new CosmicLedger();ledger.setDirty();
        storage.set(filename(id),ledger);
        var next=new CompoundTag();next.putUUID("Id",id);next.putInt("Version",1);
        writeMeta(next);return ledger;
    }
    private void writeMeta(CompoundTag data){
        CustomData.update(DataComponents.CUSTOM_DATA,stack,root->root.put(DATA,data));
    }
    private void changed(CosmicLedger ledger) {
        ledger.revision++;ledger.setDirty();
        var data=meta().copy();
        data.putInt("Types",ledger.types());
        data.putByteArray("Total",ledger.total().toByteArray());
        writeMeta(data);
        if(host!=null)host.saveChanges();
    }
    public BigInteger exactAmount(AEKey key){var l=ledger(false);return l==null?BigInteger.ZERO:l.amount(key);}
    public BigInteger exactTotal(){var l=ledger(false);return l==null?BigInteger.ZERO:l.total();}
    public int types(){var l=ledger(false);return l==null?0:l.types();}
    private boolean allowed(AEKey key) {
        if(key==null || !AEKeyTypes.getAll().contains(key.getType()))return false;
        if(key instanceof AEItemKey item) {
            var nested=item.getReadOnlyStack();
            if(nested.getItem() instanceof CosmicCellItem)return false;
            var cell=StorageCells.getCellInventory(nested,null);
            if(cell!=null && !cell.canFitInsideCell())return false;
        }
        return true;
    }
    @Override public long insert(AEKey key,long amount,Actionable mode,IActionSource source){
        return amount<=0?0:insertExact(key,BigInteger.valueOf(amount),mode,source).longValueExact();
    }
    public BigInteger insertExact(AEKey key,BigInteger amount,Actionable mode,IActionSource source){
        if(amount.signum()<=0 || !CosmicAmounts.fits(amount) || !allowed(key))return BigInteger.ZERO;
        var ledger=ledger(false);
        if(ledger==null && !meta().isEmpty())return BigInteger.ZERO;
        if(ledger!=null && ledger.sealed)return BigInteger.ZERO;
        var before=ledger==null?BigInteger.ZERO:ledger.total();
        var delta=amount;
        if(!CosmicAmounts.fits(before.add(delta)))return BigInteger.ZERO;
        if(mode==Actionable.SIMULATE)return amount;
        var server=ServerLifecycleHooks.getCurrentServer();
        if(server==null || !server.isSameThread())return BigInteger.ZERO;
        // Serialization must succeed and round-trip before a new resource is accepted.
        CompoundTag encoded;
        try {
            var existing=ledger==null?null:ledger.entries.get(key);
            if(existing!=null)encoded=existing.keyTag();
            else {
                encoded=key.toTagGeneric(server.registryAccess());
                var decoded=AEKey.fromTagGeneric(server.registryAccess(),encoded);
                if(!key.equals(decoded))return BigInteger.ZERO;
            }
        } catch(RuntimeException ex){return BigInteger.ZERO;}
        if(ledger==null)ledger=ledger(true);
        if(ledger==null)return BigInteger.ZERO;
        var previous=ledger.amount(key);
        ledger.entries.put(key,new CosmicLedger.Entry(encoded,previous.add(delta)));
        ledger.total=before.add(delta);changed(ledger);return amount;
    }
    @Override public long extract(AEKey key,long amount,Actionable mode,IActionSource source){
        return amount<=0?0:extractExact(key,BigInteger.valueOf(amount),mode,source).longValueExact();
    }
    public BigInteger extractExact(AEKey key,BigInteger amount,Actionable mode,IActionSource source){
        if(amount.signum()<=0 || key==null)return BigInteger.ZERO;
        var ledger=ledger(false);
        if(ledger==null || ledger.sealed)return BigInteger.ZERO;
        var entry=ledger.entries.get(key);if(entry==null)return BigInteger.ZERO;
        var removed=entry.amount().min(amount);
        if(mode==Actionable.MODULATE && removed.signum()>0){
            var delta=removed;var remaining=entry.amount().subtract(delta);
            if(remaining.signum()==0)ledger.entries.remove(key);
            else ledger.entries.put(key,new CosmicLedger.Entry(entry.keyTag(),remaining));
            ledger.total=ledger.total.subtract(delta);changed(ledger);
        }
        return removed;
    }
    public java.util.Map<AEKey,BigInteger> exactSnapshot(){
        var l=ledger(false);if(l==null||l.sealed)return java.util.Map.of();
        var result=new java.util.LinkedHashMap<AEKey,BigInteger>();
        l.entries.forEach((key,entry)->result.put(key,entry.amount()));return java.util.Map.copyOf(result);
    }
    @Override public void getAvailableStacks(KeyCounter out){
        var ledger=ledger(false);if(ledger==null || ledger.sealed)return;
        CosmicCounterScope.markCosmic();
        if(!CosmicCounterScope.first(meta().getUUID("Id")))return;
        for(var e:ledger.entries.entrySet()){
            long current=out.get(e.getKey());long value=e.getValue().amount().min(LONG).longValueExact();
            out.set(e.getKey(),current<0?Long.MAX_VALUE:current+Math.min(value,Long.MAX_VALUE-current));
        }
    }
    @Override public boolean isPreferredStorageFor(AEKey key,IActionSource source){var l=ledger(false);return l!=null&&!l.sealed&&l.entries.containsKey(key);}
    @Override public CellState getStatus(){var l=ledger(false);return l==null?(meta().isEmpty()?CellState.EMPTY:CellState.FULL):l.sealed?CellState.FULL:l.types()==0?CellState.EMPTY:CellState.NOT_EMPTY;}
    @Override public boolean canFitInsideCell(){return meta().isEmpty();}
    public void refreshSummary(){
        var l=ledger(false);if(l==null)return;
        var old=meta();
        if(old.getInt("Types")!=l.types()||!java.util.Arrays.equals(old.getByteArray("Total"),l.total().toByteArray())){
            var next=old.copy();next.putInt("Types",l.types());next.putByteArray("Total",l.total().toByteArray());writeMeta(next);
        }
    }
    @Override public double getIdleDrain(){return 0;}
    @Override public Component getDescription(){return stack.getHoverName();}
    @Override public void persist(){var l=ledger(false);if(l!=null)l.setDirty();}
}
