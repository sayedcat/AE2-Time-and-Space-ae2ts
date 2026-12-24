package org.ae2ts.ae2ts.storage.cosmic;

import appeng.api.stacks.AEKey;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.world.level.saveddata.SavedData;
import java.math.BigInteger;
import java.util.*;

public final class CosmicLedger extends SavedData {
    public static final Factory<CosmicLedger> FACTORY=new Factory<>(CosmicLedger::new,CosmicLedger::load);
    public record Entry(CompoundTag keyTag, BigInteger amount) {}
    final Map<AEKey,Entry> entries=new LinkedHashMap<>();
    private final List<CompoundTag> unresolved=new ArrayList<>();
    private CompoundTag preserved;
    BigInteger total=BigInteger.ZERO;
    boolean sealed;
    public long revision;
    public CosmicLedger() {}
    public int types(){return entries.size()+unresolved.size();}
    public BigInteger total(){return total;}
    public BigInteger amount(AEKey key){var e=entries.get(key);return e==null?BigInteger.ZERO:e.amount();}

    private static CosmicLedger load(CompoundTag root,HolderLookup.Provider registries) {
        var ledger=new CosmicLedger(); ledger.preserved=root.copy();
        try {
            if(root.getInt("Version")!=1 || !root.contains("Entries",Tag.TAG_LIST))throw new IllegalArgumentException("Cosmic disk version");
            var list=root.getList("Entries",Tag.TAG_COMPOUND);
            for(int i=0;i<list.size();i++) {
                var row=list.getCompound(i);
                var amount=new BigInteger(row.getByteArray("Amount"));
                if(amount.signum()<=0 || !CosmicAmounts.fits(amount))throw new IllegalArgumentException("Cosmic amount");
                ledger.total=ledger.total.add(amount);
                var tag=row.getCompound("Key");
                AEKey key=AEKey.fromTagGeneric(registries,tag);
                // AE's missing-content surrogate must not replace the original resource.
                boolean missing=key==null;
                if(!missing&&!tag.equals(key.toTagGeneric(registries)))missing=true;
                if(missing) {ledger.unresolved.add(row.copy());continue;}
                var old=ledger.entries.get(key);
                ledger.entries.put(key,new Entry(tag.copy(),old==null?amount:old.amount().add(amount)));
            }
            if(!CosmicAmounts.fits(ledger.total))throw new IllegalArgumentException("Cosmic total");
            ledger.preserved=null;
        } catch(RuntimeException ex) {
            ledger.sealed=true; // Preserve malformed/unknown schema intact; never turn it into an empty writable disk.
        }
        return ledger;
    }
    @Override public CompoundTag save(CompoundTag root,HolderLookup.Provider registries) {
        if(preserved!=null)return preserved.copy();
        root.putInt("Version",1);
        var rows=new ListTag();
        for(var e:entries.values()) {
            var row=new CompoundTag();row.put("Key",e.keyTag().copy());row.putByteArray("Amount",e.amount().toByteArray());rows.add(row);
        }
        for(var row:unresolved)rows.add(row.copy());
        root.put("Entries",rows);return root;
    }
}
