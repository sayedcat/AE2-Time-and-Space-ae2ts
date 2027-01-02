package org.ae2ts.ae2ts.wormhole;

import java.util.Arrays;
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

/** Observer-independent sample. No inventories, block entity tags or world seed travel to the viewer. */
public record WormholeView(GlobalPos at, ResourceLocation biome, int daylight, int[] cells) implements CustomPacketPayload, BlockGetter {
    public static final int R = 16, SIZE = R * 2 + 1;
    private static final int COUNT = SIZE * SIZE * SIZE;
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
        return new WormholeView(at,biome,daylight,grid);
    });
    @Override public Type<WormholeView> type() { return TYPE; }

    @Override public int getHeight() { return SIZE; }
    @Override public int getMinBuildHeight() { return at.pos().getY()-R; }
    @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
    @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }
    @Override public BlockState getBlockState(BlockPos pos) {
        int x=pos.getX()-at.pos().getX()+R, y=pos.getY()-getMinBuildHeight(), z=pos.getZ()-at.pos().getZ()+R;
        if (x<0 || y<0 || z<0 || x>=SIZE || y>=SIZE || z>=SIZE) return Blocks.AIR.defaultBlockState();
        return Block.stateById(cells[(y*SIZE+z)*SIZE+x]>>>4);
    }

    static WormholeView capture(ServerLevel level, GlobalPos at) {
        return capture(level, at, null);
    }

    static WormholeView capture(ServerLevel level, GlobalPos at, WormholeView previous) {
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
        int dark=level.getSkyDarken(), i=0;
        var light=level.getLightEngine();
        for (int y=center.getY()-R;y<=center.getY()+R;y++) {
            if (level.isOutsideBuildHeight(y)) { i+=SIZE*SIZE; continue; }
            for (int z=z0;z<z0+SIZE;z++) {
                for (int x=x0;x<x0+SIZE;x++) {
                    pos.set(x,y,z);
                    var state=chunks[(x>>4)-(x0>>4)][(z>>4)-(z0>>4)].getBlockState(pos);
                    int id=state.isAir()?0:Block.getId(state);
                    int value=(id<<4) | light.getRawBrightness(pos,dark);
                    if (cells[i] != value) {
                        if (previous != null && cells == previous.cells) cells=cells.clone();
                        cells[i]=value;
                    }
                    i++;
                }
            }
        }
        var biome=level.getBiome(center).unwrapKey().orElseThrow().location();
        int daylight=level.dimensionType().hasSkyLight()?15-dark:0;
        if (previous!=null && cells==previous.cells && daylight==previous.daylight && biome.equals(previous.biome))
            return previous;
        return new WormholeView(at,biome,daylight,cells);
    }

    boolean sameAs(WormholeView old) {
        return old!=null && daylight==old.daylight && biome.equals(old.biome) && Arrays.equals(cells,old.cells);
    }
}
