package org.ae2ts.ae2ts.compat.magic;

import Item.ModItem;
import appeng.api.AECapabilities;
import appeng.menu.MenuOpener;
import appeng.menu.implementations.MenuTypeBuilder;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;

@EventBusSubscriber(modid="ae2ts")
public final class TimeMagicRegistration {
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,"ae2ts");
    public static final DeferredHolder<MenuType<?>,MenuType<TimeMagicMenu>> MENU=MENUS.register("time_magic",()->MenuTypeBuilder
            .create(TimeMagicMenu::new,TimeMagicHost.class).withMenuTitle(h->net.minecraft.network.chat.Component.translatable(h.ae2ts$name(true)))
            .buildUnregistered(ResourceLocation.parse("ae2ts:time_magic")));
    public static void register(IEventBus bus){MENUS.register(bus);bus.addListener(TimeMagicRegistration::capabilities);}
    @SuppressWarnings({"unchecked","rawtypes"})
    private static void capabilities(RegisterCapabilitiesEvent event){
        for(var path:java.util.List.of("ars_nouveau:enchanting_apparatus","malum:spirit_altar","occultism:golden_sacrificial_bowl","naturesaura:nature_altar","roots:grove_crafter","roots:pyre","powah:energizing_orb")){
            var id=ResourceLocation.parse(path);
            if(!BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(id))continue;
            var type=(BlockEntityType)BuiltInRegistries.BLOCK_ENTITY_TYPE.get(id);
            event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,type,(be,side)->be instanceof TimeMagicHost h&&h.ae2ts$timeMagic().installed()?h:null);
            event.registerBlockEntity(AECapabilities.GENERIC_INTERNAL_INV,type,(be,side)->be instanceof TimeMagicHost h&&h.ae2ts$timeMagic().installed()?h.getLogic().getReturnInv():null);
        }
    }
    @SubscribeEvent public static void interact(PlayerInteractEvent.RightClickBlock event){
        var level=event.getLevel();if(!(level.getBlockEntity(event.getPos()) instanceof TimeMagicHost host))return;
        var state=host.ae2ts$timeMagic();var player=event.getEntity();var stack=event.getItemStack();
        boolean scissors=stack.is(ModItem.MOLECULAR_SCISSORS.get())&&player.isShiftKeyDown();
        boolean insert=state.infiltrated&&!state.installed()&&(stack.is(ConjugatePatternProviderRegistration.ITEM.get())||stack.is(ConjugatePatternProviderRegistration.EXTENDED_ITEM.get()));
        boolean open=state.installed()&&!player.isShiftKeyDown();
        if(!scissors&&!insert&&!open)return;
        event.setCanceled(true);event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if(level.isClientSide||!player.mayBuild()||!level.mayInteract(player,event.getPos()))return;
        if(scissors){state.infiltrated=true;state.changed();}
        else if(insert)state.install(stack,player);
        else if(open)host.openMenu(player,MenuLocators.forBlockEntity(host.getBlockEntity()));
    }
}
