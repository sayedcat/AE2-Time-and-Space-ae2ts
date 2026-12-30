package org.ae2ts.ae2ts.terminal;

import appeng.api.config.*;
import appeng.api.stacks.*;
import appeng.client.gui.me.search.RepoSearch;
import appeng.client.gui.widgets.ISortSource;
import appeng.menu.me.common.GridInventoryEntry;
import appeng.util.prioritylist.IPartitionList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import java.util.*;

/** Presentation only: the repository's real entries and serials are never replaced. */
public final class TerminalGroups {
    private TerminalPartitions preferences=TerminalPartitions.empty();
    public TerminalPartitions preferences(){return preferences;}
    public void preferences(TerminalPartitions value){preferences=value;}
    private final Set<Item> expanded = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Item, AEItemKey> icons = new IdentityHashMap<>();
    public static final class Section extends GridInventoryEntry {
        public final String id,name;
        public final boolean collapsed;
        public Section(String id,String name,int index,boolean collapsed) {
            super(Long.MIN_VALUE/2+index,AEItemKey.of(net.minecraft.world.item.Items.PAPER),0,0,false);
            this.id=id;this.name=name;this.collapsed=collapsed;
        }
    }

    public static final class Header extends GridInventoryEntry {
        public final Item item;
        public final int variants;
        public final boolean expanded;
        public final boolean containsCraftable;
        private Header(AEItemKey icon, List<GridInventoryEntry> entries, boolean expanded) {
            // A presentation-only serial. Screen hooks consume every interaction with this row.
            super(Long.MIN_VALUE + BuiltInRegistries.ITEM.getId(icon.getItem()), icon,
                    total(entries, false), total(entries, true), false);
            this.item=icon.getItem(); this.variants=entries.size(); this.expanded=expanded;
            this.containsCraftable=entries.stream().anyMatch(GridInventoryEntry::isCraftable);
        }
    }

    public boolean toggle(GridInventoryEntry entry) {
        if(entry instanceof Section section){preferences.toggle(section.id);return true;}
        if (!(entry instanceof Header header)) return false;
        if (!expanded.remove(header.item)) expanded.add(header.item);
        return true;
    }

    public void clear() { icons.clear(); expanded.clear(); }

    private static final Comparator<GridInventoryEntry> CRAFTABLE_FIRST = Comparator.comparing(
            entry -> !(entry.isCraftable() || entry instanceof Header header && header.containsCraftable));

    private static int compareAmount(GridInventoryEntry a, GridInventoryEntry b) {
        long left = a.getStoredAmount(), right = b.getStoredAmount();
        int leftUnit = Math.max(1, a.getWhat().getAmountPerUnit());
        int rightUnit = Math.max(1, b.getWhat().getAmountPerUnit());
        if (leftUnit == rightUnit) return Long.compare(left, right);
        // Compare display units exactly. Only cross-multiply remainders, each smaller than an int.
        int whole = Long.compare(left / leftUnit, right / rightUnit);
        return whole != 0 ? whole : Long.compare((left % leftUnit) * rightUnit, (right % rightUnit) * leftUnit);
    }

