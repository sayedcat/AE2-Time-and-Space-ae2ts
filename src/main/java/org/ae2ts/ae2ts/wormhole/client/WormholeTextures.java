package org.ae2ts.ae2ts.wormhole.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.*;
import appeng.api.util.AECableType;
import appeng.client.render.cablebus.CableBusRenderState;
import appeng.client.render.cablebus.CableCoreType;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import org.ae2ts.ae2ts.block.client.ConstraintCubeClient;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderBlock;
import org.ae2ts.ae2ts.provider.ProviderShellClient;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.ae2ts.ae2ts.wormhole.WormholeCable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.wormhole.WormholeView;

/** Per-destination volume and a compact lookup table of the current resource pack's face sprites. */
final class WormholeTextures implements AutoCloseable {
    private static final int N=WormholeView.SIZE;
    private static final AABB FULL=new AABB(0,0,0,1,1,1);
    // The last row holds six 128-column horizon rings without a separate texture binding.
    private final DynamicTexture blocks=new DynamicTexture(N*N,N+1,true);
    private final DynamicTexture materials=new DynamicTexture(16,2048,true);
    private final WormholeSurfaces surfaces=new WormholeSurfaces();
    private WormholeView current;
    private int sky, fog;
    private static final Direction[] FACES=Direction.values();
    private final Long2IntOpenHashMap palette=new Long2IntOpenHashMap();
    private final BitSet connected=new BitSet();
    private final BitSet checked=new BitSet();
    private final RandomSource random=RandomSource.create(5);

    int fog() { return fog; }

    int bind(WormholeView view) {
        if (current!=view) {
            var level=Minecraft.getInstance().level;
            var biome=level.registryAccess().registryOrThrow(Registries.BIOME).get(view.biome());
            sky=biome==null?0x8bbaff:biome.getSkyColor();
            fog=biome==null?0x9eb7ce:biome.getFogColor();
            // Clear a crowded palette between snapshots, never alias overflow to an unrelated block.
            if (palette.size()>=1900 || current!=null && !current.biome().equals(view.biome())) {
                palette.clear();
                surfaces.reset();
                current=null;
            }
            int previous=palette.size();
            var pixels=blocks.getPixels();
            int[] old=current==null?null:current.cells();
            boolean dirty=false;
            int priorId=-1, priorVariant=0, row=0;
            var pos=new BlockPos.MutableBlockPos();
            boolean cableChange=current!=null && !current.cables().equals(view.cables());
            boolean anyCables=!view.cables().isEmpty();
            for (int i=0;i<view.cells().length;i++) {
                int cell=view.cells()[i], id=cell>>>8;
                if (old!=null && old[i]==cell && (id==0 || (!connected.get(id)
                        && (!cableChange || current.cables().get(i)==view.cables().get(i))))) continue;
                int variant=id!=0 && anyCables ? view.cables().get(i) : 0;
                if (id!=0 && isConnected(id)) {
                    pos.set(view.at().pos()).move(i%N-N/2,i/(N*N)-N/2,i/N%N-N/2);
                    variant=neighbors(view,pos,Block.stateById(id));
                }
                if (id!=priorId || variant!=priorVariant) {
                    row=lookup(id,variant,biome,view,pos);
                    priorId=id;
                    priorVariant=variant;
                }
                // B and A store independent sky and block light. The shader applies
                // the destination's daylight after lookup, including during dusk.
                int rgba=row|((cell&15)*17<<16)|(((cell>>>4)&15)*17<<24);
                if (old!=null && old[i]==cell && pixels.getPixelRGBA(i%(N*N),i/(N*N))==rgba) continue;
                pixels.setPixelRGBA(i%(N*N),i/(N*N),rgba);
                dirty=true;
            }
            if (view.horizon().length>0 && (current==null || !Arrays.equals(current.horizon(),view.horizon()))) {
                for (int i=0;i<view.horizon().length;i++) {
                    int sample=view.horizon()[i];
                    int material=lookup(sample&0xffffff,0,biome,view,null);
                    pixels.setPixelRGBA(i,N,material==0?0:(sample&0xff000000)|material);
                }
                dirty=true;
            }
            if (dirty) blocks.upload();
            if (previous!=palette.size()) { materials.upload(); surfaces.upload(); }
            current=view;
        }
        RenderSystem.setShaderTexture(1,blocks.getId());
        RenderSystem.setShaderTexture(2,materials.getId());
        surfaces.bind();
        return sky;
    }

