package org.ae2ts.ae2ts.terminal;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.parts.AEBasePart;
import appeng.me.storage.NetworkStorage;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import java.lang.ref.WeakReference;
import java.math.BigInteger;
import java.util.*;

public final class TerminalFlowTracker {
    private static final Map<NetworkStorage,List<WeakReference<SpacetimeInventoryTerminalPart>>> WATCHERS=new WeakHashMap<>();
    private static final Map<NetworkStorage,Activity> ACTIVITY=new WeakHashMap<>();
    public static final int RECENT_TICKS=1200,MAX_ITEMS=1024;
    public static final class ItemFlow {
        public final appeng.api.stacks.AEItemKey key;
        public final Ledger ledger=new Ledger();
        public long lastTick;
        private ItemFlow(appeng.api.stacks.AEItemKey key){this.key=key;}
    }
    private static final class Activity {
        final LinkedHashMap<appeng.api.stacks.AEItemKey,ItemFlow> items=new LinkedHashMap<>(16,.75f,true);
        long nextPrune;
        void record(appeng.api.stacks.AEItemKey key,Source source,boolean input,long amount,long tick){
            if(tick>=nextPrune){items.values().removeIf(v->tick-v.lastTick>=RECENT_TICKS);nextPrune=tick+20;}
            var row=items.computeIfAbsent(key,ItemFlow::new);row.lastTick=tick;
            // Detailed source histories are bounded separately for every overview item.
            if(!row.ledger.rows.containsKey(source.id())&&row.ledger.rows.size()>=64)
                source=new Source("overview:other","gui.ae2ts.flow.other","");
            row.ledger.record(source,input,amount,tick);
            while(items.size()>MAX_ITEMS)items.remove(items.keySet().iterator().next());
        }
    }
    public static List<ItemFlow> recent(SpacetimeInventoryTerminalPart part){
        var grid=part.getMainNode().getGrid();
        if(!part.getMainNode().isActive()||grid==null||!(grid.getStorageService().getInventory() instanceof NetworkStorage storage))return List.of();
        var activity=ACTIVITY.get(storage);if(activity==null)return List.of();long tick=part.getLevel().getGameTime();
        return activity.items.values().stream().filter(v->tick>=v.lastTick&&tick-v.lastTick<RECENT_TICKS).toList();
    }
    public static void attach(SpacetimeInventoryTerminalPart part,NetworkStorage storage){
        detach(part);
        WATCHERS.computeIfAbsent(storage,k->new ArrayList<>()).add(new WeakReference<>(part));
    }
    public static void detach(SpacetimeInventoryTerminalPart part){
        WATCHERS.values().removeIf(list->{list.removeIf(ref->ref.get()==null||ref.get()==part);return list.isEmpty();});
    }
    public static void record(NetworkStorage storage,AEKey key,long amount,Actionable mode,IActionSource source,boolean input){
        if(mode!=Actionable.MODULATE||amount<=0||WATCHERS.isEmpty())return;
        publish(storage,key,amount,input,source,null);
        TerminalFlowLinks.forward(storage,key,amount,input,source,null);
    }
    private static final Source VOID_CELL = new Source("extendedae:void_cell", "item.extendedae.void_cell", "", "extendedae:void_cell");
    public static void generated(NetworkStorage storage,AEKey key,long amount){
        if(storage==null||amount<=0||WATCHERS.isEmpty())return;
        publish(storage,key,amount,true,null,VOID_CELL);
        TerminalFlowLinks.forward(storage,key,amount,true,null,VOID_CELL);
    }
    static void publish(NetworkStorage storage,AEKey key,long amount,boolean input,IActionSource action,Source description){
        var list=WATCHERS.get(storage);if(list==null)return;
        boolean recorded=false;
        for(var ref:list){
            var part=ref.get();
            if(part==null||!part.tracks(storage))continue;
            if(description==null)description=source(action);
            if(!recorded&&key instanceof appeng.api.stacks.AEItemKey item){
                ACTIVITY.computeIfAbsent(storage,k->new Activity()).record(item,description,input,amount,part.getLevel().getGameTime());recorded=true;
            }
            if(!part.matchesFlowKey(key))continue;
            part.flows().record(description,input,amount,part.getLevel().getGameTime());
            part.markFlowDirty();
        }
    }
    private static Source source(IActionSource source){
        var machine=source.machine().orElse(null);
        var node=machine==null?null:machine.getActionableNode();
        var owner=node==null?machine:node.getOwner();
        BlockEntity be=owner instanceof BlockEntity b?b:owner instanceof AEBasePart p?p.getBlockEntity():null;
        String name=node!=null&&node.getVisualRepresentation()!=null
                ?node.getVisualRepresentation().toStack().getDescriptionId():"";
        var visual=node==null?null:node.getVisualRepresentation();
        String icon=visual instanceof appeng.api.stacks.AEItemKey item
                ?BuiltInRegistries.ITEM.getKey(item.getItem()).toString():"";
        if(be!=null&&be.getLevel()!=null){
            var pos=be.getBlockPos();
            String side=owner instanceof AEBasePart p?" / "+p.getSide().getName():"";
            var dim=be.getLevel().dimension().location().toString();
            String location=dim+" ["+pos.getX()+", "+pos.getY()+", "+pos.getZ()+"]"+side;
            if(name.isEmpty())name=be.getBlockState().getBlock().getDescriptionId();
            if(icon.isEmpty()&&be.getBlockState().getBlock().asItem()!=Items.AIR)
                icon=BuiltInRegistries.ITEM.getKey(be.getBlockState().getBlock().asItem()).toString();
            // Player-operated terminals remain identifiable as devices.
            return new Source(location,name,location,icon);
        }
        if(source.player().isPresent()){
            var player=source.player().get();return new Source("player:"+player.getUUID(),player.getName().getString(),"Player","minecraft:player_head");
        }
        return new Source("unknown","gui.ae2ts.flow.unknown","");
    }
    public record Source(String id,String name,String location,String icon){
        public Source(String id,String name,String location){this(id,name,location,"");}
    }
    private static String savedIcon(String icon,String name,String id){
        var parsed=ResourceLocation.tryParse(icon);
        if(parsed!=null&&BuiltInRegistries.ITEM.containsKey(parsed))return icon;
        if(id.startsWith("player:"))return "minecraft:player_head";
        if(name.startsWith("item.")||name.startsWith("block."))
            for(var item:BuiltInRegistries.ITEM)if(item!=Items.AIR&&item.getDescriptionId().equals(name))
                return BuiltInRegistries.ITEM.getKey(item).toString();
        return "";
    }
    public static final class Counter {
        public BigInteger total=BigInteger.ZERO;
        private final BigInteger[] buckets=new BigInteger[20];
        private final long[] stamps=new long[20];
        void add(long n,long tick){
            total=total.add(BigInteger.valueOf(n));int i=Math.floorMod(tick,20);
            if(stamps[i]!=tick){stamps[i]=tick;buckets[i]=BigInteger.ZERO;}
            buckets[i]=(buckets[i]==null?BigInteger.ZERO:buckets[i]).add(BigInteger.valueOf(n));
        }
        public BigInteger rate(long tick){
            var sum=BigInteger.ZERO;
            for(int i=0;i<20;i++)if(buckets[i]!=null&&tick>=stamps[i]&&tick-stamps[i]<20)sum=sum.add(buckets[i]);
            return sum;
        }
        private void reset(){total=BigInteger.ZERO;Arrays.fill(buckets,null);Arrays.fill(stamps,0);}
    }
    public static final class Row {
        public Source source;
        public final Counter input=new Counter(),output=new Counter();
        Row(Source source){this.source=source;}
    }
    public static final class Ledger {
        public final LinkedHashMap<String,Row> rows=new LinkedHashMap<>();
        public final Counter input=new Counter(),output=new Counter();
        public void record(Source source,boolean in,long n,long tick){
            var selected=source;
            var row=rows.computeIfAbsent(source.id(),id->new Row(selected));
            if(!source.icon().isEmpty()&&!source.equals(row.source))row.source=source;
            (in?row.input:row.output).add(n,tick);(in?input:output).add(n,tick);
        }
        public Ledger copy(){
            var result=new Ledger();copyCounter(input,result.input);copyCounter(output,result.output);
            for(var entry:rows.entrySet()){var row=new Row(entry.getValue().source);copyCounter(entry.getValue().input,row.input);copyCounter(entry.getValue().output,row.output);result.rows.put(entry.getKey(),row);}
            return result;
        }
        private static void copyCounter(Counter from,Counter to){to.total=from.total;System.arraycopy(from.buckets,0,to.buckets,0,20);System.arraycopy(from.stamps,0,to.stamps,0,20);}
        public net.minecraft.nbt.CompoundTag save(){
            var tag=new net.minecraft.nbt.CompoundTag();var list=new net.minecraft.nbt.ListTag();
            for(var row:rows.values()){
                var r=new net.minecraft.nbt.CompoundTag();r.putString("Id",row.source.id());r.putString("Name",row.source.name());r.putString("Location",row.source.location());
                r.putString("Icon",row.source.icon());
                r.putString("In",row.input.total.toString());r.putString("Out",row.output.total.toString());list.add(r);
            }tag.put("Rows",list);return tag;
        }
        public void load(net.minecraft.nbt.CompoundTag tag){
            rows.clear();input.reset();output.reset();
            var list=tag.getList("Rows",10);
            for(int i=0;i<list.size();i++){
                var r=list.getCompound(i);var row=new Row(new Source(r.getString("Id"),r.getString("Name"),r.getString("Location"),
                        savedIcon(r.getString("Icon"),r.getString("Name"),r.getString("Id"))));
                try{row.input.total=new BigInteger(r.getString("In")).max(BigInteger.ZERO);row.output.total=new BigInteger(r.getString("Out")).max(BigInteger.ZERO);}catch(NumberFormatException ignored){continue;}
                var previous=rows.put(row.source.id(),row);
                if(previous!=null){input.total=input.total.subtract(previous.input.total);output.total=output.total.subtract(previous.output.total);}
                input.total=input.total.add(row.input.total);output.total=output.total.add(row.output.total);
            }
        }
    }
    private TerminalFlowTracker(){}
}
