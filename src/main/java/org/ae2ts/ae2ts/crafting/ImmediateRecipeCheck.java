package org.ae2ts.ae2ts.crafting;

import java.util.ArrayList;
import java.util.List;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern;
import appeng.recipes.handlers.InscriberRecipe;
import appeng.recipes.handlers.InscriberProcessType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;

final class ImmediateRecipeCheck {
    private ImmediateRecipeCheck() {}
    private record Requirement(java.util.function.Predicate<AEKey> test, long count) {
        Requirement(Ingredient ingredient, long count) {
            this(key -> key instanceof AEItemKey item && ingredient.test(item.toStack()), count);
        }
    }

    static boolean matches(ImmediateMachine machine, IPatternDetails pattern, Level level) {
        if (machine.recipeKind.equals("minecraft:crafting"))
            return pattern instanceof IMolecularAssemblerSupportedPattern;
        // Follow the same inscriber directory the live machine uses, including addon extensions.
        var recipes=machine.recipeKind.equals("ae2:inscriber")
                ?appeng.blockentity.misc.InscriberRecipes.getRecipes(level):level.getRecipeManager().getRecipes();
        for (var holder : recipes) {
            var recipe = holder.value();
            String serializer = net.minecraft.core.registries.BuiltInRegistries.RECIPE_SERIALIZER
                    .getKey(recipe.getSerializer()).toString();
            boolean batch=recipe instanceof org.ae2ts.ae2ts.machine.BatchRecipe;
            if(batch){
                var counted=(org.ae2ts.ae2ts.machine.BatchRecipe)recipe;
                String expected=machine.block instanceof org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity?"injector":machine.block instanceof org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity?"engraver":"";
                if(!counted.machine().equals(expected)||counted.time()!=0)continue;
            }else if (!serializer.equals(machine.recipeKind)) continue;
            var result = recipe.getResultItem(level.registryAccess());
            if (result.isEmpty() || pattern.getOutputs().size() != 1) continue;
            var output = pattern.getPrimaryOutput();
            if (!AEItemKey.of(result).equals(output.what()) || output.amount() % result.getCount() != 0) continue;
            long scale = output.amount() / result.getCount();
            if (scale < 1) continue;

            var requirements = new ArrayList<Requirement>();
            if(batch){
                for(var in:((org.ae2ts.ae2ts.machine.BatchRecipe)recipe).inputs())requirements.add(new Requirement(
                        key->key instanceof AEItemKey item&&org.ae2ts.ae2ts.machine.BatchWork.inputMatches(in,item.toStack()),in.count()));
            }else if (recipe instanceof InscriberRecipe inscriber) {
                if (!addPressRequirements(machine, inscriber, requirements)) continue;
            } else {
                JsonObject json;
                try {
                    var encoded = Recipe.CODEC.encodeStart(level.registryAccess().createSerializationContext(JsonOps.INSTANCE), recipe);
                    if (encoded.result().isEmpty()) continue;
                    json = encoded.result().get().getAsJsonObject();
                } catch (RuntimeException unsupported) { continue; }
                if (!readRequirements(json, requirements)) continue;
            }
            if (inputsMatch(pattern, requirements, scale)) return true;
        }
        return false;
    }

    private static boolean addPressRequirements(ImmediateMachine machine, InscriberRecipe recipe, List<Requirement> out) {
        out.add(new Requirement(recipe.getMiddleInput(), 1));
        if (recipe.getProcessType() == InscriberProcessType.PRESS) {
            if (!recipe.getTopOptional().isEmpty()) out.add(new Requirement(recipe.getTopOptional(), 1));
            if (!recipe.getBottomOptional().isEmpty()) out.add(new Requirement(recipe.getBottomOptional(), 1));
            return true;
        }
        // A non-consuming press must actually be installed in the target chamber.
        var inv = (appeng.api.inventories.InternalInventory) MachineReflection.call(machine.chamber, "getInternalInventory");
        return (recipe.getTopOptional().test(inv.getStackInSlot(0)) && recipe.getBottomOptional().test(inv.getStackInSlot(1)))
                || (recipe.getTopOptional().test(inv.getStackInSlot(1)) && recipe.getBottomOptional().test(inv.getStackInSlot(0)));
    }

