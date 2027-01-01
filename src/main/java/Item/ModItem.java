package Item;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.ae2ts.ae2ts.Ae2ts;
import java.util.List;


public class ModItem {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(Ae2ts.MOD_ID);
    public static final DeferredItem<Item> Time_Crystal = ITEMS.register("time_crystal", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> LUX_CRYSTAL = ITEMS.registerSimpleItem("lux_crystal");
    public static final DeferredItem<Item> RAW_CESIUM = ITEMS.registerSimpleItem("raw_cesium");
    public static final DeferredItem<Item> CESIUM_INGOT = ITEMS.registerSimpleItem("cesium_ingot");
    public static final DeferredItem<Item> CESIUM_OXIDE_INGOT = ITEMS.registerSimpleItem("cesium_oxide_ingot");
    public static final DeferredItem<Item> CESIUM_PEROXIDE_INGOT = ITEMS.registerSimpleItem("cesium_peroxide_ingot");
    public static final DeferredItem<Item> HALF_DOPED_MONOCRYSTALLINE_SILICON = ITEMS.registerSimpleItem("half_doped_monocrystalline_silicon");
    public static final DeferredItem<Item> ULTRAPURE_MONOCRYSTALLINE_SILICON = ITEMS.registerSimpleItem("ultrapure_monocrystalline_silicon");
    public static final DeferredItem<Item> CHIP_SUBSTRATE = ITEMS.registerSimpleItem("chip_substrate");
    public static final DeferredItem<Item> SPIRAL_ROTOR = ITEMS.registerSimpleItem("spiral_rotor");
    public static final DeferredItem<Item> MECHANICAL_CHIP = ITEMS.registerSimpleItem("mechanical_chip");
    public static final DeferredItem<Item> INTEGRATED_NEURAL_ROBOT = ITEMS.registerSimpleItem("integrated_neural_robot", new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> UNFINISHED_SPACETIME_ASSEMBLY = ITEMS.registerSimpleItem("unfinished_spacetime_assembly",new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> ETCHED_MONOCRYSTALLINE_SILICON = ITEMS.register("etched_monocrystalline_silicon",()->new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> CATION = ITEMS.registerSimpleItem("cation");
    public static final DeferredItem<Item> ANION = ITEMS.registerSimpleItem("anion");
    public static final DeferredItem<Item> HYDROGEN_ION = ITEMS.registerSimpleItem("hydrogen_ion");
    public static final DeferredItem<Item> HYDROXIDE_ION = ITEMS.registerSimpleItem("hydroxide_ion");
    public static final DeferredItem<Item> ENTROPY = ITEMS.registerSimpleItem("entropy");
    public static final DeferredItem<Item> TIME_INTEGRATION_WORK_CARD = ITEMS.registerSimpleItem("time_integration_work_card");
    public static final DeferredItem<Item> TRUTH_FRUIT = ITEMS.registerSimpleItem("truth_fruit");
    public static final DeferredItem<Item> DUAL_VECTOR_FOIL = ITEMS.register("dual_vector_foil", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> ALPHA_POSITIVE_PARTICLE = ITEMS.registerSimpleItem("alpha_positive_particle");
    public static final DeferredItem<Item> BETA_NEGATIVE_PARTICLE = ITEMS.registerSimpleItem("beta_negative_particle");
    public static final DeferredItem<Item> BALL_LIGHTNING = ITEMS.registerSimpleItem("ball_lightning");
    public static final DeferredItem<Item> STELLAR_PULSATION = ITEMS.registerSimpleItem("stellar_pulsation");
    public static final DeferredItem<net.minecraft.world.item.BlockItem> GRAVITATIONAL_LENS = ITEMS.register("gravitational_lens",
            () -> new org.ae2ts.ae2ts.lens.LensItem(org.ae2ts.ae2ts.lens.LensRegistration.LENS.get(), new Item.Properties()));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> SHIMMERING_LENS = ITEMS.register("shimmering_lens",
            () -> new org.ae2ts.ae2ts.lens.LensItem(org.ae2ts.ae2ts.lens.LensRegistration.SHIMMERING.get(), new Item.Properties()));
    public static final DeferredItem<org.ae2ts.ae2ts.vector.VectorItem> VECTOR = ITEMS.register("vector",
            () -> new org.ae2ts.ae2ts.vector.VectorItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> MOLECULAR_SCISSORS = ITEMS.register("molecular_scissors",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> INFINITE_FORCE = ITEMS.register("infinite_force",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> GRAVITY_PROBE = ITEMS.register("gravity_probe",
            () -> new org.ae2ts.ae2ts.equipment.gravity.GravityProbeItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> SPATIAL_DISTORTER = ITEMS.register("spatial_distorter",
            () -> new org.ae2ts.ae2ts.wormhole.SpatialDistorterItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> PARITY_POCKET_WATCH = ITEMS.register("parity_pocket_watch",
            () -> new org.ae2ts.ae2ts.equipment.parity.ParityPocketWatchItem(new Item.Properties().stacksTo(1)));
    // 动态指针通过服务端罗盘服务追踪完整的陨星核心。
    public static final DeferredItem<Item> VANISHING_COMPASS = ITEMS.register("vanishing_compass",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> ANOMALOUS_SEEDS = org.ae2ts.ae2ts.compat.anomalous.AnomalousConversion.cropEnabled()
            ? ITEMS.register("anomalous_seeds",org.ae2ts.ae2ts.compat.anomalous.AnomalousCropRegistration::seeds) : null;
    public static final DeferredItem<Item> ANOMALOUS_ESSENCE = ITEMS.registerSimpleItem("anomalous_essence");
    public static final DeferredItem<Item> ENTROPY_WHISPER_SEED = ITEMS.register("entropy_whisper_seed", () -> new org.ae2ts.ae2ts.equipment.EntropyWhisperSeedItem(new Item.Properties()));
    public static final DeferredItem<Item> FIRST_COSMIC_VELOCITY_MODULE = ITEMS.registerSimpleItem("first_cosmic_velocity_module");
    public static final DeferredItem<Item> SECOND_COSMIC_VELOCITY_MODULE = ITEMS.registerSimpleItem("second_cosmic_velocity_module");
    public static final DeferredItem<Item> THIRD_COSMIC_VELOCITY_MODULE = ITEMS.registerSimpleItem("third_cosmic_velocity_module");
    public static final DeferredItem<Item> MAXIMUM_ESCAPE_VELOCITY_MODULE = ITEMS.registerSimpleItem("maximum_escape_velocity_module");
    public static final DeferredItem<Item> PHOTON_TRANSCENDENCE_MODULE = ITEMS.registerSimpleItem("photon_transcendence_module");
    public static final DeferredItem<Item> FASTER_THAN_LIGHT_MODULE = ITEMS.registerSimpleItem("faster_than_light_module");
    public static final List<DeferredItem<Item>> TRAVEL_ARMOR_MODULES = List.of(
            FIRST_COSMIC_VELOCITY_MODULE, SECOND_COSMIC_VELOCITY_MODULE, THIRD_COSMIC_VELOCITY_MODULE,
            MAXIMUM_ESCAPE_VELOCITY_MODULE, PHOTON_TRANSCENDENCE_MODULE, FASTER_THAN_LIGHT_MODULE);
    public static final DeferredItem<Item> TIME_STORAGE_HOUSING = ITEMS.registerSimpleItem("time_storage_housing");
    public static final DeferredItem<Item> TIME_STORAGE_COMPONENT_1K = ITEMS.registerSimpleItem("time_storage_component_1k");
    public static final DeferredItem<Item> TIME_STORAGE_COMPONENT_4K = ITEMS.registerSimpleItem("time_storage_component_4k");
    public static final DeferredItem<Item> TIME_STORAGE_COMPONENT_16K = ITEMS.registerSimpleItem("time_storage_component_16k");
    public static final DeferredItem<Item> TIME_STORAGE_COMPONENT_64K = ITEMS.registerSimpleItem("time_storage_component_64k");
    public static final DeferredItem<Item> TIME_STORAGE_COMPONENT_256K = ITEMS.registerSimpleItem("time_storage_component_256k");
    public static final DeferredItem<Item> TIME_STORAGE_COMPONENT_1M = ITEMS.registerSimpleItem("time_storage_component_1m");
    public static final DeferredItem<Item> TIME_STORAGE_COMPONENT_4M = ITEMS.registerSimpleItem("time_storage_component_4m");
    public static final DeferredItem<Item> TIME_STORAGE_COMPONENT_16M = ITEMS.registerSimpleItem("time_storage_component_16m");
    public static final DeferredItem<Item> TIME_STORAGE_COMPONENT_64M = ITEMS.registerSimpleItem("time_storage_component_64m");
    public static final DeferredItem<Item> TIME_STORAGE_COMPONENT_256M = ITEMS.registerSimpleItem("time_storage_component_256m");
    public static final DeferredItem<Item> TIME_STORAGE_COMPONENT_LONG_MAX = ITEMS.registerSimpleItem("time_storage_component_long_max");
    // 组件仍作为合成材料使用；时间由独立的存储元件保存。
    public static final List<DeferredItem<Item>> TIME_STORAGE_COMPONENTS = List.of(
            TIME_STORAGE_COMPONENT_1K, TIME_STORAGE_COMPONENT_4K, TIME_STORAGE_COMPONENT_16K,
            TIME_STORAGE_COMPONENT_64K, TIME_STORAGE_COMPONENT_256K, TIME_STORAGE_COMPONENT_1M,
            TIME_STORAGE_COMPONENT_4M, TIME_STORAGE_COMPONENT_16M, TIME_STORAGE_COMPONENT_64M,
            TIME_STORAGE_COMPONENT_256M, TIME_STORAGE_COMPONENT_LONG_MAX);
    public static final DeferredItem<Item> TIME_STORAGE_CELL_1K = timeStorageCell("1k");
    public static final DeferredItem<Item> TIME_STORAGE_CELL_4K = timeStorageCell("4k");
    public static final DeferredItem<Item> TIME_STORAGE_CELL_16K = timeStorageCell("16k");
    public static final DeferredItem<Item> TIME_STORAGE_CELL_64K = timeStorageCell("64k");
    public static final DeferredItem<Item> TIME_STORAGE_CELL_256K = timeStorageCell("256k");
    public static final DeferredItem<Item> TIME_STORAGE_CELL_1M = timeStorageCell("1m");
    public static final DeferredItem<Item> TIME_STORAGE_CELL_4M = timeStorageCell("4m");
    public static final DeferredItem<Item> TIME_STORAGE_CELL_16M = timeStorageCell("16m");
    public static final DeferredItem<Item> TIME_STORAGE_CELL_64M = timeStorageCell("64m");
    public static final DeferredItem<Item> TIME_STORAGE_CELL_256M = timeStorageCell("256m");
    public static final DeferredItem<Item> TIME_STORAGE_CELL_LONG_MAX = timeStorageCell("long_max");
    public static final DeferredItem<Item> CREATIVE_TIME_CELL = ITEMS.register("creative_time_cell",
            () -> new org.ae2ts.ae2ts.storage.TimeStorageCellItem(new Item.Properties().stacksTo(1),Long.MAX_VALUE,true));
    public static final List<DeferredItem<Item>> TIME_STORAGE_CELLS = List.of(
            TIME_STORAGE_CELL_1K, TIME_STORAGE_CELL_4K, TIME_STORAGE_CELL_16K,
            TIME_STORAGE_CELL_64K, TIME_STORAGE_CELL_256K, TIME_STORAGE_CELL_1M,
            TIME_STORAGE_CELL_4M, TIME_STORAGE_CELL_16M, TIME_STORAGE_CELL_64M,
            TIME_STORAGE_CELL_256M, TIME_STORAGE_CELL_LONG_MAX);

    private static DeferredItem<Item> timeStorageCell(String tier) {
        return ITEMS.register("time_storage_cell_" + tier,
                () -> new org.ae2ts.ae2ts.storage.TimeStorageCellItem(new Item.Properties().stacksTo(1),
                        org.ae2ts.ae2ts.storage.TimeStorageCellItem.tierCapacityB(tier)));
    }

    public static final DeferredItem<Item> STRUCTURE_SCHEDULER = ITEMS.register("structure_scheduler", () -> new org.ae2ts.ae2ts.block.StructureSchedulerItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> TIME_PRESS = ITEMS.register("time_press", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> FIXED_TIME_CIRCUIT = ITEMS.register("fixed_time_circuit", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> TIME_INFUSED_CIRCUIT = ITEMS.register("time_infused_circuit", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> TIME_PROCESSOR = ITEMS.register("time_processor", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> OPTICAL_CIRCUIT_BOARD = ITEMS.registerSimpleItem("optical_circuit_board");
    public static final DeferredItem<Item> SPATIAL_CIRCUIT_BOARD = ITEMS.registerSimpleItem("spatial_circuit_board");
    public static final DeferredItem<Item> TOPOLOGICAL_PROCESSOR = ITEMS.registerSimpleItem("topological_processor");
    public static final DeferredItem<Item> OPTICAL_FIBER = ITEMS.register("optical_fiber", () -> new org.ae2ts.ae2ts.fiber.OpticalFiberItem<>(org.ae2ts.ae2ts.fiber.OpticalFiberPart.Glass.class, org.ae2ts.ae2ts.fiber.OpticalFiberPart.Glass::new, 4));
    public static final DeferredItem<Item> COVERED_OPTICAL_FIBER = ITEMS.register("covered_optical_fiber", () -> new org.ae2ts.ae2ts.fiber.OpticalFiberItem<>(org.ae2ts.ae2ts.fiber.OpticalFiberPart.Covered.class, org.ae2ts.ae2ts.fiber.OpticalFiberPart.Covered::new, 4));
    public static final DeferredItem<Item> DENSE_OPTICAL_FIBER = ITEMS.register("dense_optical_fiber", () -> new org.ae2ts.ae2ts.fiber.OpticalFiberItem<>(org.ae2ts.ae2ts.fiber.OpticalFiberPart.Dense.class, org.ae2ts.ae2ts.fiber.OpticalFiberPart.Dense::new, 8));
    public static final DeferredItem<Item> DENSE_COVERED_OPTICAL_FIBER = ITEMS.register("dense_covered_optical_fiber", () -> new org.ae2ts.ae2ts.fiber.OpticalFiberItem<>(org.ae2ts.ae2ts.fiber.OpticalFiberPart.DenseCovered.class, org.ae2ts.ae2ts.fiber.OpticalFiberPart.DenseCovered::new, 8));
    public static final DeferredItem<Item> SMART_OPTICAL_FIBER = ITEMS.register("smart_optical_fiber", () -> new org.ae2ts.ae2ts.fiber.OpticalFiberItem<>(org.ae2ts.ae2ts.fiber.OpticalFiberPart.Smart.class, org.ae2ts.ae2ts.fiber.OpticalFiberPart.Smart::new, 4));
    public static final DeferredItem<Item> HYPERSPACETIME_ACCELERATION_CARD = ITEMS.register("hyperspacetime_acceleration_card",org.ae2ts.ae2ts.upgrade.HyperspacetimeCard::new);
}
