package org.ae2ts.ae2ts;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.ae2ts.ae2ts.Ae2ts.MOD_ID;

@EventBusSubscriber(modid = MOD_ID)
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.BooleanValue LOG_DIRT_BLOCK = BUILDER.comment("Whether to log the dirt block on common setup").define("logDirtBlock", true);

    private static final ModConfigSpec.IntValue MAGIC_NUMBER = BUILDER.comment("A magic number").defineInRange("magicNumber", 42, 0, Integer.MAX_VALUE);

    public static final ModConfigSpec.ConfigValue<String> MAGIC_NUMBER_INTRODUCTION = BUILDER.comment("What you want the introduction message to be for the magic number").define("magicNumberIntroduction", "The magic number is... ");

    private static final ModConfigSpec.ConfigValue<List<? extends String>> ITEM_STRINGS = BUILDER.comment("A list of items to log on common setup.").defineListAllowEmpty("items", List.of("minecraft:iron_ingot"), Config::validateItemName);

    private static final ModConfigSpec.IntValue SNAPSHOT_KEYS = BUILDER.comment("Maximum distinct resources in one exact crafting snapshot.").defineInRange("exactPlannerMaxSnapshotKeys",65536,8192,262144);
    private static final ModConfigSpec.IntValue PLAN_VISITS = BUILDER.comment("Maximum solver visits per exact plan; independent of resource count.").defineInRange("exactPlannerMaxVisits",1000000,8192,10000000);
    private static final ModConfigSpec.IntValue PLAN_NODES = BUILDER.comment("Maximum expanded tree addresses retained per exact plan.").defineInRange("exactPlannerMaxTreeNodes",131072,8192,524288);
    private static final ModConfigSpec.IntValue PLAN_SECONDS = BUILDER.comment("Maximum worker calculation time per exact plan in seconds.").defineInRange("exactPlannerMaxSeconds",15,1,120);
    static final ModConfigSpec SPEC = BUILDER.build();
    public static volatile int exactPlannerMaxSnapshotKeys=65536,exactPlannerMaxVisits=1000000,exactPlannerMaxTreeNodes=131072,exactPlannerMaxSeconds=15;

    public static boolean logDirtBlock;
    public static int magicNumber;
    public static String magicNumberIntroduction;
    public static Set<Item> items;

    private static boolean validateItemName(final Object obj) {
        return obj instanceof String itemName && BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(itemName));
    }

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {
        if(event.getConfig().getSpec()!=SPEC)return;
        exactPlannerMaxSnapshotKeys=SNAPSHOT_KEYS.get();exactPlannerMaxVisits=PLAN_VISITS.get();
        exactPlannerMaxTreeNodes=PLAN_NODES.get();exactPlannerMaxSeconds=PLAN_SECONDS.get();
        logDirtBlock = LOG_DIRT_BLOCK.get();
        magicNumber = MAGIC_NUMBER.get();
        magicNumberIntroduction = MAGIC_NUMBER_INTRODUCTION.get();

        items = ITEM_STRINGS.get().stream().map(itemName -> BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemName))).collect(Collectors.toSet());
    }
}


