package org.ae2ts.ae2ts.block;

import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class AccessPortRegistration {
    public record Entry(DeferredBlock<AccessPortBlock> block, DeferredItem<BlockItem> item) {}

    public static final Entry TIME_CUBE = port("time_cube_access_port");
    public static final Entry SPATIAL_GEOMETRY = port("spatial_geometry_access_port");
    public static final List<Entry> ALL = List.of(TIME_CUBE, SPATIAL_GEOMETRY);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Ae2ts.MOD_ID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AccessPortBlockEntity>> ENTITY = ENTITIES.register("access_port",
            () -> BlockEntityType.Builder.of(AccessPortBlockEntity::new, TIME_CUBE.block().get(), SPATIAL_GEOMETRY.block().get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<TimeRearCoreEntity>> REAR_ENTITY=ENTITIES.register("time_rear_core",()->BlockEntityType.Builder.of(TimeRearCoreEntity::new,TimeCoreRegistration.STABILITY.block().get(),TimeCoreRegistration.COMPUTATION.block().get(),TimeCoreRegistration.REVERSAL.block().get(),TimeCoreRegistration.EULER.block().get()).build(null));
    private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Ae2ts.MOD_ID);
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<TimeAccessPortMenu>> MENU = MENUS.register("time_cube_access_port",
            () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(TimeAccessPortMenu::new));

    private static Entry port(String id) {
        var block = Ae2ts.BLOCKS.register(id, () -> new AccessPortBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL).strength(3.0F, 6.0F)
                .sound(SoundType.METAL).requiresCorrectToolForDrops()));
        return new Entry(block, Ae2ts.ITEMS.registerSimpleBlockItem(block));
    }

    public static void register() {
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(AccessPortRegistration::capabilities);
    }

    private static void capabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST, REAR_ENTITY.get(),(be,context)->be);
        event.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST, ENTITY.get(),
                (be, context) -> be);
    }
    private AccessPortRegistration() {}
}
