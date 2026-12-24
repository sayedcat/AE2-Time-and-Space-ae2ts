package org.ae2ts.ae2ts.dimension.portal;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.ae2ts.ae2ts.Ae2ts;

public final class TimeCollapsePortalRegistration {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Ae2ts.MOD_ID);
    public static final DeferredBlock<TimeCollapsePortalBlock> BLOCK = Ae2ts.BLOCKS.register("time_collapse_field",
            () -> new TimeCollapsePortalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE)
                    .noCollission().noOcclusion().strength(-1.0F, 3600000.0F)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TimeCollapsePortalBlockEntity>> ENTITY =
            BLOCK_ENTITIES.register("time_collapse_field",
                    () -> BlockEntityType.Builder.of(TimeCollapsePortalBlockEntity::new, BLOCK.get()).build(null));
    public static void register(IEventBus bus) { BLOCK_ENTITIES.register(bus); }
    private TimeCollapsePortalRegistration() {}
}

