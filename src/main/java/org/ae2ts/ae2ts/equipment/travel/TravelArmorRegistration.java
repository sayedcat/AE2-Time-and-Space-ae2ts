package org.ae2ts.ae2ts.equipment.travel;

import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.ae2ts.ae2ts.Ae2ts;

public final class TravelArmorRegistration {
    private static final DeferredRegister<ArmorMaterial> MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, Ae2ts.MOD_ID);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MATERIAL =
            MATERIALS.register("hyperspacetime_travel", () -> new ArmorMaterial(
                    Map.of(), 0, SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.EMPTY,
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(
                            Ae2ts.MOD_ID, "hyperspacetime_travel"))), 0.0F, 0.0F));
    public static final DeferredItem<ArmorItem> CHESTPLATE = Ae2ts.ITEMS.register(
            "hyperspacetime_travel_chestplate", () -> new ArmorItem(MATERIAL, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().stacksTo(1).attributes(ItemAttributeModifiers.EMPTY)));

    public static void register(IEventBus bus) {
        MATERIALS.register(bus);
    }

    private TravelArmorRegistration() {}
}
