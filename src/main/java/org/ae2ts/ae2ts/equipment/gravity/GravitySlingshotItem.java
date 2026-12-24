package org.ae2ts.ae2ts.equipment.gravity;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.storage.StorageCells;
import appeng.core.definitions.AEItems;
import appeng.items.tools.powered.MatterCannonItem;
import appeng.util.LookDirection;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import java.util.List;

public final class GravitySlingshotItem extends MatterCannonItem {
    public static final int ENERGY_PER_SHOT = 1600;
    public GravitySlingshotItem(Properties properties) { super(properties); }
    public static AEItemKey ammo() { return AEItemKey.of(AEItems.SINGULARITY.get()); }
    @Override public boolean isBlackListed(ItemStack cell, AEKey key) { return !ammo().equals(key); }
    public boolean canFire(ItemStack stack) {
        var storage=StorageCells.getCellInventory(stack,null);
        return getAECurrentPower(stack)>=ENERGY_PER_SHOT && storage!=null
                && storage.extract(ammo(),1,Actionable.SIMULATE,IActionSource.empty())==1;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack=player.getItemInHand(hand);
        if (!canFire(stack)) {
            if (!level.isClientSide()) player.displayClientMessage(Component.translatable("message.ae2ts.gravity_slingshot.need_ammo_energy"),true);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
    @Override public int getUseDuration(ItemStack stack,LivingEntity entity) { return 72000; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }
    @Override public void releaseUsing(ItemStack stack,Level level,LivingEntity entity,int timeLeft) {
        if (entity instanceof ServerPlayer player) fireCharged(player,stack,getUseDuration(stack,entity)-timeLeft);
    }
    /** Do not inherit Matter Cannon's instant-fire/dispenser path and its unrelated ammo effects. */
    @Override public boolean fireCannon(Level level,ItemStack stack,Player player,LookDirection direction) { return false; }

    public boolean fireCharged(ServerPlayer player,ItemStack stack,int drawTicks) {
        float power=BowItem.getPowerForTime(Math.max(0,drawTicks));
        if (power<.1F || !player.isAlive() || player.isSpectator() || !canFire(stack)
                || player.getCooldowns().isOnCooldown(this)) return false;
        ServerLevel level=player.serverLevel();
        var hole=GravitySlingshotRegistration.BLACK_HOLE.get().create(level);
        if (hole==null) return false;
        hole.setOwner(player);
        hole.setPos(player.getEyePosition().add(player.getLookAngle().scale(.45)));
        hole.setDeltaMovement(player.getLookAngle().scale(3+5*power));
        // No inventory/energy mutations until entity creation succeeds. All checks and debit run on one server tick.
        if (!level.addFreshEntity(hole)) return false;
        var inv=StorageCells.getCellInventory(stack,null);
        if (inv==null || inv.extract(ammo(),1,Actionable.MODULATE,IActionSource.empty())!=1) {
            hole.discard();return false;
        }
        extractAEPower(stack,ENERGY_PER_SHOT,Actionable.MODULATE);
        player.getCooldowns().addCooldown(this,4);
        player.awardStat(Stats.ITEM_USED.get(this));
        level.playSound(null,player.blockPosition(),SoundEvents.ARROW_SHOOT,SoundSource.PLAYERS,.8F,.65F);
        return true;
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flags) {
        super.appendHoverText(stack,context,lines,flags);
        lines.add(Component.translatable("tooltip.ae2ts.gravity_slingshot.draw").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
