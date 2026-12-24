package org.ae2ts.ae2ts.equipment.parity;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class ParityPocketWatchItem extends Item {
    public ParityPocketWatchItem(Properties properties){super(properties);}
    @Override public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context){
        var player=context.getPlayer();
        if(player==null)return net.minecraft.world.InteractionResult.PASS;
        if(!player.isShiftKeyDown()){use(context.getLevel(),player,context.getHand());return net.minecraft.world.InteractionResult.sidedSuccess(context.getLevel().isClientSide());}
        if(player instanceof net.minecraft.server.level.ServerPlayer server){
            if(!server.mayUseItemAt(context.getClickedPos(),context.getClickedFace(),context.getItemInHand())||!server.mayInteract(server.serverLevel(),context.getClickedPos()))return net.minecraft.world.InteractionResult.FAIL;
            var text=ParityWatchAreas.get(server.serverLevel()).select(server,context.getItemInHand(),context.getClickedPos());
            ParityWatchState.get(server.serverLevel()).touch();
            server.displayClientMessage(net.minecraft.network.chat.Component.literal(text),true);ParityWatchNetwork.send(server);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        if(level.isClientSide())ParityPocketWatchScreen.open();
        else if(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer){ParityWatchState.get(serverPlayer.serverLevel()).activate(serverPlayer.serverLevel());ParityWatchNetwork.send(serverPlayer);}
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide());
    }
}
