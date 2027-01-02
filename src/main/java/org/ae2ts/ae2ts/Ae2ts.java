package org.ae2ts.ae2ts;

import com.mojang.logging.LogUtils;
import Item.ModItem;
import org.ae2ts.ae2ts.block.TimePortBlock;
import org.ae2ts.ae2ts.crystal.TimeCrystalGrowthRegistration;
import org.ae2ts.ae2ts.motherrock.TimeCrystalMotherRockRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import appeng.api.stacks.AEItemKey;

@Mod(Ae2ts.MOD_ID)
public class Ae2ts {
    public static final String MOD_ID = "ae2ts";
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final DeferredBlock<Block> EXAMPLE_BLOCK = BLOCKS.registerSimpleBlock("example_block", BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> EXAMPLE_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("example_block", EXAMPLE_BLOCK);

    public static final DeferredBlock<Block> ME_INTERFACE_ASSEMBLY = BLOCKS.register("me_interface_assembly",
            () -> new org.ae2ts.ae2ts.port.MEAssemblyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(3.5F, 6.0F).sound(net.minecraft.world.level.block.SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> ME_INTERFACE_ASSEMBLY_ITEM = ITEMS.registerSimpleBlockItem(
            "me_interface_assembly", ME_INTERFACE_ASSEMBLY);

    public static final DeferredBlock<Block> SPACETIME_CASING = BLOCKS.registerSimpleBlock("spacetime_casing",
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F)
                    .sound(net.minecraft.world.level.block.SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> SPACETIME_CASING_ITEM = ITEMS.registerSimpleBlockItem(
            "spacetime_casing", SPACETIME_CASING);

    public static final DeferredBlock<TimePortBlock> TIME_INPUT_PORT = registerTimePort("time_input_port");
    public static final DeferredItem<BlockItem> TIME_INPUT_PORT_ITEM = ITEMS.registerSimpleBlockItem(TIME_INPUT_PORT);
    public static final DeferredBlock<TimePortBlock> TIME_OUTPUT_PORT = registerTimePort("time_output_port");
    public static final DeferredItem<BlockItem> TIME_OUTPUT_PORT_ITEM = ITEMS.registerSimpleBlockItem(TIME_OUTPUT_PORT);

    private static DeferredBlock<TimePortBlock> registerTimePort(String id) {
        return BLOCKS.register(id, () -> new TimePortBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
                .strength(3.0F, 6.0F).sound(net.minecraft.world.level.block.SoundType.METAL).requiresCorrectToolForDrops()));
    }

    public static final DeferredBlock<org.ae2ts.ae2ts.assembly.MolecularDisassemblyBlock> MOLECULAR_DISASSEMBLY_WORKBENCH = BLOCKS.register(
            "molecular_disassembly_workbench",
            () -> new org.ae2ts.ae2ts.assembly.MolecularDisassemblyBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F)
                            .sound(net.minecraft.world.level.block.SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> MOLECULAR_DISASSEMBLY_WORKBENCH_ITEM = ITEMS.registerSimpleBlockItem(
            "molecular_disassembly_workbench", MOLECULAR_DISASSEMBLY_WORKBENCH);

    public static final DeferredBlock<org.ae2ts.ae2ts.block.TransmissionLensBlock> TRANSMISSION_LENS = BLOCKS.register("transmission_lens",
        () -> new org.ae2ts.ae2ts.block.TransmissionLensBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.QUARTZ).strength(2.0F,6.0F).sound(net.minecraft.world.level.block.SoundType.GLASS).noOcclusion().requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> TRANSMISSION_LENS_ITEM = ITEMS.registerSimpleBlockItem("transmission_lens",TRANSMISSION_LENS);
    public static final DeferredBlock<org.ae2ts.ae2ts.block.TriangularPrismBlock> TRIANGULAR_PRISM = BLOCKS.register("triangular_prism",
        () -> new org.ae2ts.ae2ts.block.TriangularPrismBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
            .strength(1.5F).sound(net.minecraft.world.level.block.SoundType.GLASS).noOcclusion().requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> TRIANGULAR_PRISM_ITEM = ITEMS.registerSimpleBlockItem("triangular_prism",TRIANGULAR_PRISM);
    public static final DeferredBlock<org.ae2ts.ae2ts.block.PhotosensitivePortBlock> PHOTOSENSITIVE_PORT = BLOCKS.register("photosensitive_port",
            () -> new org.ae2ts.ae2ts.block.PhotosensitivePortBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.QUARTZ).strength(3.0F,6.0F)
                    .sound(net.minecraft.world.level.block.SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> PHOTOSENSITIVE_PORT_ITEM = ITEMS.registerSimpleBlockItem("photosensitive_port",PHOTOSENSITIVE_PORT);
    public static final DeferredBlock<org.ae2ts.ae2ts.block.PhotoelectricIrradiationControllerBlock> PHOTOELECTRIC_IRRADIATION_CONTROLLER = BLOCKS.register(
            "photoelectric_irradiation_controller",
            () -> new org.ae2ts.ae2ts.block.PhotoelectricIrradiationControllerBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F)
                            .sound(net.minecraft.world.level.block.SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> PHOTOELECTRIC_IRRADIATION_CONTROLLER_ITEM = ITEMS.registerSimpleBlockItem(
            "photoelectric_irradiation_controller", PHOTOELECTRIC_IRRADIATION_CONTROLLER);

    public static final DeferredBlock<Block> ME_STANDARD_WAVE_FUNCTION_GENERATOR = BLOCKS.register("me_standard_wave_function_generator",
            () -> new org.ae2ts.ae2ts.lens.WaveCenterBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(3.0F, 6.0F)
                            .sound(net.minecraft.world.level.block.SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> ME_STANDARD_WAVE_FUNCTION_GENERATOR_ITEM = ITEMS.registerSimpleBlockItem(
            "me_standard_wave_function_generator", ME_STANDARD_WAVE_FUNCTION_GENERATOR);

    public static final DeferredBlock<org.ae2ts.ae2ts.block.MeStandardOscilloscopeBlock> ME_STANDARD_OSCILLOSCOPE = BLOCKS.register("me_standard_oscilloscope",
            () -> new org.ae2ts.ae2ts.block.MeStandardOscilloscopeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0F, 6.0F)
                    .sound(net.minecraft.world.level.block.SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> ME_STANDARD_OSCILLOSCOPE_ITEM = ITEMS.registerSimpleBlockItem("me_standard_oscilloscope", ME_STANDARD_OSCILLOSCOPE);

    public static final DeferredBlock<org.ae2ts.ae2ts.block.ConveyorBeltBlock> CONVEYOR_BELT = BLOCKS.register("conveyor_belt",
            () -> new org.ae2ts.ae2ts.block.ConveyorBeltBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0F, 6.0F)
                    .sound(net.minecraft.world.level.block.SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> CONVEYOR_BELT_ITEM = ITEMS.registerSimpleBlockItem("conveyor_belt", CONVEYOR_BELT);

    public static final DeferredBlock<org.ae2ts.ae2ts.lithography.LithographyInputBlock> SHIMMERING_BLOCK = BLOCKS.register("shimmering_block",()->new org.ae2ts.ae2ts.lithography.LithographyInputBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(3.0F, 6.0F)
                    .sound(net.minecraft.world.level.block.SoundType.AMETHYST).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> SHIMMERING_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("shimmering_block", SHIMMERING_BLOCK);

    public static final DeferredBlock<org.ae2ts.ae2ts.block.LaserEmitterBlock> LASER_EMITTER = BLOCKS.register("laser_emitter",
            () -> new org.ae2ts.ae2ts.block.LaserEmitterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(3.0F, 6.0F)
                    .sound(net.minecraft.world.level.block.SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> LASER_EMITTER_ITEM = ITEMS.registerSimpleBlockItem("laser_emitter", LASER_EMITTER);

    public static final DeferredBlock<org.ae2ts.ae2ts.block.SpacetimeControllerBlock> SPACETIME_CONTROLLER = BLOCKS.register("spacetime_controller",org.ae2ts.ae2ts.block.SpacetimeControllerBlock::new);
    public static final DeferredItem<BlockItem> SPACETIME_CONTROLLER_ITEM = ITEMS.registerSimpleBlockItem("spacetime_controller", SPACETIME_CONTROLLER);

    public static final DeferredBlock<Block> CESIUM_ORE = BLOCKS.registerSimpleBlock("cesium_ore",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_ORE));
    public static final DeferredItem<BlockItem> CESIUM_ORE_ITEM = ITEMS.registerSimpleBlockItem("cesium_ore", CESIUM_ORE);
    public static final DeferredBlock<Block> DEEPSLATE_CESIUM_ORE = BLOCKS.registerSimpleBlock("deepslate_cesium_ore",
            BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_GOLD_ORE));
    public static final DeferredItem<BlockItem> DEEPSLATE_CESIUM_ORE_ITEM = ITEMS.registerSimpleBlockItem(
            "deepslate_cesium_ore", DEEPSLATE_CESIUM_ORE);

    public static final DeferredBlock<Block> TIME_CRYSTAL_BLOCK = BLOCKS.registerSimpleBlock("time_crystal_block",
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(3.0F, 6.0F)
                    .noOcclusion().isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false)
                    .sound(net.minecraft.world.level.block.SoundType.AMETHYST).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> TIME_CRYSTAL_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("time_crystal_block", TIME_CRYSTAL_BLOCK);
    public static final DeferredBlock<Block> TIME_INJECTED_CRYSTAL_BLOCK = BLOCKS.registerSimpleBlock("time_injected_crystal_block",
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(3.0F, 6.0F)
                    .noOcclusion().isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false)
                    .sound(net.minecraft.world.level.block.SoundType.AMETHYST).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> TIME_INJECTED_CRYSTAL_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("time_injected_crystal_block", TIME_INJECTED_CRYSTAL_BLOCK);
    public static final DeferredItem<Item> EXAMPLE_ITEM = ITEMS.registerSimpleItem("example_item", new Item.Properties().food(new FoodProperties.Builder().alwaysEdible().nutrition(1).saturationModifier(2f).build()));
    public static final DeferredItem<BrainInterfaceItem> BRAIN_INTERFACE = ITEMS.register("brain_interface", () -> new BrainInterfaceItem(new Item.Properties().stacksTo(1)));

    // 创建本模组的创造模式物品栏，并将其排列在战斗物品栏之后。
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EXAMPLE_TAB = CREATIVE_MODE_TABS.register("example_tab", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.ae2ts")).withTabsBefore(CreativeModeTabs.COMBAT).icon(() -> ModItem.Time_Crystal.get().getDefaultInstance()).displayItems((parameters, output) -> {
        output.accept(BRAIN_INTERFACE.get());
        output.accept(ModItem.INTEGRATED_NEURAL_ROBOT.get());
        output.accept(ModItem.STRUCTURE_SCHEDULER.get());
        output.accept(ModItem.VECTOR.get());
        output.accept(ModItem.MOLECULAR_SCISSORS.get());
        output.accept(MOLECULAR_DISASSEMBLY_WORKBENCH_ITEM.get());
        output.accept(PHOTOELECTRIC_IRRADIATION_CONTROLLER_ITEM.get());
        output.accept(LASER_EMITTER_ITEM.get());
        output.accept(SHIMMERING_BLOCK_ITEM.get());
        output.accept(CONVEYOR_BELT_ITEM.get());
        output.accept(ME_STANDARD_OSCILLOSCOPE_ITEM.get());
        output.accept(ME_STANDARD_WAVE_FUNCTION_GENERATOR_ITEM.get());
        output.accept(PHOTOSENSITIVE_PORT_ITEM.get());
        output.accept(TRANSMISSION_LENS_ITEM.get());
        output.accept(TRIANGULAR_PRISM_ITEM.get());
        output.accept(SPACETIME_CONTROLLER_ITEM.get());
        output.accept(ModItem.GRAVITY_PROBE.get());
        output.accept(ModItem.SPATIAL_DISTORTER.get());
        output.accept(ModItem.PARITY_POCKET_WATCH.get());
        output.accept(ModItem.VANISHING_COMPASS.get());
        if(ModItem.ANOMALOUS_SEEDS!=null)output.accept(ModItem.ANOMALOUS_SEEDS.get());
        output.accept(ModItem.ANOMALOUS_ESSENCE.get());
        output.accept(ModItem.ENTROPY_WHISPER_SEED.get());
        output.accept(org.ae2ts.ae2ts.equipment.travel.TravelArmorRegistration.CHESTPLATE.get());
        ModItem.TRAVEL_ARMOR_MODULES.forEach(item -> output.accept(item.get()));
        output.accept(org.ae2ts.ae2ts.entity.FluixZombieRegistration.EGG.get());
        output.accept(ModItem.TIME_STORAGE_HOUSING.get());
        ModItem.TIME_STORAGE_COMPONENTS.forEach(item -> output.accept(item.get()));
        ModItem.TIME_STORAGE_CELLS.forEach(item -> output.accept(item.get()));
        output.accept(ModItem.CREATIVE_TIME_CELL.get());
        output.accept(org.ae2ts.ae2ts.storage.SpacetimeCellRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.storage.cosmic.CosmicCellRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration.ITEM.get());
        output.accept(ModItem.Time_Crystal.get());
        output.accept(ModItem.LUX_CRYSTAL.get());
        output.accept(ModItem.HALF_DOPED_MONOCRYSTALLINE_SILICON.get());
        output.accept(ModItem.ULTRAPURE_MONOCRYSTALLINE_SILICON.get());
        output.accept(ModItem.CHIP_SUBSTRATE.get());
        output.accept(ModItem.MECHANICAL_CHIP.get());
        output.accept(ModItem.SPIRAL_ROTOR.get());
        output.accept(ModItem.ENTROPY.get());
        output.accept(ModItem.TRUTH_FRUIT.get());
        output.accept(ModItem.DUAL_VECTOR_FOIL.get());
        output.accept(ModItem.CATION.get());
        output.accept(ModItem.ANION.get());
        output.accept(ModItem.HYDROGEN_ION.get());
        output.accept(ModItem.HYDROXIDE_ION.get());
        output.accept(ModItem.ALPHA_POSITIVE_PARTICLE.get());
        output.accept(ModItem.BETA_NEGATIVE_PARTICLE.get());
        output.accept(ModItem.BALL_LIGHTNING.get());
        output.accept(ModItem.STELLAR_PULSATION.get());
        org.ae2ts.ae2ts.yggdrasil.YggdrasilRegistration.ITEMS.forEach(item -> output.accept(item.get()));
        output.accept(ModItem.GRAVITATIONAL_LENS.get());
        output.accept(ModItem.SHIMMERING_LENS.get());
        output.accept(org.ae2ts.ae2ts.block.ShimmeringSupportRegistration.ITEM.get());
        org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration.ALL_ITEMS.forEach(item -> output.accept(item.get()));
        output.accept(org.ae2ts.ae2ts.material.QuantumIngotRegistration.SPATIAL_INGOT.get());
        output.accept(org.ae2ts.ae2ts.material.QuantumIngotRegistration.TIME_INGOT.get());
        output.accept(CESIUM_ORE_ITEM.get());
        output.accept(DEEPSLATE_CESIUM_ORE_ITEM.get());
        output.accept(ModItem.RAW_CESIUM.get());
        output.accept(ModItem.CESIUM_INGOT.get());
        output.accept(ModItem.CESIUM_OXIDE_INGOT.get());
        output.accept(ModItem.CESIUM_PEROXIDE_INGOT.get());
        output.accept(org.ae2ts.ae2ts.equipment.gravity.GravitySlingshotRegistration.ITEM.get());
        output.accept(TIME_CRYSTAL_BLOCK_ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.LuxCrystalBlockRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.FieldFoundationRegistration.FIELD_SHELL_ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.FieldFoundationRegistration.BLACK_HOLE_NUCLEON_ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.ConstraintCubeRegistration.TIME_ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.ConstraintCubeRegistration.SPACE_ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.ConstraintCubeRegistration.SPACETIME_ITEM.get());
        output.accept(SPACETIME_CASING_ITEM.get());
        output.accept(TIME_INPUT_PORT_ITEM.get());
        output.accept(TIME_OUTPUT_PORT_ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.AntiEntropyBlockRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.AntiEntropyCoreRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration.ITEM.get());
        org.ae2ts.ae2ts.block.TimeCoreRegistration.ALL.forEach(entry -> output.accept(entry.item().get()));
        output.accept(org.ae2ts.ae2ts.block.ProgressiveSpatialCoreRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.ParityLeftHelixHubRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.SilverKeyholeRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.neural.SympatheticRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.TomPlushRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.ParityLeftHelixHubRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.GeometricDeconstructionCubeRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.TimeUnitRegistration.MEMORY.item().get());
        output.accept(org.ae2ts.ae2ts.block.TimeUnitRegistration.PARALLEL.item().get());
        output.accept(org.ae2ts.ae2ts.block.AeUnitRegistration.INSTANT_EXECUTION.item().get());
        output.accept(org.ae2ts.ae2ts.block.TimeUnitRegistration.ENTROPY_REDUCTION.item().get());
        output.accept(TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_DAMAGED_ITEM.get());
        output.accept(TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_CRACKED_ITEM.get());
        output.accept(TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_FLAWED_ITEM.get());
        output.accept(TimeCrystalMotherRockRegistration.ENTROPY_INCREASED_FLAWLESS_ITEM.get());
        org.ae2ts.ae2ts.motherrock.LuxMotherRockRegistration.ALL.forEach(entry -> output.accept(entry.item().get()));
        output.accept(TimeCrystalGrowthRegistration.SPORE_ITEM.get());
        output.accept(TimeCrystalGrowthRegistration.SPROUT_ITEM.get());
        output.accept(TimeCrystalGrowthRegistration.PLANT_ITEM.get());
        output.accept(TimeCrystalGrowthRegistration.CLUSTER_ITEM.get());
        org.ae2ts.ae2ts.crystal.LuxCrystalGrowthRegistration.ALL.forEach(entry -> output.accept(entry.item().get()));
        output.accept(TIME_INJECTED_CRYSTAL_BLOCK_ITEM.get());
        output.accept(org.ae2ts.ae2ts.injector.TimeInjectorRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration.ITEM.get());
        org.ae2ts.ae2ts.block.AeUnitRegistration.ALL.stream()
                .filter(entry -> entry!=org.ae2ts.ae2ts.block.AeUnitRegistration.INSTANT_EXECUTION)
                .forEach(entry -> output.accept(entry.item().get()));
        output.accept(org.ae2ts.ae2ts.block.DomeAssemblyUnitRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.CosmicEyeRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.CosmicEyeRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.SpacetimeFactoryNucleusRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.SpacetimeFactoryNucleusRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration.EXTENDED_ITEM.get());
        output.accept(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.TIME_ITEM.get());
        output.accept(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.CATCHUP_ITEM.get());
        output.accept(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.SURPASS_ITEM.get());
        output.accept(ME_INTERFACE_ASSEMBLY_ITEM.get());
        output.accept(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.TIME_PART.get());
        output.accept(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.CATCHUP_PART.get());
        output.accept(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.SURPASS_PART.get());
        output.accept(org.ae2ts.ae2ts.terminal.SpacetimeInventoryTerminalRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.request.NetworkRequestRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.io.SpacetimeIOPortRegistration.ITEM.get());
        output.accept(org.ae2ts.ae2ts.block.SpacetimeLogicGateRegistration.ITEM.get());
        org.ae2ts.ae2ts.block.AccessPortRegistration.ALL.forEach(entry -> output.accept(entry.item().get()));
        org.ae2ts.ae2ts.block.PolishedCrystalRegistration.ALL.forEach(entry -> output.accept(entry.item().get()));
        output.accept(ModItem.TIME_PRESS.get());
        output.accept(ModItem.FIXED_TIME_CIRCUIT.get());
        output.accept(ModItem.TIME_INFUSED_CIRCUIT.get());
        output.accept(ModItem.TIME_PROCESSOR.get());
        output.accept(ModItem.OPTICAL_CIRCUIT_BOARD.get());
        output.accept(ModItem.SPATIAL_CIRCUIT_BOARD.get());
        output.accept(ModItem.TOPOLOGICAL_PROCESSOR.get());
        output.accept(ModItem.OPTICAL_FIBER.get());
        output.accept(ModItem.COVERED_OPTICAL_FIBER.get());
        output.accept(ModItem.DENSE_OPTICAL_FIBER.get());
        output.accept(ModItem.DENSE_COVERED_OPTICAL_FIBER.get());
        output.accept(ModItem.SMART_OPTICAL_FIBER.get());
        output.accept(ModItem.HYPERSPACETIME_ACCELERATION_CARD.get());
    }).build());

    // 加载模组时首先执行模组主类的构造方法。
    // FML 会识别 IEventBus、ModContainer 等参数类型并自动传入对应实例。
    public Ae2ts(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(BrainInterfaceNetwork::register);
        BrainInventoryMenu.register(modEventBus);
        modEventBus.addListener(org.ae2ts.ae2ts.equipment.gravity.GravityProbeNetwork::register);
        modEventBus.addListener(org.ae2ts.ae2ts.wormhole.WormholeNetwork::register);
        modEventBus.addListener(org.ae2ts.ae2ts.equipment.travel.TravelArmorNetwork::register);
        modEventBus.addListener(org.ae2ts.ae2ts.genesis.GenesisNetwork::register);
        modEventBus.addListener(org.ae2ts.ae2ts.equipment.parity.ParityWatchNetwork::register);
        modEventBus.addListener(org.ae2ts.ae2ts.machine.MegastructureStatusNetwork::register);
        modEventBus.addListener(org.ae2ts.ae2ts.dimension.CollapseLightNetwork::register);
        modEventBus.addListener(org.ae2ts.ae2ts.block.BuildObstructionNetwork::register);
        modEventBus.addListener(org.ae2ts.ae2ts.block.SchedulerSelection::register);
        modEventBus.addListener(org.ae2ts.ae2ts.spatial.SpatialPatternNetwork::register);
        modEventBus.addListener(org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork::register);
        modEventBus.addListener(org.ae2ts.ae2ts.crafting.amount.OrderAmountNetwork::register);

        org.ae2ts.ae2ts.injector.TimeInjectorRegistration.register(modEventBus);
        org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.register(modEventBus);
        org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration.register(modEventBus);
        org.ae2ts.ae2ts.assembly.MolecularDisassemblyRegistration.register(modEventBus);
        org.ae2ts.ae2ts.lithography.LithographyRegistration.register(modEventBus);
        org.ae2ts.ae2ts.port.PortRegistration.register(modEventBus);
        org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration.register(modEventBus);
        org.ae2ts.ae2ts.compat.create.TimeCrafterRegistration.register(modEventBus);
        org.ae2ts.ae2ts.compat.faa.TimeForgeRegistration.register(modEventBus);
        org.ae2ts.ae2ts.compat.draconic.TimeFusionRegistration.register(modEventBus);
        org.ae2ts.ae2ts.compat.mystical.TimeAltarRegistration.register(modEventBus);
        org.ae2ts.ae2ts.compat.magic.TimeMagicRegistration.register(modEventBus);
        org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.register(modEventBus);
        org.ae2ts.ae2ts.terminal.SpacetimeInventoryTerminalRegistration.register(modEventBus);
        org.ae2ts.ae2ts.request.NetworkRequestRegistration.register(modEventBus);
        org.ae2ts.ae2ts.io.SpacetimeIOPortRegistration.register(modEventBus);
        org.ae2ts.ae2ts.substance.TimeSubstanceRegistration.register(modEventBus);
        org.ae2ts.ae2ts.storage.SpacetimeCellRegistration.register(modEventBus);
        org.ae2ts.ae2ts.storage.cosmic.CosmicCellRegistration.register(modEventBus);
        org.ae2ts.ae2ts.storage.TimeStorageCellRegistration.register(modEventBus);
        org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration.register(modEventBus);
        org.ae2ts.ae2ts.block.AccessPortRegistration.register();
        org.ae2ts.ae2ts.block.AccessPortRegistration.register(modEventBus);
        org.ae2ts.ae2ts.block.PolishedCrystalRegistration.register();
        org.ae2ts.ae2ts.block.LuxCrystalBlockRegistration.register();
        org.ae2ts.ae2ts.yggdrasil.YggdrasilRegistration.register(modEventBus);
        org.ae2ts.ae2ts.block.SpacetimeFactoryNucleusRegistration.register();
        org.ae2ts.ae2ts.factory.FactoryRegistration.register(modEventBus);
        org.ae2ts.ae2ts.machine.BatchRegistration.register(modEventBus);
        org.ae2ts.ae2ts.meinterface.InterfaceProductionRecipes.register(modEventBus);
        org.ae2ts.ae2ts.block.FieldFoundationRegistration.register();
        org.ae2ts.ae2ts.block.ConstraintCubeRegistration.register();
        org.ae2ts.ae2ts.block.AntiEntropyBlockRegistration.register();
        org.ae2ts.ae2ts.block.AntiEntropyCoreRegistration.register();
        org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration.register(modEventBus);
        org.ae2ts.ae2ts.block.SpacetimeControllerRegistration.register(modEventBus);
        org.ae2ts.ae2ts.block.TimeCoreRegistration.register();
        org.ae2ts.ae2ts.block.ProgressiveSpatialCoreRegistration.register();
        org.ae2ts.ae2ts.block.ParityLeftHelixHubRegistration.register();
        org.ae2ts.ae2ts.block.SilverKeyholeRegistration.register();
        org.ae2ts.ae2ts.neural.SympatheticRegistration.register(modEventBus);
        org.ae2ts.ae2ts.block.TomPlushRegistration.register();
        org.ae2ts.ae2ts.block.ParityLeftHelixHubRegistration.register();
        org.ae2ts.ae2ts.block.ShimmeringSupportRegistration.register();
        org.ae2ts.ae2ts.block.SpacetimeLogicGateRegistration.register(modEventBus);
        org.ae2ts.ae2ts.lens.LensRegistration.register(modEventBus);
        org.ae2ts.ae2ts.block.GeometricDeconstructionCubeRegistration.register();
        org.ae2ts.ae2ts.hollow.HollowRegistration.register(modEventBus);
        org.ae2ts.ae2ts.cosmiceye.CosmicEyeSystems.register(modEventBus);
        org.ae2ts.ae2ts.block.TimeUnitRegistration.register();
        org.ae2ts.ae2ts.block.AeUnitRegistration.register();
        org.ae2ts.ae2ts.block.DomeAssemblyUnitRegistration.register();
        org.ae2ts.ae2ts.block.CosmicEyeRegistration.register();
        org.ae2ts.ae2ts.block.CosmicEyeRegistration.register();
        org.ae2ts.ae2ts.spatial.SpatialRegistration.register(modEventBus);
        TimeCrystalMotherRockRegistration.register();
        org.ae2ts.ae2ts.motherrock.LuxMotherRockRegistration.register();
        TimeCrystalGrowthRegistration.register();
        org.ae2ts.ae2ts.crystal.LuxCrystalGrowthRegistration.register();
        org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration.register();
        org.ae2ts.ae2ts.material.QuantumIngotRegistration.register();
        org.ae2ts.ae2ts.equipment.gravity.GravitySlingshotRegistration.register(modEventBus);
        org.ae2ts.ae2ts.equipment.travel.TravelArmorRegistration.register(modEventBus);
        org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalRegistration.register(modEventBus);
        org.ae2ts.ae2ts.worldgen.FallenStarWorldgen.register(modEventBus);
        modEventBus.addListener(org.ae2ts.ae2ts.equipment.compass.VanishingCompassNetwork::register);
        org.ae2ts.ae2ts.entity.FluixZombieRegistration.register(modEventBus);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        ModItem.ITEMS.register(modEventBus);
        org.ae2ts.ae2ts.compat.anomalous.AnomalousCropRegistration.register(modEventBus);
        org.ae2ts.ae2ts.transform.TimeTransformRegistration.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        // 只有需要 Ae2ts 类直接响应事件时，才需要注册该实例。
        // 如果此类中没有下方 onServerStarting() 这类带 @SubscribeEvent 注解的方法，则无需注册。
        NeoForge.EVENT_BUS.register(this);

        modEventBus.addListener(this::addCreative);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        modContainer.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        modContainer.registerConfig(ModConfig.Type.SERVER, BrainInterfaceConfig.SPEC, BrainInterfaceConfig.FILE_NAME);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(org.ae2ts.ae2ts.compat.TimeWorkstationCard::register);
        event.enqueueWork(org.ae2ts.ae2ts.compat.OmniBatchBridge::register);
        event.enqueueWork(org.ae2ts.ae2ts.upgrade.HyperspacetimeCard::register);
        event.enqueueWork(() -> appeng.api.features.GridLinkables.register(BRAIN_INTERFACE.get(), new BrainInterfaceItem.LinkHandler()));
        event.enqueueWork(() -> appeng.api.features.GridLinkables.register(ModItem.STRUCTURE_SCHEDULER.get(), new org.ae2ts.ae2ts.block.StructureSchedulerItem.LinkHandler()));

        if (Config.logDirtBlock) LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));

        LOGGER.info(Config.magicNumberIntroduction + Config.magicNumber);

        Config.items.forEach((item) -> LOGGER.info("ITEM >> {}", item.toString()));
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().location().equals(net.minecraft.resources.ResourceLocation.parse("neoecoae:main")))
            event.accept(ModItem.TIME_INTEGRATION_WORK_CARD.get());
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // 服务端配置在首次加载数据包之后才载入，因此应在玩家加入前重建相关配方。
        if(org.ae2ts.ae2ts.compat.TimeComponentRecipes.configurationChanged()){
            var server=event.getServer();
            var reload=server.reloadResources(server.getPackRepository().getSelectedIds());
            server.managedBlock(reload::isDone);reload.join();
        }
        LOGGER.info("HELLO from server starting");
    }

    @EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            BrainInterfaceConfig.prepareForFirstWorld();
            net.neoforged.fml.ModList.get().getModContainerById(MOD_ID).orElseThrow()
                    .registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                            net.neoforged.neoforge.client.gui.ConfigurationScreen::new);
            LOGGER.info("HELLO FROM CLIENT SETUP");
            LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
        }
    }
}







