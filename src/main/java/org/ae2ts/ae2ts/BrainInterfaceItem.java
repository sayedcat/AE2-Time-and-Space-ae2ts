package org.ae2ts.ae2ts;

import java.util.List;
import appeng.api.features.IGridLinkableHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public class BrainInterfaceItem extends Item {
    public BrainInterfaceItem(Properties properties) { super(properties); }

    public static GlobalPos connection(ItemStack stack) {
        CompoundTag data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!data.contains("BrainDimension") || !data.contains("BrainPosition")) return null;
        ResourceLocation dimension = ResourceLocation.tryParse(data.getString("BrainDimension"));
        return dimension == null ? null : GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension),
                net.minecraft.core.BlockPos.of(data.getLong("BrainPosition")));
    }

    public static class LinkHandler implements IGridLinkableHandler {
        @Override public boolean canLink(ItemStack stack) { return stack.is(Ae2ts.BRAIN_INTERFACE.get()); }
        @Override public void link(ItemStack stack, GlobalPos pos) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                tag.putString("BrainDimension", pos.dimension().location().toString());
                tag.putLong("BrainPosition", pos.pos().asLong());
            });
        }
        @Override public void unlink(ItemStack stack) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                tag.remove("BrainDimension"); tag.remove("BrainPosition");
            });
        }
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        boolean linked = connection(stack) != null;
        lines.add(Component.translatable("tooltip.ae2ts.brain_interface." + (linked ? "connected" : "disconnected"))
                .withStyle(linked ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (connection(stack) == null) {
            if (!level.isClientSide()) player.displayClientMessage(Component.translatable("tooltip.ae2ts.brain_interface.disconnected"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (BrainInterfaceManager.hasImplant(player)) {
            if (!level.isClientSide()) player.displayClientMessage(Component.translatable("message.ae2ts.brain_interface.already_used"), true);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return 40; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }
    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) BrainInterfaceManager.install(player, stack);
        return stack;
    }
    @Override public boolean isFoil(ItemStack stack) { return connection(stack) != null; }
}
