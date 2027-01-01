package org.ae2ts.ae2ts.wormhole.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.*;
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
    private final DynamicTexture blocks=new DynamicTexture(N*N,N,true);
    private final DynamicTexture materials=new DynamicTexture(16,2048,true);
    private final WormholeSurfaces surfaces=new WormholeSurfaces();
    private WormholeView current;
    private int sky;
    private final Map<Integer,Integer> palette=new HashMap<>();
    private final RandomSource random=RandomSource.create(5);

    int bind(WormholeView view) {
        if (current!=view) {
            var level=Minecraft.getInstance().level;
            var biome=level.registryAccess().registryOrThrow(Registries.BIOME).get(view.biome());
            sky=biome==null?0x8bbaff:biome.getSkyColor();
            int previous=palette.size();
            if (current!=null && !current.biome().equals(view.biome())) {
                palette.clear(); surfaces.reset(); previous=-1;
            }
            var pixels=blocks.getPixels();
            int prior=-1, index=0;
            for (int i=0;i<view.cells().length;i++) {
                int cell=view.cells()[i], id=cell>>>4;
                if (id!=prior) {
                    index=id==0?0:palette.computeIfAbsent(id,k->material(k,biome));
                    prior=id;
                }
                pixels.setPixelRGBA(i%(N*N),i/(N*N),index|((cell&15)<<16)|0xff000000);
            }
            blocks.upload();
            if (previous!=palette.size()) { materials.upload(); surfaces.upload(); }
            current=view;
        }
        RenderSystem.setShaderTexture(1,blocks.getId());
        RenderSystem.setShaderTexture(2,materials.getId());
        surfaces.bind();
        return sky;
    }

    private int material(int id, Biome biome) {
        BlockState state=Block.stateById(id);
        if (state.isAir() || state.getRenderShape()==RenderShape.INVISIBLE && state.getFluidState().isEmpty()) return 0;
        int row=palette.size()+1;
        if (row>=2048) return 1;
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
        for (Direction face:Direction.values()) {
            int k=face.ordinal();
            var sprite=fallback;
            boolean tint=water;
            if (!water && !lava) {
                try {
                    random.setSeed(42);
                    var quads=model.getQuads(state,face,random,ModelData.EMPTY,null);
                    if (quads.isEmpty()) quads=model.getQuads(state,null,random,ModelData.EMPTY,null);
                    if (!quads.isEmpty()) {
                        var quad=quads.stream().filter(q->q.getDirection()==face).findFirst().orElse(quads.getFirst());
                        sprite=quad.getSprite();
                        tint=quad.isTinted();
                    }
                } catch (RuntimeException ignored) { /* A dynamic model can require world-only data. */ }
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
        AABB box=FULL;
        try {
            var shape=state.getShape(EmptyBlockGetter.INSTANCE,net.minecraft.core.BlockPos.ZERO);
            if (!shape.isEmpty()) box=shape.bounds();
        } catch (RuntimeException ignored) { /* fall back to full cell */ }
        atlas.setPixelRGBA(13,row,point(box.minX,box.minY,box.minZ));
        atlas.setPixelRGBA(14,row,point(box.maxX,box.maxY,box.maxZ));
        atlas.setPixelRGBA(15,row,water||lava?0:surfaces.bake(model,state,random));
        return row;
    }

    private static int point(double x,double y,double z) {
        return component(x)|(component(y)<<8)|(component(z)<<16)|0xff000000;
    }
    private static int component(double v) { return (int)Math.round(Math.clamp(v,0,1)*255); }
    private static int uv(float u,float v) { return Math.round(u*65535)|(Math.round(v*65535)<<16); }
    @Override public void close() { blocks.close(); materials.close(); surfaces.close(); }
}
