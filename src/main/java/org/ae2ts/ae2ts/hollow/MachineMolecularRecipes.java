package org.ae2ts.ae2ts.hollow;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Set;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.crafting.ServerInstantRecipes;
import org.ae2ts.ae2ts.machine.TierRecipeCatalog;

/** Decode known machine formats from the loaded server recipe, including datapack and script overrides. */
final class MachineMolecularRecipes {
    private static final Set<String> SUPPORTED = Set.of(
            "advanced_ae:reaction", "extendedae:crystal_assembler", "extendedae:circuit_cutter",
            "neoecoae:integrated_working_station", "neoecoae:large_integrated_working_station",
            "neoecoprototype:processor_assembler",
            "ae2cs:crystal_aggregator_recipe_serializer", "ae2cs:crystal_pulverizer_recipe_serializer",
            "ae2cs:crystal_infuser_recipe_serializer", "ae2cs:resonating_aggregator_factory_recipe_serializer",
            "ae2cs:pulse_centrifuge_recipe_serializer", "ae2cs:circuit_etcher_recipe_serializer",
            "ae2lt:lightning_assembly", "ae2lt:lightning_simulation", "ae2lt:lightning_transform",
            "ae2lt:overload_processing", "ae2lt:firmament_conversion",
            "ae2_gvt:gravity_processing", "ae2_gvt:fusion", "ae2_gvt:hole_conversion",
            "mekmm:pressing", "mekmm:stamper", "mekmm:lathe", "mekmm:rolling_mill",
            "mysticalagriculture:infusion", "mysticalagriculture:awakening", "mysticalagriculture:reprocessor",
            "draconicevolution:fusion_crafting");

    static void index(MolecularResources.Index index, Level level, RecipeHolder<?> holder) {
        var serializer = BuiltInRegistries.RECIPE_SERIALIZER.getKey(holder.value().getSerializer());
        if (serializer == null || !SUPPORTED.contains(serializer.toString())) return;
        var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var data = Recipe.CODEC.encodeStart(ops, holder.value()).getOrThrow().getAsJsonObject();
        var inputs = new ArrayList<GenericStack>();
        switch (serializer.getNamespace()) {
            case "ae2cs" -> data.remove("energy_cost");
            case "ae2lt" -> data.remove("processTime");
            case "ae2_gvt" -> {
                for (var field : new String[]{"time","power","temperature","gravitons","antigravitons","hole"})
                    data.remove(field);
                for (var field : new String[]{"keys","network_costs"}) {
                    if (!data.has(field)) continue;
                    for (var element : data.remove(field).getAsJsonArray()) {
                        var kind = element.getAsJsonObject().get("#t").getAsString();
                        if (kind.equals("ae2_gvt:graviton") || kind.equals("ae2lt:lightning")) continue;
                        inputs.add(GenericStack.CODEC.parse(ops, element).getOrThrow());
                    }
                }
            }
            case "mekmm" -> {
                if (serializer.getPath().equals("stamper")) data.remove("mold"); // reusable
                if (serializer.getPath().equals("pressing")) {
                    data.add("input_a", data.remove("primary_input"));
                    data.add("input_b", data.remove("secondary_input"));
                    data.add("input_c", data.remove("tertiary_input"));
                }
            }
            case "mysticalagriculture" -> {
                data.remove("transfer_components");
                if (serializer.getPath().equals("infusion")) {
                    // Crop components resolve against the server's registered crop, including custom seed bases.
                    var altar = Ingredient.CODEC_NONEMPTY.parse(ops, data.remove("input")).getOrThrow();
                    var pedestal = holder.value().getIngredients();
                    if (pedestal.size() != data.remove("ingredients").getAsJsonArray().size()) return;
                    var ingredients = new ArrayList<>(pedestal);
                    ingredients.addFirst(altar);
                    for (var ingredient : ingredients) {
                        var stack = MolecularRecipe.representative(ingredient);
                        if (stack.hasCraftingRemainingItem() || !stack.getComponentsPatch().isEmpty()) return;
                        inputs.add(MolecularResources.item(stack));
                    }
                }
                if (data.has("essences")) {
                    for (var essence : data.remove("essences").getAsJsonArray()) {
                        var stack = net.minecraft.world.item.ItemStack.CODEC.parse(ops, essence).getOrThrow();
                        inputs.add(MolecularResources.item(stack));
                    }
                }
            }
            case "draconicevolution" -> fusion(data);
        }
        var ingredients = new ArrayList<TierRecipeCatalog.Input>();
        var outputs = new ArrayList<GenericStack>();
        if (!ServerInstantRecipes.readMaterials(level, data, ingredients, outputs)) return;
        if (outputs.size() != 1) return;
        for (var part : ingredients) {
            // Return one representative for a tag even if several mods supply the material.
            var selected = part.keys().stream().filter(k -> !(k instanceof AEFluidKey f)
                            || f.getFluid().isSource(f.getFluid().defaultFluidState()))
                    .min(Comparator.comparing(AEKey::getId)).orElseThrow();
            inputs.add(new GenericStack(selected, part.count()));
        }
        index.add(holder.id(), outputs.getFirst(), inputs);
    }

    private static void fusion(JsonObject data) {
        data.remove("techLevel");
        var inputs = new JsonArray();
        // The center stack is consumed. An injector's consume=false stack stays in the machine.
        inputs.add(fusionInput(data.remove("catalyst")));
        for (var element : data.remove("ingredients").getAsJsonArray()) {
            var entry = element.getAsJsonObject();
            if (!Set.of("ingredient","consume").containsAll(entry.keySet())) throw new IllegalArgumentException();
            if (!entry.has("consume") || entry.get("consume").getAsBoolean())
                inputs.add(fusionInput(entry.get("ingredient")));
        }
        data.add("ingredients",inputs);
    }

    private static JsonElement fusionInput(JsonElement input) {
        if (!input.isJsonObject()) return input;
        var stack = input.getAsJsonObject();
        if (stack.has("type") && stack.get("type").getAsString().equals("draconicevolution:stack")) {
            stack.remove("type");
            stack.add("item",stack.remove("items"));
        }
        return stack;
    }

    private MachineMolecularRecipes() {}
}
