package org.ae2ts.ae2ts.genesis;

import appeng.api.config.*;
import appeng.api.ids.AEComponents;
import appeng.api.implementations.blockentities.IChestOrDrive;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.*;
import appeng.blockentity.storage.*;
import appeng.items.tools.powered.WirelessTerminalItem;
import appeng.items.storage.BasicStorageCell;
import appeng.me.cells.BasicCellInventory;
import appeng.parts.storagebus.StorageBusPart;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.chunk.storage.*;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.*;
import org.ae2ts.ae2ts.terminal.TerminalStorageView;

public final class GenesisOffline {
    private static final String LINK="ae2ts:genesis_link";
    private static final Map<ServerPlayer,Transaction> TRANSACTIONS=new WeakHashMap<>();
    private static final Map<ServerPlayer,Map<String,OfflineStorage>> VIEWS=new WeakHashMap<>();
    public static void forget(MinecraftServer server){TRANSACTIONS.keySet().removeIf(p->p.server==server);VIEWS.keySet().removeIf(p->p.server==server);}
    private static void invalidate(ServerPlayer p){var views=VIEWS.remove(p);if(views!=null)for(var view:views.values()){view.cached=null;view.cachedTick=Integer.MIN_VALUE;}}
    public static boolean marked(ItemStack stack){
        var tag=link(stack);
        if(!(stack.getItem() instanceof WirelessTerminalItem terminal)||!tag.contains("Target"))return false;
        var target=GlobalPos.CODEC.parse(NbtOps.INSTANCE,tag.get("Target")).result().orElse(null);
        return target!=null&&target.equals(terminal.getLinkedPosition(stack));
    }
    private static CompoundTag link(ItemStack stack){return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(LINK);}
    /** Capture exact mounted source locations while the source is online. Never transfer resources here. */
    public static void prepare(ServerPlayer p,GenesisLedger ledger)throws IOException {
        var data=ledger.data();var networks=data.getCompound("Networks");
        var markers=new IdentityHashMap<ItemStack,CompoundTag>();
        List<ItemStack> terminals=new ArrayList<>();for(int i=0;i<p.getInventory().getContainerSize();i++){
            var stack=p.getInventory().getItem(i);if(stack.getItem() instanceof WirelessTerminalItem)terminals.add(stack);
        }
        for(var stack:terminals){
            if(marked(stack)&&foreign(p,stack))continue;
            var terminal=(WirelessTerminalItem)stack.getItem();var target=terminal.getLinkedPosition(stack);if(target==null)continue;
            var grid=terminal.getLinkedGrid(stack,p.level(),null);if(grid==null)throw new IOException("Wireless target is not loaded: "+target);
            if(!grid.getEnergyService().isNetworkPowered()||grid.getPathingService().isNetworkBooting())throw new IOException("Wireless source is not ready: "+target);
            if(!(grid.getStorageService() instanceof TerminalStorageView table))throw new IOException("Missing AE mount table");
            var sources=new ListTag();var seen=new HashSet<String>();var containers=new HashMap<String,CompoundTag>();
            for(var provider:table.ae2ts$storageProviders()){
                if(!provider.node().isActive())continue;Object owner=provider.node().getOwner();
                if(owner instanceof IChestOrDrive drive&&owner instanceof BlockEntity be){
                    if(!(be instanceof DriveBlockEntity)&&!(be instanceof MEChestBlockEntity))throw new IOException("Unsupported drive: "+be.getType());
                    for(int slot=0;slot<drive.getCellCount();slot++){
                        var inventory=drive.getCellInventory(slot);if(inventory==null||!provider.inventories().contains(inventory))continue;
                        var original=drive.getOriginalCellInventory(slot);
                        if(!(original instanceof BasicCellInventory))throw new IOException("Unsupported offline cell: "+drive.getCellItem(slot));
                        original.persist();be.setChanged();
                        var ref=reference(be);ref.putInt("Slot",be instanceof MEChestBlockEntity?1:slot);ref.putBoolean("Cell",true);
                        if(seen.add(ref.toString()))sources.add(ref);
                    }
                }else if(owner instanceof StorageBusPart bus){
                    var level=bus.getLevel();var pos=bus.getBlockEntity().getBlockPos().relative(bus.getSide());var be=level.getBlockEntity(pos);
                    if(!(be instanceof ChestBlockEntity)&&!(be instanceof BarrelBlockEntity))throw new IOException("Unsupported offline external storage: "+pos);
                    if(be instanceof ChestBlockEntity&&be.getBlockState().getValue(net.minecraft.world.level.block.ChestBlock.TYPE)!=net.minecraft.world.level.block.state.properties.ChestType.SINGLE)throw new IOException("Offline double chests are not supported: "+pos);
                    var container=(net.minecraft.world.Container)be;
                    if(container.getContainerSize()!=27)throw new IOException("Unsupported container size");
                    var ref=reference(be);ref.putBoolean("Cell",false);
                    var allowed=new ListTag();
                    // Preserve extraction filters/permissions as the finite set actually extractable at departure.
                    var counts=new KeyCounter();for(var inv:provider.inventories())inv.getAvailableStacks(counts);
                    for(var entry:counts){long n=0;for(var inv:provider.inventories())n=Math.max(n,inv.extract(entry.getKey(),1,Actionable.SIMULATE,new appeng.me.helpers.PlayerSource(p)));
                        if(n>0)allowed.add(entry.getKey().toTagGeneric(p.registryAccess()));}
                    String identity=ref.getString("Dimension")+"/"+ref.getLong("Pos");
                    var prior=containers.get(identity);
                    if(prior==null){ref.put("Allowed",allowed);containers.put(identity,ref);sources.add(ref);}
                    else {var union=prior.getList("Allowed",Tag.TAG_COMPOUND);for(var entry:allowed)if(!union.contains(entry))union.add(entry);}
                }else if(!provider.inventories().isEmpty())throw new IOException("Unsupported offline storage provider: "+owner.getClass().getName());
            }
            if(sources.size()>256)throw new IOException("Offline bridge supports at most 256 storage sources per terminal");
            String id=UUID.randomUUID().toString();var network=new CompoundTag();network.putString("World",ledger.world.getFileName().toString());network.put("Sources",sources);networks.put(id,network);
            var metadata=new CompoundTag();metadata.putUUID("Lineage",ledger.id());metadata.putString("Network",id);metadata.put("Target",GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE,target).getOrThrow());
            markers.put(stack,metadata);
        }
        data.put("Networks",networks);ledger.update(data);
        markers.forEach((stack,metadata)->CustomData.update(DataComponents.CUSTOM_DATA,stack,t->t.put(LINK,metadata)));
    }
    private static CompoundTag reference(BlockEntity be){
        var tag=new CompoundTag();tag.putString("Dimension",be.getLevel().dimension().location().toString());tag.putLong("Pos",be.getBlockPos().asLong());
        tag.putString("Type",net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).toString());return tag;
    }
    public static boolean eligible(Player player,ItemStack stack){
        if(!(player instanceof ServerPlayer p))return false;var ledger=GenesisLedger.get(p.server);var tag=link(stack);
        return marked(stack)&&ledger!=null&&ledger.owns(p)&&tag.hasUUID("Lineage")&&ledger.id().equals(tag.getUUID("Lineage"))
                &&ledger.data().getCompound("Networks").contains(tag.getString("Network"));
    }
    public static MEStorage storage(Player player,ItemStack stack){
        if(!eligible(player,stack))return null;var p=(ServerPlayer)player;String id=link(stack).getString("Network");
        return VIEWS.computeIfAbsent(p,k->new HashMap<>()).computeIfAbsent(id,k->new OfflineStorage(p,id));
    }
    public static boolean foreign(Player player,ItemStack stack){
        if(!marked(stack))return false;if(!(player instanceof ServerPlayer p))return true;
        var ledger=GenesisLedger.get(p.server);if(ledger==null)return true;
        var network=ledger.data().getCompound("Networks").getCompound(link(stack).getString("Network"));
        return !network.getString("World").equals(ledger.world.getFileName().toString());
    }
    public static void begin(ServerPlayer p)throws IOException {
        if(TRANSACTIONS.containsKey(p))return;var ledger=GenesisLedger.get(p.server);if(ledger==null)return;
        if(ledger.data().contains("Pending"))throw new IOException("Previous offline transaction requires recovery");
        ledger.snapshot(p);TRANSACTIONS.put(p,new Transaction(p,ledger));
    }
    public static void abort(ServerPlayer p){
        var tx=TRANSACTIONS.remove(p);if(tx==null)return;
        try{p.load(tx.before);p.containerMenu.setCarried(ItemStack.parseOptional(p.registryAccess(),tx.cursor));}
        finally{invalidate(p);try{tx.close();}catch(IOException e){throw new IllegalStateException(e);}}
    }
    public static void finish(ServerPlayer p)throws IOException {
        var tx=TRANSACTIONS.remove(p);if(tx==null)return;
        try{
            var next=tx.ledger.data();next.put("Player",p.saveWithoutId(new CompoundTag()));next.put("Carried",p.containerMenu.getCarried().saveOptional(p.registryAccess()));
            try{GenesisQuests.capture(p,next);}catch(IOException e){p.load(tx.before);p.containerMenu.setCarried(ItemStack.parseOptional(p.registryAccess(),tx.cursor));throw e;}
            next.put("Pending",tx.pending());
            try{tx.ledger.update(next);}catch(IOException e){p.load(tx.before);p.containerMenu.setCarried(ItemStack.parseOptional(p.registryAccess(),tx.cursor));throw e;}
            tx.apply();next.remove("Pending");tx.ledger.update(next);
        }finally{invalidate(p);tx.close();}
    }
    public static void recover(GenesisLedger ledger)throws IOException {
        var data=ledger.data();if(!data.contains("Pending"))return;
        try(var tx=new Transaction(null,ledger)){
            var list=data.getList("Pending",Tag.TAG_COMPOUND);
            for(int i=0;i<list.size();i++){var entry=list.getCompound(i);tx.write(entry.getString("World"),entry.getString("Dimension"),new ChunkPos(entry.getInt("X"),entry.getInt("Z")),entry.getCompound("Chunk"));}
            tx.apply();data.remove("Pending");ledger.update(data);
        }
    }
    private static final class Transaction implements AutoCloseable {
        final ServerPlayer player;final GenesisLedger ledger;
        final CompoundTag before,cursor;
        final Map<String,LevelStorageSource.LevelStorageAccess> locks=new HashMap<>();
        final Map<String,RegionFile> regions=new HashMap<>();final Map<String,CompoundTag> chunks=new LinkedHashMap<>();final Set<String> dirty=new HashSet<>();
        Transaction(ServerPlayer p,GenesisLedger l){player=p;ledger=l;before=p==null?null:p.saveWithoutId(new CompoundTag());cursor=p==null?null:(CompoundTag)p.containerMenu.getCarried().saveOptional(p.registryAccess());}
        String key(String world,String dimension,ChunkPos pos){return world+"|"+dimension+"|"+pos.x+"|"+pos.z;}
        RegionFile region(String world,String dimension,ChunkPos pos)throws IOException {
            if(player!=null&&world.equals(ledger.world.getFileName().toString()))throw new IOException("Offline access to running world refused");
            GenesisFiles.child(ledger.saves,world);
            boolean current=world.equals(ledger.world.getFileName().toString());
            if(!current&&!locks.containsKey(world))try{locks.put(world,LevelStorageSource.createDefault(ledger.saves).validateAndCreateAccess(world));}catch(Exception e){throw new IOException("Source world is in use",e);}
            String id=world+"|"+dimension+"|"+pos.getRegionX()+"|"+pos.getRegionZ();var r=regions.get(id);if(r!=null)return r;
            var dim=ResourceKey.create(Registries.DIMENSION,ResourceLocation.parse(dimension));
            var folder=(current?DimensionType.getStorageFolder(dim,ledger.world):locks.get(world).getDimensionPath(dim)).resolve("region");Path path=folder.resolve("r."+pos.getRegionX()+"."+pos.getRegionZ()+".mca");
            if(!Files.isRegularFile(path))throw new IOException("Missing source region");
            r=new RegionFile(new RegionStorageInfo(world,dim,"genesis"),path,folder,true);regions.put(id,r);return r;
        }
        CompoundTag read(String world,String dimension,ChunkPos pos)throws IOException {
            String key=key(world,dimension,pos);if(chunks.containsKey(key))return chunks.get(key);
            try(var input=region(world,dimension,pos).getChunkDataInputStream(pos)){if(input==null)throw new IOException("Missing source chunk");var tag=NbtIo.read(input);chunks.put(key,tag);return tag;}
        }
        void write(String world,String dimension,ChunkPos pos,CompoundTag tag)throws IOException {region(world,dimension,pos);String key=key(world,dimension,pos);chunks.put(key,tag);dirty.add(key);}
        ListTag pending(){var list=new ListTag();for(var key:dirty){String[] bits=key.split("\\|");var tag=new CompoundTag();tag.putString("World",bits[0]);tag.putString("Dimension",bits[1]);tag.putInt("X",Integer.parseInt(bits[2]));tag.putInt("Z",Integer.parseInt(bits[3]));tag.put("Chunk",chunks.get(key).copy());list.add(tag);}return list;}
        void apply()throws IOException {for(var key:dirty){String[] b=key.split("\\|");var pos=new ChunkPos(Integer.parseInt(b[2]),Integer.parseInt(b[3]));try(var out=region(b[0],b[1],pos).getChunkDataOutputStream(pos)){NbtIo.write(chunks.get(key),out);}}for(var r:regions.values())r.flush();}
        @Override public void close()throws IOException {IOException error=null;for(var r:regions.values())try{r.close();}catch(IOException e){error=e;}for(var access:locks.values())try{access.close();}catch(IOException e){error=e;}if(error!=null)throw error;}
    }
    private static final class OfflineStorage implements MEStorage {
        final ServerPlayer p;final String network;
        KeyCounter cached;int cachedTick=Integer.MIN_VALUE;
        long cachedRevision=-1;
        OfflineStorage(ServerPlayer p,String network){this.p=p;this.network=network;}
        @Override public Component getDescription(){return Component.translatable("ae2ts.genesis.offline");}
        @Override public void getAvailableStacks(KeyCounter out){
            var ledger=GenesisLedger.get(p.server);
            if(ledger!=null&&!TRANSACTIONS.containsKey(p)&&cached!=null&&cachedRevision==ledger.revision()&&p.server.getTickCount()-cachedTick<20){out.addAll(cached);return;}
            var result=new KeyCounter();
            try{run(null,0,Actionable.SIMULATE,result);out.addAll(result);cached=result;cachedTick=p.server.getTickCount();cachedRevision=ledger==null?-1:ledger.revision();}
            catch(RuntimeException e){com.mojang.logging.LogUtils.getLogger().error("Cannot read offline Genesis storage",e);p.closeContainer();p.sendSystemMessage(Component.translatable("ae2ts.genesis.failed"));}
        }
        @Override public long extract(AEKey key,long amount,Actionable mode,IActionSource source){return amount<=0?0:run(key,amount,mode,null);}
        private long run(AEKey key,long amount,Actionable mode,KeyCounter out){
            if(mode==Actionable.MODULATE){cached=null;cachedTick=Integer.MIN_VALUE;}
            var ledger=GenesisLedger.get(p.server);if(ledger==null||!ledger.owns(p)||ledger.data().contains("Pending"))return 0;
            var tx=TRANSACTIONS.get(p);boolean own=tx==null;if(own&&mode==Actionable.MODULATE)return 0;
            if(own)tx=new Transaction(p,ledger);
            try {
                var n=ledger.data().getCompound("Networks").getCompound(network);String world=n.getString("World");var sources=n.getList("Sources",Tag.TAG_COMPOUND);long extracted=0;
                for(int i=0;i<sources.size();i++){
                    var ref=sources.getCompound(i);String dimension=ref.getString("Dimension");var pos=BlockPos.of(ref.getLong("Pos"));var cp=new ChunkPos(pos);var chunk=tx.read(world,dimension,cp);
                    CompoundTag be=null;var entities=chunk.getList("block_entities",Tag.TAG_COMPOUND);for(int j=0;j<entities.size();j++){var t=entities.getCompound(j);if(t.getInt("x")==pos.getX()&&t.getInt("y")==pos.getY()&&t.getInt("z")==pos.getZ()){be=t;break;}}
                    if(be==null||!be.getString("id").equals(ref.getString("Type")))throw new IOException("Source storage changed");
                    long got=0;
                    if(ref.getBoolean("Cell")){
                        var inv=be.getCompound("inv");String slot="item"+ref.getInt("Slot");var stack=ItemStack.parseOptional(p.registryAccess(),inv.getCompound(slot));
                        var cell=StorageCells.getCellInventory(stack,null);if(!(cell instanceof BasicCellInventory))throw new IOException("Unsupported source cell");
                        if(out!=null)cell.getAvailableStacks(out);else got=cell.extract(key,amount-extracted,mode,new appeng.me.helpers.PlayerSource(p));
                        if(got>0&&mode==Actionable.MODULATE){cell.persist();inv.put(slot,stack.saveOptional(p.registryAccess()));}
                    }else{
                        var allowed=new HashSet<AEKey>();var tags=ref.getList("Allowed",Tag.TAG_COMPOUND);for(int j=0;j<tags.size();j++){var k=AEKey.fromTagGeneric(p.registryAccess(),tags.getCompound(j));if(k!=null)allowed.add(k);}
                        var items=be.getList("Items",Tag.TAG_COMPOUND);
                        for(int j=0;j<items.size();j++){
                            var tag=items.getCompound(j);var stack=ItemStack.parseOptional(p.registryAccess(),tag);var k=AEItemKey.of(stack);if(k==null||!allowed.contains(k))continue;
                            if(out!=null)out.add(k,stack.getCount());else if(k.equals(key)&&extracted+got<amount){long take=Math.min(stack.getCount(),amount-extracted-got);got+=take;if(mode==Actionable.MODULATE){stack.shrink((int)take);var replacement=(CompoundTag)stack.saveOptional(p.registryAccess());replacement.putByte("Slot",tag.getByte("Slot"));items.set(j,replacement);}}
                        }
                    }
                    if(got>0&&mode==Actionable.MODULATE)tx.write(world,dimension,cp,chunk);extracted+=got;if(out==null&&extracted>=amount)break;
                }return extracted;
            }catch(Exception e){throw new IllegalStateException("Offline source access failed; no unjournaled source changes are written",e);}
            finally{if(own)try{tx.close();}catch(IOException e){throw new IllegalStateException(e);}}
        }
    }
    private GenesisOffline(){}
}
