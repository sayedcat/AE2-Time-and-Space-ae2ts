package org.ae2ts.ae2ts.yggdrasil;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.block.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Persisted per-level lifecycle; bounded work, shared blueprint, no per-block tickers. */
@EventBusSubscriber(modid="ae2ts")
public final class YggdrasilGrowth extends SavedData {
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> GROWTH_TICKET=
            net.minecraft.server.level.TicketType.create("ae2ts_yggdrasil_growth",java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong),100);
    public static final Factory<YggdrasilGrowth> FACTORY=new Factory<>(YggdrasilGrowth::new,YggdrasilGrowth::load);
    public static final int GROW=0,FORMED=1,SCAN=2,REPAIR=3;
    public static final class Tree {
        public final BlockPos origin;
        public final int blueprintVersion;
        public int stage=GROW,radius,side,index,scanY;
        public long next;
        public boolean busy;
        private transient CompletableFuture<?> loading;
        private transient long ticketChunk=Long.MIN_VALUE,ticketTick=Long.MIN_VALUE;
        Tree(BlockPos origin,long next){this(origin,next,YggdrasilBlueprint.VERSION);}
        Tree(BlockPos origin,long next,int version){this.origin=origin.immutable();this.next=next;blueprintVersion=version;scanY=YggdrasilBlueprint.maxY(version);}
        public BlockPos heart(){return origin.offset(YggdrasilBlueprint.heartX(blueprintVersion),YggdrasilBlueprint.heartY(blueprintVersion),YggdrasilBlueprint.heartZ(blueprintVersion));}
        public boolean growing(){return stage==GROW||stage==REPAIR;}
    }
    private final LinkedHashMap<BlockPos,Tree> trees=new LinkedHashMap<>();
    private int rotation;
    public static YggdrasilGrowth get(ServerLevel level){return level.getDataStorage().computeIfAbsent(FACTORY,"ae2ts_yggdrasil_growth");}
    public Collection<Tree> trees(){return Collections.unmodifiableCollection(trees.values());}
    public Tree at(BlockPos origin){return trees.get(origin);}
    public Tree forHeart(BlockPos pos){
        for(int version:new int[]{YggdrasilBlueprint.VERSION,26}){
            var tree=trees.get(pos.offset(-YggdrasilBlueprint.heartX(version),-YggdrasilBlueprint.heartY(version),-YggdrasilBlueprint.heartZ(version)));
            if(tree!=null&&tree.blueprintVersion==version)return tree;
        }return null;
    }
    public void plant(ServerLevel level,BlockPos pos){
        if(!trees.containsKey(pos)){trees.put(pos.immutable(),new Tree(pos,level.getGameTime()+200));setDirty();}
    }
    public void uproot(BlockPos pos){var tree=trees.get(pos);if(tree!=null&&tree.stage==GROW){trees.remove(pos);setDirty();}}
    public static boolean heightFits(ServerLevel level,BlockPos pos){return heightFits(level,pos,YggdrasilBlueprint.VERSION);}
    private static boolean heightFits(ServerLevel level,BlockPos pos,int version){return pos.getY()+YggdrasilBlueprint.minY(version)>=level.getMinBuildHeight()&&pos.getY()+YggdrasilBlueprint.maxY(version)<level.getMaxBuildHeight();}
    @SubscribeEvent public static void tick(LevelTickEvent.Post event){if(event.getLevel() instanceof ServerLevel level)get(level).advance(level);}
    public void advance(ServerLevel level){
        if(trees.isEmpty())return;
        // Global, not per-tree, budget prevents many planted trees multiplying work without bound.
        int[] budget={8192,2048,2};var list=new ArrayList<>(trees.values());
        int start=Math.floorMod(rotation++,list.size());
        for(int n=0;n<list.size()&&budget[0]>0&&budget[1]>0;n++){
            var tree=list.get((start+n)%list.size());
            if(!level.hasChunkAt(tree.origin)||!heightFits(level,tree.origin,tree.blueprintVersion))continue;
            if(tree.stage==GROW&&!level.getBlockState(tree.origin).is(YggdrasilRegistration.SAPLING.get())){trees.remove(tree.origin);setDirty();continue;}
            if(!tree.busy&&tree.index==0&&tree.side==0&&level.getGameTime()<tree.next)continue;
            if(tree.stage==FORMED){tree.stage=SCAN;tree.scanY=YggdrasilBlueprint.maxY(tree.blueprintVersion);tree.index=0;setDirty();}
            if(tree.stage==GROW)grow(level,tree,budget);else inspect(level,tree,budget);
        }
    }
    private boolean ready(ServerLevel level,Tree tree,BlockPos pos,int[] budget){
        var chunk=new net.minecraft.world.level.ChunkPos(pos);
        if(tree.ticketChunk!=chunk.toLong()||tree.ticketTick!=level.getGameTime()){
            level.getChunkSource().addRegionTicket(GROWTH_TICKET,chunk,0,chunk);
            tree.ticketChunk=chunk.toLong();tree.ticketTick=level.getGameTime();
        }
        if(level.hasChunkAt(pos))return true;
        if(tree.loading!=null){if(!tree.loading.isDone())return false;tree.loading=null;}
        if(budget[2]<=0)return false;
        budget[2]--;
        tree.loading=level.getChunkSource().getChunkFuture(pos.getX()>>4,pos.getZ()>>4,ChunkStatus.FULL,true);
        return false;
    }
    private void grow(ServerLevel level,Tree tree,int[] budget){
        if(!tree.busy){tree.next=level.getGameTime()+20;tree.busy=true;setDirty();}
        while(budget[0]>0&&budget[1]>0){
            int y=tree.radius==0?0:tree.side==0?tree.radius:-tree.radius;
            var layer=YggdrasilBlueprint.layer(y,tree.blueprintVersion);
            while(tree.index<layer.size()&&budget[0]>0&&budget[1]>0){
                int i=tree.index;var pos=tree.origin.offset(layer.x()[i],y,layer.z()[i]);
                if(!ready(level,tree,pos,budget))return;
                if(!pos.equals(tree.origin)){
                    budget[0]--;var expected=YggdrasilBlueprint.state(layer.kind()[i]);
                    if(level.getBlockState(pos)!=expected){
                        budget[1]--;if(!replace(level,pos,expected))return;
                    }
                }
                tree.index++;setDirty();
            }
            if(tree.index<layer.size())return;
            tree.index=0;
            if(tree.radius!=0&&tree.side==0){tree.side=1;continue;}
            tree.side=0;
            if(tree.radius==Math.max(YggdrasilBlueprint.maxY(tree.blueprintVersion),-YggdrasilBlueprint.minY(tree.blueprintVersion))){
                if(!ready(level,tree,tree.heart(),budget))return;
                tree.stage=FORMED;tree.busy=false;tree.next=level.getGameTime()+1200;
                replace(level,tree.origin,YggdrasilBlueprint.originState(tree.blueprintVersion));
                sync(level,tree);setDirty();return;
            }
            tree.radius++;tree.busy=false;setDirty();return;
        }
    }
    private void inspect(ServerLevel level,Tree tree,int[] budget){
        while(tree.scanY>=YggdrasilBlueprint.minY(tree.blueprintVersion)&&budget[0]>0&&budget[1]>0){
            var layer=YggdrasilBlueprint.layer(tree.scanY,tree.blueprintVersion);
            while(tree.index<layer.size()&&budget[0]>0&&budget[1]>0){
                int i=tree.index;var pos=tree.origin.offset(layer.x()[i],tree.scanY,layer.z()[i]);
                if(!ready(level,tree,pos,budget))return;
                budget[0]--;var expected=YggdrasilBlueprint.state(layer.kind()[i]);
                if(!maintenanceMatches(level,pos,expected)){
                    if(tree.stage==SCAN){tree.stage=REPAIR;sync(level,tree);setDirty();}
                    budget[1]--;if(!replace(level,pos,expected))return;
                }
                tree.index++;setDirty();
            }
            if(tree.index<layer.size())return;
            tree.index=0;tree.scanY--;setDirty();
            // Repair proceeds layer by layer from the highest point downwards.
            if(tree.stage==REPAIR){tree.next=level.getGameTime()+20;return;}
        }
        if(tree.scanY<YggdrasilBlueprint.minY(tree.blueprintVersion)){tree.stage=FORMED;tree.next=level.getGameTime()+1200;sync(level,tree);setDirty();}
    }
    private static boolean maintenanceMatches(ServerLevel level,BlockPos pos,net.minecraft.world.level.block.state.BlockState expected){
        var actual=level.getBlockState(pos);
        if(actual==expected)return true;
        // is not structural damage. Persistence and waterlogging still have to match.
        if(expected.is(YggdrasilRegistration.LEAVES.get())&&actual.is(expected.getBlock())
                &&actual.setValue(LeavesBlock.DISTANCE,expected.getValue(LeavesBlock.DISTANCE))==expected)return true;
        // Only maintenance of explicit cavity/exit air permits real AE network hosts.
        // Initial growth and every solid structural cell still follow the blueprint exactly.
        return expected.isAir()&&level.getCapability(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST,pos)!=null;
    }
    private static boolean replace(ServerLevel level,BlockPos pos,net.minecraft.world.level.block.state.BlockState expected){
        // Explicit overwrite requested by the user, including fluids and block entities.
        // Suppress only the old block entity's container ejection before native onRemove.
        if(level.getBlockEntity(pos)!=null)level.removeBlockEntity(pos);
        level.setBlock(pos,expected,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE|Block.UPDATE_SUPPRESS_DROPS);
        if(level.getBlockEntity(pos) instanceof YggdrasilHeartcoreBlockEntity heart){var tree=get(level).forHeart(pos);if(tree!=null)heart.refreshStatus(tree);}
        return level.getBlockState(pos)==expected;
    }
    private static void sync(ServerLevel level,Tree tree){
        if(level.hasChunkAt(tree.heart())&&level.getBlockEntity(tree.heart()) instanceof YggdrasilHeartcoreBlockEntity heart)heart.refreshStatus(tree);
    }
    private static YggdrasilGrowth load(CompoundTag root,HolderLookup.Provider registries){
        var data=new YggdrasilGrowth();var rows=root.getList("Trees",Tag.TAG_COMPOUND);
        for(int i=0;i<rows.size();i++){
            var row=rows.getCompound(i);int version=row.contains("Blueprint")?row.getInt("Blueprint"):26;
            if(version!=26&&version!=YggdrasilBlueprint.VERSION)continue;
            var t=new Tree(BlockPos.of(row.getLong("Origin")),row.getLong("Next"),version);
            t.stage=row.getInt("Stage");t.radius=row.getInt("Radius");t.side=row.getInt("Side");t.index=row.getInt("Index");t.scanY=row.getInt("ScanY");
            t.busy=row.getBoolean("Busy");
            if(t.stage>=0&&t.stage<=3&&t.radius>=0&&t.radius<=Math.max(YggdrasilBlueprint.maxY(version),-YggdrasilBlueprint.minY(version))&&t.side>=0&&t.side<=1&&t.scanY>=YggdrasilBlueprint.minY(version)-1&&t.scanY<=YggdrasilBlueprint.maxY(version)&&t.index>=0&&t.index<=60000)data.trees.put(t.origin,t);
        }return data;
    }
    @Override public CompoundTag save(CompoundTag root,HolderLookup.Provider registries){
        var rows=new ListTag();for(var t:trees.values()){
            var row=new CompoundTag();row.putLong("Origin",t.origin.asLong());row.putLong("Next",t.next);row.putInt("Stage",t.stage);row.putInt("Radius",t.radius);row.putInt("Side",t.side);row.putInt("Index",t.index);row.putInt("ScanY",t.scanY);rows.add(row);
            row.putBoolean("Busy",t.busy);
            row.putInt("Blueprint",t.blueprintVersion);
        }root.put("Trees",rows);return root;
    }
}
