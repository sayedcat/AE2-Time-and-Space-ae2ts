package org.ae2ts.ae2ts.block;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid = Ae2ts.MOD_ID)
public final class PhotosensitivePortInteraction {
    public static boolean isWrench(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getTags().anyMatch(tag -> {
            String path = tag.location().getPath();
            return path.equals("tools/wrench") || path.equals("tools/wrenches") || path.equals("wrenches") || path.equals("wrench");
        })) return true;
        // Some older mod tools (including AE's quartz wrenches) lack common tags.
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return path.equals("wrench") || path.endsWith("_wrench") || path.equals("spanner") || path.endsWith("_spanner");
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.RightClickBlock event) {
        var player = event.getEntity();
        if (!player.isShiftKeyDown() || !isWrench(event.getItemStack())) return;
        var level = event.getLevel();
        var state = level.getBlockState(event.getPos());
        if (!state.is(Ae2ts.PHOTOSENSITIVE_PORT.get())) return;
        // Consume before sneak-bypass lets individual wrench items rotate/dismantle the port.
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide || !SpatialAccess.mayEdit(player, event.getPos())) return;
        var mode = state.getValue(PhotosensitivePortBlock.MODE).next();
        if (level.setBlock(event.getPos(), state.setValue(PhotosensitivePortBlock.MODE, mode), 3)) {
            player.displayClientMessage(Component.translatable("message.ae2ts.photosensitive_port.mode",
                    Component.translatable("mode.ae2ts.photosensitive_port." + mode.getSerializedName())), true);
        }
    }
    private PhotosensitivePortInteraction() {}
}
