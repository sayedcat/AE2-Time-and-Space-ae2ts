package org.ae2ts.ae2ts.port;

import appeng.api.AECapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.SpatialAccess;

public final class PortRegistration {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Ae2ts.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Ae2ts.MOD_ID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TimePortEntity>> PORT = ENTITIES.register(
            "time_io_port", () -> BlockEntityType.Builder.of(TimePortEntity::new,
                    Ae2ts.TIME_INPUT_PORT.get(), Ae2ts.TIME_OUTPUT_PORT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MEAssemblyEntity>> ASSEMBLY = ENTITIES.register(
            "me_interface_assembly", () -> BlockEntityType.Builder.of(MEAssemblyEntity::new,
                    Ae2ts.ME_INTERFACE_ASSEMBLY.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<PortMenu>> MENU = MENUS.register(
            "time_io_port", () -> IMenuTypeExtension.create(PortMenu::new));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, ASSEMBLY.get(), (be, side) -> be);
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PORT.get(), TimePortEntity::items);
            event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, PORT.get(), TimePortEntity::fluids);
        });
    }

    public static InteractionResult open(Level level, BlockPos pos, Player player) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server && SpatialAccess.mayEdit(player, pos)) {
            var be = level.getBlockEntity(pos);
            if (!(be instanceof TimePortEntity || be instanceof MEAssemblyEntity)) return InteractionResult.PASS;
            var kind = PortMenu.Kind.of(be.getBlockState());
            server.openMenu(new SimpleMenuProvider((id, inv, p) -> new PortMenu(id, inv, be),
                    be.getBlockState().getBlock().getName()), buf -> buf.writeEnum(kind));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private PortRegistration() {}
}
