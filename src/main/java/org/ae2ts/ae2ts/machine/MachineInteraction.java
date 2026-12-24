package org.ae2ts.ae2ts.machine;

import java.util.Map;
import appeng.api.ids.AEComponents;
import appeng.api.implementations.items.IMemoryCard;
import appeng.api.implementations.items.MemoryCardMessages;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;

@EventBusSubscriber(modid="ae2ts")
public final class MachineInteraction {
    private static final String AUTO="ae2ts.machine.auto_output",MASK="ae2ts.machine.output_mask";
    private static final Component SOURCE=Component.translatable("gui.ae2ts.machine_output_settings");
    private record Access(ItemStackHandler inventory,int first,boolean auto,int mask,Runnable toggle,java.util.function.IntConsumer side){}
    private static Access access(BlockEntity be){
        if(be instanceof org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity m)return new Access(m.inventory(),2,m.autoOutput(),m.outputMask(),m::toggleAutoOutput,m::toggleOutputSide);
        if(be instanceof org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity m)return new Access(m.inventory(),2,m.autoOutput(),m.outputMask(),m::toggleAutoOutput,m::toggleOutputSide);
        if(be instanceof org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity m)return new Access(m.inventory(),10,m.autoOutput(),m.outputMask(),m::toggleAutoOutput,m::toggleOutputSide);
        return null;
    }
    @SubscribeEvent public static void interact(PlayerInteractEvent.RightClickBlock event){
        if(event.getUseItem()==TriState.FALSE||event.getUseBlock()==TriState.FALSE)return;
        var result=use(event.getEntity(),event.getItemStack(),event.getPos(),event.getFace());
        if(result!=InteractionResult.PASS){event.setCanceled(true);event.setCancellationResult(result);}
    }
    public static InteractionResult use(Player player,ItemStack stack,BlockPos pos,net.minecraft.core.Direction face){
        if(player==null||face==null)return InteractionResult.PASS;
        var level=player.level();var be=level.getBlockEntity(pos);var machine=access(be);
        if(machine==null)return InteractionResult.PASS;
        boolean memory=stack.getItem() instanceof IMemoryCard;
        boolean upgrade=stack.is(appeng.core.definitions.AEItems.SPEED_CARD.asItem())||HyperspacetimeCard.card(stack);
        if(!memory&&(!upgrade||!player.isShiftKeyDown()))return InteractionResult.PASS;
        if(!player.mayBuild()||!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,face,stack))return InteractionResult.FAIL;
        if(level.isClientSide)return InteractionResult.SUCCESS;
        if(memory){
            var card=(IMemoryCard)stack.getItem();
            if(player.isShiftKeyDown()){
                appeng.items.tools.MemoryCardItem.clearCard(stack);
                stack.set(AEComponents.EXPORTED_SETTINGS_SOURCE,SOURCE);
                stack.set(AEComponents.EXPORTED_SETTINGS,Map.of(AUTO,Boolean.toString(machine.auto()),MASK,Integer.toString(machine.mask())));
                card.notifyUser(player,MemoryCardMessages.SETTINGS_SAVED);
            }else{
                var settings=stack.get(AEComponents.EXPORTED_SETTINGS);
                if(!SOURCE.equals(stack.get(AEComponents.EXPORTED_SETTINGS_SOURCE))||settings==null||!settings.containsKey(AUTO)||!settings.containsKey(MASK)){
                    card.notifyUser(player,MemoryCardMessages.INVALID_MACHINE);return InteractionResult.FAIL;
                }
                int mask;String auto=settings.get(AUTO);
                try{mask=Integer.parseInt(settings.get(MASK));}catch(NumberFormatException bad){card.notifyUser(player,MemoryCardMessages.INVALID_MACHINE);return InteractionResult.FAIL;}
                if(mask<0||mask>63||!("true".equals(auto)||"false".equals(auto))){card.notifyUser(player,MemoryCardMessages.INVALID_MACHINE);return InteractionResult.FAIL;}
                if(machine.auto()!=Boolean.parseBoolean(auto))machine.toggle().run();
                for(int side=0;side<6;side++)if(((machine.mask()^mask)&(1<<side))!=0)machine.side().accept(side);
                card.notifyUser(player,MemoryCardMessages.SETTINGS_LOADED);
            }
            return InteractionResult.CONSUME;
        }
        // Insert one real card; inventory validation enforces four slots and one hyper card.
        for(int slot=machine.first();slot<machine.first()+4;slot++){
            var remainder=machine.inventory().insertItem(slot,stack.copyWithCount(1),false);
            if(remainder.isEmpty()){stack.shrink(1);be.setChanged();return InteractionResult.CONSUME;}
        }
        player.displayClientMessage(appeng.core.localization.PlayerMessages.MaxUpgradesInstalled.text(),true);
        return InteractionResult.FAIL;
    }
    private MachineInteraction(){}
}
