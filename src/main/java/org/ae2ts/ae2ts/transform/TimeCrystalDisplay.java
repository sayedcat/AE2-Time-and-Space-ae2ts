package org.ae2ts.ae2ts.transform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** Invisible frame: displays only a single item and never creates or drops a physical frame. */
public class TimeCrystalDisplay extends ItemFrame {
    private int elapsed;
    private boolean converted;
    private ResourceLocation recipeId;

    public TimeCrystalDisplay(EntityType<? extends ItemFrame> type, Level level) { super(type, level); }
    public TimeCrystalDisplay(Level level, BlockPos support, Direction face, ItemStack crystal) {
        super(TimeTransformRegistration.DISPLAY.get(), level, support.relative(face), face);
        setInvisible(true);
        setItem(crystal.copyWithCount(1), false);
    }
    public int elapsedTicks() { return elapsed; }
    public boolean isConverted() { return converted; }

    @Override public boolean survives() {
        if (pos == null) return false;
        BlockPos support = pos.relative(direction.getOpposite());
        return TimeTransformPlacement.isAllowedSupport(level(), support, direction) && super.survives();
    }
    @Override public void tick() {
        super.tick();
        if (level().isClientSide() || isRemoved()) return;
        if (getItem().isEmpty()) { discard(); return; }
        if (!survives()) { dropItem(null); discard(); return; }
        if (converted) return;
        var match = level().getRecipeManager().getRecipeFor(TimeTransformRegistration.TYPE.get(), new SingleRecipeInput(getItem()), level());
        if (match.isEmpty()) { elapsed = 0; recipeId = null; return; }
        RecipeHolder<TimeTransformRecipe> holder = match.get();
        if (!holder.id().equals(recipeId)) { elapsed = 0; recipeId = holder.id(); }
        if (++elapsed >= holder.value().ticks()) {
            ItemStack output = holder.value().assemble(new SingleRecipeInput(getItem()), registryAccess());
            // Each supported recipe is one crystal -> one crystal, so a frame cannot truncate an output stack.
            if (output.getCount() != 1) return;
            setItem(output, false);
            converted = true;
            if (level() instanceof ServerLevel serverLevel) serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                    getX(), getY(), getZ(), 8, 0.12, 0.12, 0.12, 0.01);
        }
    }
    @Override public InteractionResult interact(Player player, InteractionHand hand) {
        if (isRemoved() || getItem().isEmpty()) return InteractionResult.PASS;
        if (!level().mayInteract(player, getPos()) || !player.mayBuild()) return InteractionResult.FAIL;
        if (!level().isClientSide()) {
            ItemStack returned = getItem().copy();
            // A display holds exactly one item: a failed insert leaves both item and display intact.
            var inventory = player.getInventory();
            if ((inventory.getFreeSlot() < 0 && inventory.getSlotWithRemainingSpace(returned) < 0) || !inventory.add(returned)) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.ae2ts.transform.inventory_full"), true);
                return InteractionResult.FAIL;
            }
            setItem(ItemStack.EMPTY, false);
            discard(); // Repeated clicks cannot retrieve the same crystal twice.
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }
    @Override public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) return false;
        if (!level().isClientSide() && !isRemoved()) { dropItem(source.getEntity()); discard(); }
        return true;
    }
    @Override public void dropItem(Entity breaker) {
        if (!level().isClientSide() && !getItem().isEmpty()) {
            ItemStack returned = getItem().copy();
            setItem(ItemStack.EMPTY, false);
            spawnAtLocation(returned);
        }
    }
    @Override protected ItemStack getFrameItemStack() { return ItemStack.EMPTY; }
    @Override public ItemStack getPickResult() { return getItem().copy(); }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("TimeElapsed", elapsed);
        tag.putBoolean("TimeConverted", converted);
        if (recipeId != null) tag.putString("TimeRecipe", recipeId.toString());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        elapsed = Math.max(0, tag.getInt("TimeElapsed"));
        converted = tag.getBoolean("TimeConverted");
        recipeId = ResourceLocation.tryParse(tag.getString("TimeRecipe"));
        setInvisible(true);
    }
}
