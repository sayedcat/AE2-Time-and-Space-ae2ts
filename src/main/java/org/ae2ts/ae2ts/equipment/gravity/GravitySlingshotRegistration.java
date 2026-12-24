package org.ae2ts.ae2ts.equipment.gravity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import appeng.items.tools.powered.powersink.PoweredItemCapabilities;
import org.ae2ts.ae2ts.Ae2ts;

public final class GravitySlingshotRegistration {
    public static final DeferredItem<GravitySlingshotItem> ITEM = Ae2ts.ITEMS.register("gravity_slingshot",
            () -> new GravitySlingshotItem(new Item.Properties().stacksTo(1)));
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Ae2ts.MOD_ID);
    public static final DeferredHolder<EntityType<?>,EntityType<GravityBlackHole>> BLACK_HOLE = ENTITIES.register("gravity_black_hole",
            () -> EntityType.Builder.<GravityBlackHole>of(GravityBlackHole::new, MobCategory.MISC).sized(.25F,.25F)
                    .fireImmune().clientTrackingRange(12).updateInterval(1).build("ae2ts:gravity_black_hole"));
    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        bus.addListener((RegisterCapabilitiesEvent event) -> event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, context) -> new PoweredItemCapabilities(stack, ITEM.get()), ITEM.get()));
    }
    private GravitySlingshotRegistration() {}
}
