package org.ae2ts.ae2ts.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class UnificationSquareControllerRegistration {
    public static final DeferredBlock<Block> BLOCK=Ae2ts.BLOCKS.register("unification_square_controller", () -> new UnificationControllerBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(3.0F,6.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> ITEM=Ae2ts.ITEMS.registerSimpleBlockItem(BLOCK);
    private static final net.neoforged.neoforge.registries.DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> ENTITIES=net.neoforged.neoforge.registries.DeferredRegister.create(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE,Ae2ts.MOD_ID);
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,net.minecraft.world.level.block.entity.BlockEntityType<UnificationControllerEntity>> ENTITY=ENTITIES.register("unification_controller",()->net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(UnificationControllerEntity::new,BLOCK.get()).build(null));
    public static void register(net.neoforged.bus.api.IEventBus bus){
        ENTITIES.register(bus);
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST, ENTITY.get(), (be, side) -> be);
            event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                    ENTITY.get(), (be, side) -> be.unweaver().inlet(null));
        });
    }
    private UnificationSquareControllerRegistration(){}
}

