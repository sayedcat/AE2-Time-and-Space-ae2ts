package org.ae2ts.ae2ts.block;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import Item.ModItem;

/** Handles sneaking at the item level because sneaking bypasses normal block use. */
public final class StructureSchedulerItem extends Item {
    public StructureSchedulerItem(Properties properties) { super(properties); }
    @Override public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(net.minecraft.world.level.Level level,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand){
        if(level.isClientSide&&!player.isShiftKeyDown())org.ae2ts.ae2ts.block.client.SchedulerScreen.open(hand);
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide);
    }
    public static net.minecraft.core.GlobalPos connection(net.minecraft.world.item.ItemStack stack){
        var tag=stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        var dimension=net.minecraft.resources.ResourceLocation.tryParse(tag.getString("SchedulerDimension"));
        return dimension==null||!tag.contains("SchedulerPosition")?null:net.minecraft.core.GlobalPos.of(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,dimension),net.minecraft.core.BlockPos.of(tag.getLong("SchedulerPosition")));
    }
    public static final class LinkHandler implements appeng.api.features.IGridLinkableHandler {
        @Override public boolean canLink(net.minecraft.world.item.ItemStack stack){return stack.is(ModItem.STRUCTURE_SCHEDULER.get());}
        @Override public void link(net.minecraft.world.item.ItemStack stack,net.minecraft.core.GlobalPos pos){net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,stack,t->{t.putString("SchedulerDimension",pos.dimension().location().toString());t.putLong("SchedulerPosition",pos.pos().asLong());});}
        @Override public void unlink(net.minecraft.world.item.ItemStack stack){net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,stack,t->{t.remove("SchedulerDimension");t.remove("SchedulerPosition");});}
    }
    @Override public void appendHoverText(net.minecraft.world.item.ItemStack stack,TooltipContext context,java.util.List<net.minecraft.network.chat.Component> lines,net.minecraft.world.item.TooltipFlag flag){
        lines.add(net.minecraft.network.chat.Component.translatable("tooltip.ae2ts.scheduler."+(connection(stack)==null?"unlinked":"linked")).withStyle(connection(stack)==null?net.minecraft.ChatFormatting.GRAY:net.minecraft.ChatFormatting.AQUA));
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        var player=context.getPlayer();var level=context.getLevel();
        if(player==null)return InteractionResult.PASS;
        if(!player.isShiftKeyDown()){
            if(level.isClientSide)org.ae2ts.ae2ts.block.client.SchedulerScreen.open(context.getHand());
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if(player instanceof ServerPlayer server&&SchedulerSelection.selected(context.getItemInHand())){
            var origin=level.getBlockState(context.getClickedPos()).canBeReplaced()?context.getClickedPos():context.getClickedPos().relative(context.getClickedFace());
            SchedulerCatalog.build(server,SchedulerSelection.entry(context.getItemInHand()),SchedulerSelection.facing(context.getItemInHand()),origin);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