    private boolean isConnected(int id) {
        if (!checked.get(id)) {
            var model=Minecraft.getInstance().getBlockRenderer().getBlockModel(Block.stateById(id));
            if (model instanceof ConstraintCubeClient.ConnectedModel || model instanceof ProviderShellClient.ShellModel)
                connected.set(id);
            checked.set(id);
        }
        return connected.get(id);
    }

    private static Block material(BlockState state) {
        var shell=ConjugatePatternProviderBlock.shell(state);
        return shell==null ? state.getBlock() : shell;
    }

    // All six face and corner masks depend only on matching material in the 3x3x3
    // neighborhood. Cache that bitset, avoiding model rebuilds for repeated tiles.
    private static int neighbors(WormholeView view,BlockPos pos,BlockState state) {
        var block=material(state);
        var p=new BlockPos.MutableBlockPos();
        int bits=0;
        for (int y=-1;y<=1;y++) for (int z=-1;z<=1;z++) for (int x=-1;x<=1;x++) {
            bits<<=1;
            if (material(view.getBlockState(p.setWithOffset(pos,x,y,z)))==block) bits|=1;
        }
        return bits;
    }

    private int lookup(int id,int variant,Biome biome,WormholeView view,BlockPos pos) {
        if (id==0) return 0;
        long key=((long)variant<<32)|id;
        int row=palette.getOrDefault(key,-1);
        if (row>=0) return row;
        if (palette.size()>=2047) return 0;
        var state=Block.stateById(id);
        int cable=state.getBlock() instanceof appeng.block.networking.CableBusBlock?variant:0;
        var data=cable==0?ModelData.EMPTY:cableData(cable);
        if (pos!=null && connected.get(id)) {
            var model=Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
            if (model instanceof ConstraintCubeClient.ConnectedModel tile) data=tile.connections(view,pos,state,data);
            if (model instanceof ProviderShellClient.ShellModel shell) data=shell.connections(view,pos,state,data);
        }
        row=material(id,cable,biome,data);
        palette.put(key,row);
        return row;
    }

    private static ModelData cableData(int bits) {
        var bus=new CableBusRenderState();
        var type=WormholeCable.type(bits);
        bus.setCableType(type);
        bus.setCoreType(CableCoreType.fromCableType(type));
        bus.setCableColor(WormholeCable.color(bits));
        for (var face:FACES) {
            var branch=WormholeCable.branch(bits,face);
            if (branch!=AECableType.NONE) bus.getConnectionTypes().put(face,branch);
            if (WormholeCable.adjacent(bits,face)) bus.getCableBusAdjacent().add(face);
            bus.getChannelsOnSide().put(face,0);
        }
        return ModelData.builder().with(CableBusRenderState.PROPERTY,bus).build();
    }

