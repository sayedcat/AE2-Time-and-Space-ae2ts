package org.ae2ts.ae2ts.transform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid = Ae2ts.MOD_ID)
public final class TimeTransformPlacement {
    public static final TagKey<Block> FORBIDDEN = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "time_transform_forbidden"));
    private TimeTransformPlacement() {}
    public static boolean isAllowedSupport(Level level, BlockPos pos, Direction face) {
        var state = level.getBlockState(pos);
        return !state.isAir() && !state.hasBlockEntity() && state.getMenuProvider(level, pos) == null
                && !state.is(FORBIDDEN) && state.isSolid();
    }
    public static boolean place(Player player, ItemStack stack, BlockHitResult hit) {
        Level level = player.level();
        BlockPos support = hit.getBlockPos();
        Direction face = hit.getDirection();
        BlockPos target = support.relative(face);
        if (!player.isShiftKeyDown() || !player.mayBuild() || !level.mayInteract(player, support)
                || !player.mayUseItemAt(target, face, stack) || !level.isInWorldBounds(target)
                || !level.getWorldBorder().isWithinBounds(target) || !isAllowedSupport(level, support, face)) return false;
        if (level.getRecipeManager().getRecipeFor(TimeTransformRegistration.TYPE.get(), new SingleRecipeInput(stack), level).isEmpty()) return false;
        TimeCrystalDisplay display = new TimeCrystalDisplay(level, support, face, stack);
        if (!display.survives()) return false;
        if (!level.isClientSide()) {
            if (!level.addFreshEntity(display)) return false;
            stack.shrink(1); // One click = one crystal, also in creative mode to prevent take-back duplication.
            display.playPlacementSound();
        }
        return true;
    }
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getUseBlock() == TriState.FALSE || event.getUseItem() == TriState.FALSE) return;
        if (place(event.getEntity(), event.getItemStack(), event.getHitVec())) {
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        }
    }
}
