package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.stacks.AEKey;
import appeng.menu.me.crafting.CraftingStatusEntry;
import net.minecraft.network.RegistryFriendlyByteBuf;

public final class ExactStatusEntry extends CraftingStatusEntry {
    public final ExactCount stored, active, pending;
    public final boolean fixedOrder;
    public final boolean completed;
    public ExactStatusEntry(long serial, AEKey key, ExactCount stored, ExactCount active, ExactCount pending) {
        this(serial,key,stored,active,pending,false);
    }
    public ExactStatusEntry(long serial,AEKey key,ExactCount stored,ExactCount active,ExactCount pending,boolean fixedOrder){
        this(serial,key,stored,active,pending,fixedOrder,false);
    }
    public ExactStatusEntry(long serial,AEKey key,ExactCount stored,ExactCount active,ExactCount pending,boolean fixedOrder,boolean completed){
        super(serial,key,0,0,0);this.stored=stored;this.active=active;this.pending=pending;this.fixedOrder=fixedOrder;this.completed=completed;
    }
    @Override public long getStoredAmount(){return stored.isZero()?0:1;}
    @Override public long getActiveAmount(){return active.isZero()?0:1;}
    @Override public long getPendingAmount(){return pending.isZero()?0:1;}
    @Override public boolean isDeleted(){return !completed&&stored.isZero()&&active.isZero()&&pending.isZero();}
    @Override public int compareTo(CraftingStatusEntry other){
        if(!(other instanceof ExactStatusEntry e))return super.compareTo(other);
        if(fixedOrder&&e.fixedOrder){
            int group=Boolean.compare(completed,e.completed);
            if(group!=0)return group;
            return Long.compare(getSerial(),e.getSerial());
        }
        // Native comparator: active + pending descending, then stored descending.
        // Exact arithmetic preserves the same rule for quantities beyond long.
        int c=e.active.add(e.pending).compareTo(active.add(pending));
        return c==0?e.stored.compareTo(stored):c;
    }
    public String format(ExactCount count,appeng.api.stacks.AmountFormat format){
        var bounded=count.asLong();
        if(bounded.isPresent())return getWhat().formatAmount(bounded.getAsLong(),format);
        int unit=getWhat().getAmountPerUnit();
        return unit==1?count.display():"("+count.display()+") / "+unit+" "+getWhat().getType().getUnitSymbol();
    }
    public void writeExact(RegistryFriendlyByteBuf b){
        b.writeVarLong(-1);b.writeVarInt(completed?3:fixedOrder?2:1);b.writeVarLong(getSerial());AEKey.writeKey(b,getWhat());
        b.writeUtf(stored.encode(),65536);b.writeUtf(active.encode(),65536);b.writeUtf(pending.encode(),65536);
    }
    public static ExactStatusEntry readExact(RegistryFriendlyByteBuf b){
        int version=b.readVarInt();if(version<1||version>3)throw new IllegalArgumentException("Unknown exact status version");
        return new ExactStatusEntry(b.readVarLong(),java.util.Objects.requireNonNull(AEKey.readKey(b)),
                count(b),count(b),count(b),version>=2,version==3);
    }
    private static ExactCount count(RegistryFriendlyByteBuf b){
        var n=ExactCount.decode(b.readUtf(65536));
        if(n.signum()<0)throw new IllegalArgumentException("Negative status quantity");return n;
    }
}
