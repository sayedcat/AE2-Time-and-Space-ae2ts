package org.ae2ts.ae2ts.assembly;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.ae2ts.ae2ts.Ae2ts;

public final class MolecularDisassemblyRegistration {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Ae2ts.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, Ae2ts.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MolecularDisassemblyBlockEntity>> ENTITY =
            ENTITIES.register("molecular_disassembly_workbench", () -> BlockEntityType.Builder
                    .of(MolecularDisassemblyBlockEntity::new, Ae2ts.MOLECULAR_DISASSEMBLY_WORKBENCH.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<MolecularDisassemblyMenu>> MENU =
            MENUS.register("molecular_disassembly_workbench",
                    () -> IMenuTypeExtension.create(MolecularDisassemblyMenu::new));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(MolecularFlowNetwork::register);
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                        ENTITY.get(), MolecularDisassemblyBlockEntity::itemHandler));
    }

    private MolecularDisassemblyRegistration() {}
}
