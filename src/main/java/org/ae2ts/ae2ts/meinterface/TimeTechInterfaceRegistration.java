package org.ae2ts.ae2ts.meinterface;

import appeng.api.AECapabilities;
import appeng.api.upgrades.Upgrades;
import appeng.block.AEBaseBlockItem;
import appeng.blockentity.AEBaseBlockEntity;
import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.core.definitions.AEItems;
import appeng.menu.implementations.MenuTypeBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.ae2ts.ae2ts.Ae2ts;

public final class TimeTechInterfaceRegistration {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Ae2ts.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, Ae2ts.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Ae2ts.MOD_ID);
    public static final DeferredHolder<net.minecraft.world.item.crafting.RecipeSerializer<?>, InterfaceFormRecipe.Serializer> FORM_SERIALIZER =
            SERIALIZERS.register("interface_form_conversion", InterfaceFormRecipe.Serializer::new);

    public static final DeferredBlock<TimeTechInterfaceBlock> TIME_BLOCK =
            Ae2ts.BLOCKS.register("me_time_interface", TimeTechInterfaceBlock::new);
    public static final DeferredBlock<TimeTechInterfaceBlock> CATCHUP_BLOCK =
            Ae2ts.BLOCKS.register("me_catchup_interface", TimeTechInterfaceBlock::new);
    public static final DeferredBlock<TimeTechInterfaceBlock> SURPASS_BLOCK =
            Ae2ts.BLOCKS.register("me_surpass_interface", TimeTechInterfaceBlock::new);
    public static final DeferredItem<AEBaseBlockItem> TIME_ITEM = Ae2ts.ITEMS.register("me_time_interface",
            () -> new AEBaseBlockItem(TIME_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<AEBaseBlockItem> CATCHUP_ITEM = Ae2ts.ITEMS.register("me_catchup_interface",
            () -> new AEBaseBlockItem(CATCHUP_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<AEBaseBlockItem> SURPASS_ITEM = Ae2ts.ITEMS.register("me_surpass_interface",
            () -> new AEBaseBlockItem(SURPASS_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<appeng.items.parts.PartItem<TimeTechInterfacePart>> TIME_PART = part("me_time_interface_part");
    public static final DeferredItem<appeng.items.parts.PartItem<TimeTechInterfacePart>> CATCHUP_PART = part("me_catchup_interface_part");
    public static final DeferredItem<appeng.items.parts.PartItem<TimeTechInterfacePart>> SURPASS_PART = part("me_surpass_interface_part");
    private static DeferredItem<appeng.items.parts.PartItem<TimeTechInterfacePart>> part(String id) {
        return Ae2ts.ITEMS.register(id, () -> new appeng.items.parts.PartItem<>(new Item.Properties(),
                TimeTechInterfacePart.class, TimeTechInterfacePart::new));
    }
    public static final int CATCHUP_UNITS = 4096;

    public static int units(Item item) {
        return item == SURPASS_ITEM.get() || item == SURPASS_PART.get() ? 8192
                : item == CATCHUP_ITEM.get() || item == CATCHUP_PART.get() ? CATCHUP_UNITS : 2048;
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InterfaceBlockEntity>> ENTITY =
            ENTITIES.register("time_tech_interface", () -> {
                var type = BlockEntityType.Builder.<InterfaceBlockEntity>of(TimeTechInterfaceBlockEntity::new,
                        TIME_BLOCK.get(), CATCHUP_BLOCK.get(), SURPASS_BLOCK.get()).build(null);
                for (var block : new TimeTechInterfaceBlock[]{TIME_BLOCK.get(), CATCHUP_BLOCK.get(), SURPASS_BLOCK.get()}) {
                    block.setBlockEntity(InterfaceBlockEntity.class, type, null,
                            (level, pos, state, be) -> ((TimeTechInterfaceBlockEntity) be).returnItemsToNetwork());
                }
                AEBaseBlockEntity.registerBlockEntityItem(type, TIME_ITEM.get());
                return type;
            });

    public static final DeferredHolder<MenuType<?>, MenuType<TimeTechInterfaceMenu>> MENU =
            MENUS.register("time_tech_interface", () -> MenuTypeBuilder
                    .<TimeTechInterfaceMenu, TimeTechInterfaceHost>create(
                            TimeTechInterfaceMenu::new, TimeTechInterfaceHost.class)
                    .withMenuTitle(host -> host.getMainMenuIcon().getHoverName())
                    .buildUnregistered(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "time_tech_interface")));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        MENUS.register(bus);
        SERIALIZERS.register(bus);
        bus.addListener(TimeTechInterfaceRegistration::capabilities);
        bus.addListener(TimeTechInterfaceRegistration::commonSetup);
        bus.addListener(TimeTechInterfaceRegistration::partCapabilities);
        TimeTechInterfacePart.registerModels();
    }
    private static void partCapabilities(appeng.api.parts.RegisterPartCapabilitiesEvent event) {
        event.register(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                (part, side) -> part.fluxAccess().supported() && side == part.getSide() ? part.fluxAccess() : null,
                TimeTechInterfacePart.class);
        event.register(AECapabilities.GENERIC_INTERNAL_INV, (part, side) -> part.getAutomationInventory(), TimeTechInterfacePart.class);
        event.register(AECapabilities.ME_STORAGE, (part, side) -> part.getInterfaceLogic().getInventory(), TimeTechInterfacePart.class);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, ENTITY.get(), (be, side) -> be);
        // AE2 supplies the item/fluid automation adapters for generic inventories.
        event.registerBlockEntity(AECapabilities.GENERIC_INTERNAL_INV, ENTITY.get(),
                (be, side) -> ((TimeTechInterfaceBlockEntity) be).getAutomationInventory());
        event.registerBlockEntity(AECapabilities.ME_STORAGE, ENTITY.get(),
                (be, side) -> be.getInterfaceLogic().getInventory());
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (var item : new Item[]{TIME_ITEM.get(), CATCHUP_ITEM.get(), SURPASS_ITEM.get(), TIME_PART.get(), CATCHUP_PART.get(), SURPASS_PART.get()}) {
                Upgrades.add(AEItems.CRAFTING_CARD, item, 1, "gui.ae2ts.time_tech_interfaces");
                Upgrades.add(AEItems.FUZZY_CARD, item, 1, "gui.ae2ts.time_tech_interfaces");
            }
        });
    }

    private TimeTechInterfaceRegistration() {}
}
