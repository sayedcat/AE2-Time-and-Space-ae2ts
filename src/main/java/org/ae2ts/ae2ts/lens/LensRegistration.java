package org.ae2ts.ae2ts.lens;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;

public final class LensRegistration {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Ae2ts.MOD_ID);
    public static final DeferredBlock<GravitationalLensBlock> LENS = Ae2ts.BLOCKS.register("gravitational_lens",
            () -> new GravitationalLensBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(1.5F).noOcclusion().sound(net.minecraft.world.level.block.SoundType.GLASS)
                    .lightLevel(s -> s.getValue(GravitationalLensBlock.LIGHT))));
    // Private, replaceable air-space illumination. No item, inventory, drops or collision.
    public static final DeferredBlock<ShimmeringLensBlock> SHIMMERING = Ae2ts.BLOCKS.register("shimmering_lens",
            () -> new ShimmeringLensBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(1.5F).noOcclusion().sound(net.minecraft.world.level.block.SoundType.GLASS)
                    .lightLevel(s -> s.getValue(GravitationalLensBlock.LIGHT))));
    public static final DeferredBlock<LensLightBlock> LIGHT = Ae2ts.BLOCKS.register("lens_light",
            () -> new LensLightBlock(BlockBehaviour.Properties.of().replaceable().noCollission().noOcclusion()
                    .noLootTable().strength(-1).lightLevel(s -> s.getValue(GravitationalLensBlock.LIGHT))));
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<LensBlockEntity>> ENTITY = ENTITIES.register("gravitational_lens",
            () -> BlockEntityType.Builder.of(LensBlockEntity::new,LENS.get(),SHIMMERING.get()).build(null));
    public static void register(IEventBus bus) { ENTITIES.register(bus); }
    private LensRegistration() {}
}
