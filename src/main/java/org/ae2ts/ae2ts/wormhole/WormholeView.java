package org.ae2ts.ae2ts.wormhole;

import java.util.Arrays;
import appeng.api.implementations.parts.ICablePart;
import appeng.block.networking.CableBusBlock;
import appeng.blockentity.networking.CableBusBlockEntity;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntMaps;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Observer-independent sample. No inventories, block entity tags or world seed travel to the viewer. */
public record WormholeView(GlobalPos at, ResourceLocation biome, int daylight, int[] cells,
                           Int2IntMap cables, int[] horizon) implements CustomPacketPayload, BlockGetter {
    public static final int R = 16, SIZE = R * 2 + 1;
    private static final int COUNT = SIZE * SIZE * SIZE;
    private static final int HORIZON_SIZE = 128 * 6;
    private static final int[] EMPTY = new int[0];
    public static final Type<WormholeView> TYPE = new Type<>(ResourceLocation.parse("ae2ts:wormhole_view"));
    public static final StreamCodec<RegistryFriendlyByteBuf,WormholeView> CODEC = StreamCodec.of((b,p) -> {
        GlobalPos.STREAM_CODEC.encode(b,p.at);
        b.writeResourceLocation(p.biome);
        b.writeByte(p.daylight);
        for (int start=0;start<COUNT;) {
            int end=start+1;
            while (end<COUNT && p.cells[end]==p.cells[start]) end++;
            b.writeVarInt(end-start);
            b.writeVarInt(p.cells[start]);
            start=end;
        }
        b.writeVarInt(p.cables.size());
        for (var entry : p.cables.int2IntEntrySet()) {
            b.writeShort(entry.getIntKey());
            b.writeInt(entry.getIntValue());
        }
        b.writeBoolean(p.horizon.length!=0);
        for (int sample : p.horizon) b.writeInt(sample);
    },b -> {
        var at=GlobalPos.STREAM_CODEC.decode(b);
        var biome=b.readResourceLocation();
        int daylight=b.readUnsignedByte();
        int[] grid=new int[COUNT];
        for (int i=0;i<COUNT;) {
            int run=b.readVarInt();
            if (run<1 || run>COUNT-i) throw new IllegalArgumentException("Bad wormhole view length");
            Arrays.fill(grid,i,i+run,b.readVarInt());
            i+=run;
        }
        int n = b.readVarInt();
        if (n < 0 || n > COUNT || daylight > 15) throw new IllegalArgumentException("Invalid wormhole snapshot");
        Int2IntMap cables = n==0 ? Int2IntMaps.EMPTY_MAP : new Int2IntOpenHashMap(n);
        for (int i=0;i<n;i++) {
            int index=b.readUnsignedShort();
            int bits=b.readInt();
            if (index>=COUNT || !(Block.stateById(grid[index]>>>8).getBlock() instanceof CableBusBlock)
                    || WormholeCable.type(bits)==appeng.api.util.AECableType.NONE || cables.put(index,bits)!=0)
                throw new IllegalArgumentException("Invalid wormhole cable");
        }
        int[] horizon=b.readBoolean()?new int[HORIZON_SIZE]:EMPTY;
        for (int i=0;i<horizon.length;i++) horizon[i]=b.readInt();
        return new WormholeView(at,biome,daylight,grid,cables,horizon);
    });
    @Override public Type<WormholeView> type() { return TYPE; }

    @Override public int getHeight() { return SIZE; }
    @Override public int getMinBuildHeight() { return at.pos().getY()-R; }
    @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
    @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }
    private int index(BlockPos pos) {
        int x=pos.getX()-at.pos().getX()+R, y=pos.getY()-getMinBuildHeight(), z=pos.getZ()-at.pos().getZ()+R;
        if (x<0 || y<0 || z<0 || x>=SIZE || y>=SIZE || z>=SIZE) return -1;
        return (y*SIZE+z)*SIZE+x;
    }
    @Override public BlockState getBlockState(BlockPos pos) {
        int i=index(pos);
        return i<0 ? Blocks.AIR.defaultBlockState() : Block.stateById(cells[i]>>>8);
    }
    public VoxelShape outline(BlockPos pos, VoxelShape normal) {
        int cable=cables.get(index(pos));
        return cable==0 ? normal : WormholeCable.shape(cable);
    }
    @Override public BlockHitResult clipWithInteractionOverride(Vec3 from, Vec3 to, BlockPos pos,
                                                                VoxelShape shape, BlockState state) {
        return BlockGetter.super.clipWithInteractionOverride(from,to,pos,outline(pos,shape),state);
    }

    static WormholeView capture(ServerLevel level, GlobalPos at) {
        return capture(level, at, null);
    }

    static WormholeView capture(ServerLevel level, GlobalPos at, WormholeView previous) {
        return capture(level,at,previous,true);
    }

    static WormholeView capture(ServerLevel level, GlobalPos at, WormholeView previous, boolean refreshHorizon) {
        var center = at.pos();
        int x0 = center.getX()-R, z0 = center.getZ()-R;
        LevelChunk[][] chunks = new LevelChunk[3][3];
        for (int x=0;x<3;x++) for (int z=0;z<3;z++) {
            var chunk = level.getChunkSource().getChunkNow((x0>>4)+x,(z0>>4)+z);
            if (chunk==null) return null;
            chunks[x][z]=chunk;
        }
        var pos = new BlockPos.MutableBlockPos();
        // Published arrays may still be encoded on the network thread. Copy only
        // on the first change, keeping unchanged frames allocation-free for the grid.
        if (previous != null && !previous.at.equals(at)) previous = null;
        var cells = previous == null ? new int[COUNT] : previous.cells;
        int i=0;
        var light=level.getLightEngine();
        var sky=level.dimensionType().hasSkyLight()?light.getLayerListener(LightLayer.SKY):null;
        var block=light.getLayerListener(LightLayer.BLOCK);
        Int2IntMap cables=Int2IntMaps.EMPTY_MAP;
        for (int y=center.getY()-R;y<=center.getY()+R;y++) {
            if (level.isOutsideBuildHeight(y)) { i+=SIZE*SIZE; continue; }
            for (int z=z0;z<z0+SIZE;z++) {
                for (int x=x0;x<x0+SIZE;x++) {
                    pos.set(x,y,z);
                    var chunk=chunks[(x>>4)-(x0>>4)][(z>>4)-(z0>>4)];
                    var state=chunk.getBlockState(pos);
                    int id=state.isAir()?0:Block.getId(state);
                    // Keep daylight out of the volume so dusk does not invalidate every exposed cell.
                    int value=(id<<8) | (block.getLightValue(pos)<<4) | (sky==null?0:sky.getLightValue(pos));
                    if (state.getBlock() instanceof CableBusBlock && chunk.getBlockEntities().get(pos) instanceof CableBusBlockEntity bus
                            && bus.getPart(null) instanceof ICablePart cable && cable.getCableConnectionType()!=appeng.api.util.AECableType.NONE) {
                        if (cables.isEmpty()) cables=new Int2IntOpenHashMap();
                        cables.put(i,WormholeCable.capture(cable));
                    }
                    if (cells[i] != value) {
                        if (previous != null && cells == previous.cells) cells=cells.clone();
                        cells[i]=value;
                    }
                    i++;
                }
            }
        }
        var biome=level.getBiome(center).unwrapKey().orElseThrow().location();
        int daylight=sky==null?0:15-level.getSkyDarken();
        int[] distant=previous!=null && !refreshHorizon ? previous.horizon :
                sky==null || level.dimensionType().hasCeiling() ? EMPTY : landscape(level,center,pos);
        if (previous!=null && cells==previous.cells && daylight==previous.daylight && biome.equals(previous.biome)
                && cables.equals(previous.cables) && Arrays.equals(distant,previous.horizon))
            return previous;
        return new WormholeView(at,biome,daylight,cells,cables,distant);
    }

    // Six sparse rings beyond the detailed volume. Only read already resident columns
    // with a ready heightmap. Never generate terrain or take additional chunk tickets.
    private static int[] landscape(ServerLevel level,BlockPos center,BlockPos.MutableBlockPos pos) {
        int[] result=EMPTY;
        int lastX=Integer.MIN_VALUE,lastZ=Integer.MIN_VALUE;
        LevelChunk chunk=null;
        for (int ring=0;ring<6;ring++) {
            int radius=18+ring*(ring+2);
            for (int k=0;k<128;k++) {
                int along=Math.round((((k&31)+.5f)/16-1)*radius);
                int x=center.getX()+(k<64 ? (k<32?radius:-radius) : along);
                int z=center.getZ()+(k<64 ? along : (k<96?radius:-radius));
                if ((x>>4)!=lastX || (z>>4)!=lastZ) {
                    lastX=x>>4;
                    lastZ=z>>4;
                    chunk=level.getChunkSource().getChunkNow(lastX,lastZ);
                    if (chunk!=null && !chunk.hasPrimedHeightmap(Heightmap.Types.WORLD_SURFACE)) chunk=null;
                }
                if (chunk==null) continue;
                int y=chunk.getHeight(Heightmap.Types.WORLD_SURFACE,x,z);
                if (y<level.getMinBuildHeight() || y<center.getY()-126) continue;
                pos.set(x,y,z);
                var state=chunk.getBlockState(pos);
                if (state.isAir()) continue;
                if (result==EMPTY) result=new int[HORIZON_SIZE];
                int height=Math.clamp(y-center.getY()+128,1,255);
                // Same 24-bit state ID as the detailed volume. Reuse the client's atlas
                // instead of asking a modded color resolver to read neighboring chunks.
                result[ring*128+k]=(height<<24)|Block.getId(state);
            }
        }
        return result;
    }

    boolean sameAs(WormholeView old) {
        return old!=null && at.equals(old.at) && daylight==old.daylight && biome.equals(old.biome)
                && Arrays.equals(cells,old.cells) && cables.equals(old.cables) && Arrays.equals(horizon,old.horizon);
    }
}