    public void rebuild(Collection<GridInventoryEntry> entries, ArrayList<GridInventoryEntry> view,
            ArrayList<GridInventoryEntry> pinned, ISortSource sort, RepoSearch search,
            IPartitionList partition, int rowSize, boolean paused) {
        var buckets = new LinkedHashMap<Item, List<GridInventoryEntry>>();
        var rows = new ArrayList<List<GridInventoryEntry>>();
        var nextPinned = new ArrayList<GridInventoryEntry>();
        var pins = new TerminalPins(sort);
        var types = sort.getSortKeyTypes();
        for (var entry : entries) {
            var key=entry.getWhat();
            if (nextPinned.size()<rowSize && pins.isPinned(key)) {
                nextPinned.add(entry); continue;
            }
            if (partition!=null && !partition.isListed(key)) continue;
            if (sort.getSortDisplay()==ViewItems.CRAFTABLE && !entry.isCraftable()) continue;
            if (sort.getSortDisplay()==ViewItems.STORED && entry.getStoredAmount()==0) continue;
            if (!types.contains(key.getType())) continue;
            if (key instanceof AEItemKey item) {
                buckets.computeIfAbsent(item.getItem(), ignored->new ArrayList<>()).add(entry);
            } else if (search.getSearchString().isBlank() || search.matches(entry)) {
                rows.add(List.of(entry));
            }
        }
        boolean byAmount = sort.getSortBy() == SortOrder.AMOUNT;
        boolean descending = sort.getSortDir() == SortDir.DESCENDING;
        Comparator<GridInventoryEntry> amountOrder = TerminalGroups::compareAmount;
        if (descending) amountOrder = amountOrder.reversed();
        // Only break quantity ties by craftability, including inside expanded groups.
        amountOrder = amountOrder.thenComparing(CRAFTABLE_FIRST);
        var variantOrder = (byAmount ? amountOrder : CRAFTABLE_FIRST).thenComparingLong(GridInventoryEntry::getSerial);
        for (var bucket : buckets.entrySet()) {
            var variants=bucket.getValue();
            if (!search.getSearchString().isBlank()) {
                // Real variant names, enchantments, tags and tooltips retain AE's search semantics.
                variants.removeIf(entry->!search.matches(entry));
            }
            if (variants.isEmpty()) continue;
            // Keep an opened header until the user collapses it, even if only one variant remains.
            if (variants.size()==1 && !expanded.contains(bucket.getKey())) { rows.add(List.of(variants.getFirst())); continue; }
            var icon=icons.computeIfAbsent(bucket.getKey(),AEItemKey::of);
            boolean open=expanded.contains(bucket.getKey());
            var header=new Header(icon,variants,open);
            if (open) {
                variants.sort(variantOrder);
                var group=new ArrayList<GridInventoryEntry>(variants.size()+1);
                group.add(header); group.addAll(variants); rows.add(group);
            } else rows.add(List.of(header));
        }
        Comparator<GridInventoryEntry> order = amountOrder;
        if (!byAmount) {
            var names=new IdentityHashMap<AEKey,String>();
            Comparator<GridInventoryEntry> comparator=Comparator.comparing(e->names.computeIfAbsent(e.getWhat(),k->k.getDisplayName().getString()),String.CASE_INSENSITIVE_ORDER);
            if (sort.getSortBy()==SortOrder.MOD) {
                comparator=Comparator.comparing((GridInventoryEntry e)->e.getWhat().getModId(),String.CASE_INSENSITIVE_ORDER).thenComparing(comparator);
            }
            order = CRAFTABLE_FIRST.thenComparing(descending ? comparator.reversed() : comparator);
        }
        if (!paused) rows.sort(Comparator.comparing(List::getFirst, order));
        nextPinned.sort(Comparator.comparing(e->pins.since(e.getWhat())));
        var next=new ArrayList<GridInventoryEntry>();
        var partitions=preferences;
        if(partitions.zones().isEmpty())for(var row:rows)next.addAll(row);
        else {
            var grouped=new LinkedHashMap<String,List<List<GridInventoryEntry>>>();
            for(var zone:partitions.zones())grouped.put(zone.id,new ArrayList<>());
            grouped.put(TerminalPartitions.OTHER,new ArrayList<>());
            for(var row:rows){var key=row.getFirst().getWhat();String zone=key instanceof AEItemKey item?partitions.zoneOf(TerminalPartitions.itemId(item.getItem())):TerminalPartitions.OTHER;grouped.get(zone).add(row);}
            int section=0;
            for(var group:grouped.entrySet()) {
                if(group.getKey().equals(TerminalPartitions.OTHER)){
                    for(var row:group.getValue())next.addAll(row);
                    continue;
                }
                var zone=partitions.find(group.getKey());String name=zone==null?net.minecraft.network.chat.Component.translatable("gui.ae2ts.partitions.other").getString():zone.name;
                boolean closed=partitions.collapsed(group.getKey());
                next.add(new Section(group.getKey(),name,section++,closed));pad(next,rowSize);
                if(!closed){for(var row:group.getValue())next.addAll(row);pad(next,rowSize);}
            }
        }
        if (paused) {
            // Keep occupied slots still while Shift is held; new rows append, removed rows become inert.
            keepSlots(view,next); keepSlots(pinned,nextPinned);
        } else {
            view.clear(); view.addAll(next); pinned.clear(); pinned.addAll(nextPinned);
        }
        icons.keySet().retainAll(buckets.keySet());
    }

    private static void pad(List<GridInventoryEntry> entries,int rowSize){while(entries.size()%Math.max(1,rowSize)!=0)entries.add(null);}

    private static void keepSlots(ArrayList<GridInventoryEntry> old,List<GridInventoryEntry> next) {
        var remaining=new LinkedHashMap<Long,GridInventoryEntry>();
        // During Shift, leave section boundaries and every occupied slot in place.
        // Newly arriving items wait until release rather than moving a later section under the cursor.
        boolean sections=old.stream().anyMatch(e->e instanceof Section);
        for(var entry:next)if(entry!=null)remaining.put(entry.getSerial(),entry);
        for(int i=0;i<old.size();i++) {
            var before=old.get(i);
            if(before==null)continue;
            var updated=remaining.remove(before.getSerial());
            // Headers must never turn into actionable ordinary entries, even when their group vanishes.
            old.set(i,updated!=null?updated:before instanceof Header h?new Header((AEItemKey)h.getWhat(),List.of(),h.expanded):
                    before instanceof Section?before:new GridInventoryEntry(before.getSerial(),before.getWhat(),0,0,false));
        }
        if(!sections)old.addAll(remaining.values());
    }

    private static long total(List<GridInventoryEntry> entries,boolean requestable) {
        long sum=0;
        for(var entry:entries) {
            long amount=requestable?entry.getRequestableAmount():entry.getStoredAmount();
            if(amount>0)sum=amount>Long.MAX_VALUE-sum?Long.MAX_VALUE:sum+amount;
        }
        return sum;
    }
}