    private int material(int id, int cable, Biome biome, ModelData data) {
        BlockState state=Block.stateById(id);
        if (state.isAir() || state.getRenderShape()==RenderShape.INVISIBLE && state.getFluidState().isEmpty()) return 0;
        int row=palette.size()+1;
        if (row>=2048) return 0;
        var mc=Minecraft.getInstance();
        var atlas=materials.getPixels();
        var model=mc.getBlockRenderer().getBlockModel(state);
        var fallback=mc.getBlockRenderer().getBlockModelShaper().getParticleIcon(state);
        int mask=0;
        boolean water=state.is(Blocks.WATER);
        boolean lava=state.is(Blocks.LAVA);
        if (water || lava) {
            fallback=mc.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace(water?"block/water_still":"block/lava_still"));
        }
        List<BakedQuad> quads=new ArrayList<>(12);
        if (!water && !lava) {
            try {
                for (Direction face:FACES) {
                    random.setSeed(42);
                    quads.addAll(model.getQuads(state,face,random,data,null));
                }
                random.setSeed(42);
                quads.addAll(model.getQuads(state,null,random,data,null));
            } catch (RuntimeException ignored) {
                quads.clear(); // Some procedural models require a live world.
            }
        }
        if (cable==0 && state.getBlock() instanceof appeng.block.networking.CableBusBlock && quads.isEmpty()) return 0;
        for (Direction face:FACES) {
            int k=face.ordinal();
            var sprite=fallback;
            boolean tint=water;
            if (!quads.isEmpty()) {
                var quad=quads.getFirst();
                for (var candidate:quads) {
                    if (candidate.getDirection()==face) { quad=candidate; break; }
                }
                sprite=quad.getSprite();
                tint=quad.isTinted();
            }
            if (tint) mask |= 1<<k;
            atlas.setPixelRGBA(k*2,row,uv(sprite.getU0(),sprite.getV0()));
            atlas.setPixelRGBA(k*2+1,row,uv(sprite.getU1(),sprite.getV1()));
        }
        int rgb=0xffffff;
        if (mask!=0) {
            if (water) rgb=biome==null?0x3f76e4:biome.getWaterColor();
            else if (state.is(net.minecraft.tags.BlockTags.LEAVES)) rgb=biome==null?0x69a94a:biome.getFoliageColor();
            else if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
                    || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN)) rgb=biome==null?0x80b05c:biome.getGrassColor(0,0);
            else {
                try { rgb=mc.getBlockColors().getColor(state,null,null,0); }
                catch (RuntimeException ignored) { rgb=0xffffff; }
            }
        }
        atlas.setPixelRGBA(12,row,(mask<<24)|((rgb&255)<<16)|(rgb&0xff00)|((rgb>>16)&255));
        VoxelShape shape=null;
        AABB box=FULL;
        try {
            shape=cable!=0 ? WormholeCable.shape(cable)
                    : state.getShape(EmptyBlockGetter.INSTANCE,net.minecraft.core.BlockPos.ZERO);
            if (!shape.isEmpty()) box=shape.bounds();
        } catch (RuntimeException ignored) { /* Model geometry can still supply the faces. */ }
        boolean simple=box.equals(FULL) && quads.size()==6 && state.getValues().isEmpty()
                && quads.stream().allMatch(q->q.isShade() && !q.isTinted());
        int info;
        if (water||lava) {
            double height=state.getFluidState().getOwnHeight();
            box=new AABB(0,0,0,1,height,1);
            info=2<<24;
        } else {
            var geometry=surfaces.bake(quads,shape,box,simple);
            info=geometry.info();
            box=geometry.bounds();
            if (info==0 && state.getBlock() instanceof net.minecraft.world.level.block.BushBlock) {
                info=3<<24;
                box=FULL;
            }
        }
        atlas.setPixelRGBA(13,row,point(box.minX,box.minY,box.minZ));
        atlas.setPixelRGBA(14,row,point(box.maxX,box.maxY,box.maxZ));
        atlas.setPixelRGBA(15,row,info);
        return row;
    }

    private static int point(double x,double y,double z) {
        return component(x)|(component(y)<<8)|(component(z)<<16)|0xff000000;
    }
    private static int component(double v) { return (int)Math.round(Math.clamp(v,0,1)*255); }
    private static int uv(float u,float v) { return Math.round(u*65535)|(Math.round(v*65535)<<16); }
    @Override public void close() { blocks.close(); materials.close(); surfaces.close(); }
}
