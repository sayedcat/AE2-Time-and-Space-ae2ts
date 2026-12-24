package org.ae2ts.ae2ts.crafting.spacetime;

import appeng.api.AECapabilities;
import appeng.block.AEBaseBlockItem;
import appeng.blockentity.AEBaseBlockEntity;
import appeng.blockentity.crafting.CraftingBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;

public final class SpacetimeCraftingRegistration {
    public static final String ID="spacetime_crafting_unit";
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Ae2ts.MOD_ID);
    public static final DeferredBlock<SpacetimeCraftingBlock> BLOCK=Ae2ts.BLOCKS.register(ID,SpacetimeCraftingBlock::new);
    public static final DeferredItem<AEBaseBlockItem> ITEM=Ae2ts.ITEMS.register(ID,()->new AEBaseBlockItem(BLOCK.get(),new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<CraftingBlockEntity>> ENTITY=ENTITIES.register(ID,()->{
        var type=BlockEntityType.Builder.of(SpacetimeCraftingRegistration::createEntity,BLOCK.get()).build(null);
        BLOCK.get().setBlockEntity(CraftingBlockEntity.class,type,null,null);
        AEBaseBlockEntity.registerBlockEntityItem(type,ITEM.get());
        return type;
    });
    private static CraftingBlockEntity createEntity(net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState state) {
        return new CraftingBlockEntity(ENTITY.get(),pos,state);
    }
    public static void register(IEventBus bus) {
        ENTITIES.register(bus);bus.addListener(SpacetimeCraftingRegistration::capabilities);
    }
    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,ENTITY.get(),(be,side)->be);
    }
    private SpacetimeCraftingRegistration() {}
}
