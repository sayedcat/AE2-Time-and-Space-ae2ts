package org.ae2ts.ae2ts.compat.faa;

import Item.ModItem;
import appeng.api.AECapabilities;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;

@EventBusSubscriber(modid="ae2ts")
public final class TimeForgeRegistration {
    private static final net.neoforged.neoforge.registries.DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS=
            net.neoforged.neoforge.registries.DeferredRegister.create(net.minecraft.core.registries.Registries.MENU,"ae2ts");
    public static final java.util.function.Supplier<net.minecraft.world.inventory.MenuType<TimeForgePatternMenu>> MENU=MENUS.register("time_forge_patterns",()->appeng.menu.implementations.MenuTypeBuilder
            .create(TimeForgePatternMenu::new,TimeForgeHost.class)
            .withMenuTitle(h->net.minecraft.network.chat.Component.translatable("gui.ae2ts.time_forge.patterns"))
            .buildUnregistered(ResourceLocation.parse("ae2ts:time_forge_patterns")));
    public static void register(IEventBus bus){MENUS.register(bus);bus.addListener(TimeForgeRegistration::capabilities);}
    @SuppressWarnings({"unchecked","rawtypes"}) private static void capabilities(RegisterCapabilitiesEvent event){
        var id=ResourceLocation.parse("forbidden_arcanus:hephaestus_forge");if(!BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(id))return;
        var type=(BlockEntityType)BuiltInRegistries.BLOCK_ENTITY_TYPE.get(id);
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,type,(be,side)->be instanceof TimeForgeHost h&&h.ae2ts$timeForge().installed()?h:null);
        event.registerBlockEntity(AECapabilities.GENERIC_INTERNAL_INV,type,(be,side)->be instanceof TimeForgeHost h&&h.ae2ts$timeForge().installed()?h.getLogic().getReturnInv():null);
    }
    @SubscribeEvent public static void interact(PlayerInteractEvent.RightClickBlock event){
        var level=event.getLevel();if(!(level.getBlockEntity(event.getPos()) instanceof TimeForgeHost host))return;
        var state=host.ae2ts$timeForge();var player=event.getEntity();var stack=event.getItemStack();
        boolean scissors=stack.is(ModItem.MOLECULAR_SCISSORS.get())&&player.isShiftKeyDown();
        boolean insert=state.infiltrated&&!state.installed()&&(stack.is(ConjugatePatternProviderRegistration.ITEM.get())||stack.is(ConjugatePatternProviderRegistration.EXTENDED_ITEM.get()));
        if(!scissors&&!insert)return;
        event.setCanceled(true);event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if(level.isClientSide||!player.mayBuild()||!level.mayInteract(player,event.getPos()))return;
        if(scissors){state.infiltrated=true;state.changed();}else state.install(stack,player);
    }
}