    private static boolean readRequirements(JsonObject json, List<Requirement> out) {
        // Fluids explicitly encoded in the pattern are consumed from the selected CPU like items.
        for (String field : List.of("input_fluid", "fluid_input", "fluidInput")) {
            if (json.has(field) && json.get(field).isJsonObject()) {
                var fluid = json.getAsJsonObject(field);
                if (!fluid.entrySet().isEmpty()) {
                    long amount = fluid.has("amount") ? fluid.get("amount").getAsLong() : 0;
                    if (amount > 0) {
                        var ingredient = FluidIngredient.CODEC.parse(JsonOps.INSTANCE,
                                fluid.has("ingredient") ? fluid.get("ingredient") : fluid).getOrThrow();
                        out.add(new Requirement(key -> key instanceof AEFluidKey value && ingredient.test(value.toStack(1)), amount));
                    }
                }
            }
        }
        String type = json.get("type").getAsString();
        switch (type) {
            case "ae2:charger", "ae2ts:time_injection", "ae2ts:time_engraving" -> out.add(new Requirement(parse(json.get("ingredient")), 1));
            case "extendedae:circuit_cutter" -> add(json.get("input"), out);
            case "extendedae:crystal_assembler", "advanced_ae:reaction" -> {
                for (var input : json.getAsJsonArray("input_items")) add(input, out);
            }
            case "ae2cs:crystal_aggregator_recipe_serializer" -> {
                for (String field : List.of("input_a", "input_b", "input_c")) {
                    if (json.has(field)) add(json.get(field), out);
                }
            }
            case "ae2lt:overload_processing" -> {
                // Lightning is the machine's power supply, like AE/FE; encoded recipe materials are accounted here.
                for (var input : json.getAsJsonArray("inputs")) add(input, out);
                if (json.has("results") && json.getAsJsonArray("results").size() != 1) return false;
            }
            default -> { return false; }
        }
        return !out.isEmpty();
    }

    private static void add(JsonElement encoded, List<Requirement> out) {
        var object = encoded.getAsJsonObject();
        long count = object.has("count") ? object.get("count").getAsLong() : object.has("amount") ? object.get("amount").getAsLong() : 1;
        if (count > 0) {
            var ingredient = object.has("ingredient") ? object.get("ingredient") : object.deepCopy();
            if (ingredient.isJsonObject()) {
                ingredient = ingredient.deepCopy();
                ingredient.getAsJsonObject().remove("count");
                ingredient.getAsJsonObject().remove("amount");
            }
            out.add(new Requirement(parse(ingredient), count));
        }
    }

    private static Ingredient parse(JsonElement encoded) {
        return Ingredient.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
    }

    private static boolean inputsMatch(IPatternDetails pattern, List<Requirement> requirements, long scale) {
        var actual = new KeyCounter();
        for (var input : pattern.getInputs()) {
            GenericStack value = input.getPossibleInputs()[0];
            actual.add(value.what(), Math.multiplyExact(value.amount(), input.getMultiplier()));
            if (input.getRemainingKey(value.what()) != null) return false;
        }
        for (var requirement : requirements) {
            long needed = Math.multiplyExact(requirement.count, scale);
            for (var entry : actual) {
                if (requirement.test.test(entry.getKey())) {
                    long taken = Math.min(needed, entry.getLongValue());
                    needed -= taken;
                    entry.setValue(entry.getLongValue() - taken);
                }
            }
            if (needed != 0) return false;
        }
        actual.removeZeros();
        return actual.isEmpty();
    }
}
