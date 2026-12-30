package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import org.ae2ts.ae2ts.block.ConveyorTransport;
import org.ae2ts.ae2ts.entity.LargeDrop;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ItemEntity.class)
public abstract class LargeDropMixin implements LargeDrop {
    @Unique private static final EntityDataAccessor<Long> AE2TS_COUNT =
            SynchedEntityData.defineId(ItemEntity.class, EntityDataSerializers.LONG);
    @Shadow private int age;
    @Shadow private int pickupDelay;
    @Shadow private UUID target;
    @Unique private long ae2ts$reserve;
    @Unique private ItemStack ae2ts$template = ItemStack.EMPTY;
    @Unique private boolean ae2ts$internal;
    @Unique private boolean ae2ts$pickupPre;
    @Unique private boolean ae2ts$fanActive;
    @Unique private ItemEntity ae2ts$self() { return (ItemEntity)(Object)this; }

    @Inject(method="defineSynchedData", at=@At("TAIL"))
    private void ae2ts$define(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(AE2TS_COUNT, 0L);
    }

    @Override public int ae2ts$pickupDelay() { return pickupDelay; }

    @Override public void ae2ts$fanProcessingTick() {
        if (ae2ts$reserve > 0 && ae2ts$count() > VANILLA_LIMIT) ae2ts$fanActive = true;
    }

    @Override public boolean ae2ts$hasReserve() {
        return ae2ts$self().level().isClientSide ? ae2ts$self().getEntityData().get(AE2TS_COUNT) != 0 : ae2ts$reserve > 0;
    }

    @Override public long ae2ts$count() {
        var self = ae2ts$self();
        int visible = self.getItem().getCount();
        if (self.level().isClientSide) {
            long synced = self.getEntityData().get(AE2TS_COUNT);
            return synced == 0 ? visible : synced;
        }
        return ae2ts$reserve + Math.min((long)visible, Long.MAX_VALUE - ae2ts$reserve);
    }

    @Unique private void ae2ts$sync() {
        ae2ts$self().getEntityData().set(AE2TS_COUNT, ae2ts$reserve == 0 ? 0L : ae2ts$count());
        if (ae2ts$reserve == 0) ae2ts$template = ItemStack.EMPTY;
    }

    @Override public void ae2ts$count(long count) {
        ae2ts$setTotal(Math.max(0, count));
        ae2ts$unpack();
    }

    // Only the visible vanilla stack is handed to inventories and in-world recipes.
    @Unique private void ae2ts$setTotal(long total) {
        var self = ae2ts$self();
        var stack = self.getItem().isEmpty() ? ae2ts$template : self.getItem();
        int visible = (int)Math.min(total, Math.max(1, stack.getMaxStackSize()));
        ae2ts$reserve = total - visible;
        if (ae2ts$reserve > 0) ae2ts$template = stack.copyWithCount(1);
        ae2ts$internal = true;
        try {
            self.setItem(visible == 0 ? ItemStack.EMPTY : stack.copyWithCount(visible));
        } finally {
            ae2ts$internal = false;
        }
        ae2ts$sync();
    }

    // A detached copy or a drop being deserialized must never spawn items into the world.
    // The first server tick also retries a previously cancelled entity join.
    @Unique private void ae2ts$unpack() {
        var self = ae2ts$self();
        if (ae2ts$reserve == 0 || ae2ts$count() > VANILLA_LIMIT || !self.isAddedToLevel()
                || self.isRemoved() || self.level().isClientSide || ae2ts$internal) return;
        ae2ts$separateInput();
    }

    @Unique private boolean ae2ts$release(long amount) {
        var self = ae2ts$self();
        ItemEntity rest;
        ae2ts$internal = true;
        try {
            rest = self.copy();
        } finally {
            ae2ts$internal = false;
        }
        rest.setItem(ae2ts$template.copyWithCount((int)Math.min(amount, ae2ts$template.getMaxStackSize())));
        if (amount > rest.getItem().getCount()) ((LargeDrop)rest).ae2ts$count(amount);
        rest.setTarget(target);
        rest.setPickUpDelay(pickupDelay);
        rest.setDeltaMovement(self.getDeltaMovement());
        rest.setNoGravity(self.isNoGravity());
        var owner = self.getOwner();
        if (owner != null) rest.setThrower(owner);
        // Do not copy per-entity processing state (e.g. a finished Create fan timer).
        ae2ts$reserve -= amount;
        boolean accepted = false;
        ae2ts$internal = true;
        try {
            accepted = self.level().addFreshEntity(rest);
        } finally {
            ae2ts$internal = false;
            if (!accepted) ae2ts$reserve += amount;
            ae2ts$sync();
        }
        return accepted;
    }

    @Override public boolean ae2ts$separateInput() {
        if (ae2ts$reserve == 0) return true;
        var self = ae2ts$self();
        if (!self.isAddedToLevel() || !self.isAlive() || ae2ts$internal) return false;
        if (ae2ts$reserve > VANILLA_LIMIT) return ae2ts$release(ae2ts$reserve);
        int limit = Math.max(1, ae2ts$template.getMaxStackSize());
        while (ae2ts$reserve > 0) {
            if (!self.isAlive() || !ae2ts$release(Math.min(limit, ae2ts$reserve))) return false;
        }
        return true;
    }

    @Override public boolean ae2ts$consumedWindow() {
        if (ae2ts$reserve == 0 || (!ae2ts$pickupPre && !ae2ts$self().getItem().isEmpty())) return false;
        ae2ts$count(ae2ts$reserve);
        return true;
    }

    @Unique private void ae2ts$refresh() {
        var self = ae2ts$self();
        if (ae2ts$reserve == 0 || self.isRemoved() || ae2ts$internal) return;
        if (!self.getItem().isEmpty() && !ItemStack.isSameItemSameComponents(ae2ts$template, self.getItem())) {
            // A recipe modified components in place. Its changes belong to the exposed input only.
            ae2ts$separateInput();
            return;
        }
        long total = ae2ts$count();
        if (self.getItem().isEmpty() || total != self.getEntityData().get(AE2TS_COUNT)) {
            ae2ts$setTotal(total);
        }
        ae2ts$unpack();
    }

    @Inject(method="setItem", at=@At("HEAD"), cancellable=true)
    private void ae2ts$replace(ItemStack incoming, CallbackInfo ci) {
        if (ae2ts$pickupPre && !ae2ts$internal && ItemStack.matches(incoming, ae2ts$self().getItem())) {
            ci.cancel();
            return;
        }
        if (ae2ts$internal || ae2ts$reserve == 0) return;
        var old = ae2ts$self().getItem();
        // Leave an empty window empty until discard/tick, so setItem(EMPTY); discard()
        // cannot consume a second window. Pickup handlers may also write back the same object.
        if (incoming.isEmpty() || incoming == old) return;
        if (ItemStack.isSameItemSameComponents(ae2ts$template, incoming)) {
            ae2ts$count(ae2ts$reserve + Math.min((long)incoming.getCount(), Long.MAX_VALUE - ae2ts$reserve));
            ci.cancel();
        } else if (!ae2ts$separateInput()) {
            ci.cancel();
        }
    }

    @Inject(method="setItem", at=@At("TAIL"))
    private void ae2ts$normalize(ItemStack stack, CallbackInfo ci) {
        if (!ae2ts$internal && ae2ts$reserve == 0 && !ae2ts$self().level().isClientSide
                && !stack.isEmpty() && stack.getCount() > stack.getMaxStackSize()) ae2ts$count(stack.getCount());
    }

    @Inject(method="tick", at=@At("HEAD"))
    private void ae2ts$tick(CallbackInfo ci) {
        ae2ts$refresh();
        // A large pile takes several sequential fan batches. Offset at most one age tick
        // per item tick, even under overlapping fans. Idle age, damage and kill still apply.
        if (ae2ts$fanActive) {
            ae2ts$fanActive = false;
            if (age > 0 && ae2ts$reserve > 0 && ae2ts$count() > VANILLA_LIMIT) age--;
        }
    }

    // NeoForge captures the old ItemStack before Pre. A handler may replace the stack
    // (bag/magnet) or discard the entity. Never insert a stale reference in addition.
    @WrapOperation(method="playerTouch", at=@At(value="INVOKE",
            target="Lnet/neoforged/neoforge/event/EventHooks;fireItemPickupPre(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/entity/player/Player;)Lnet/neoforged/neoforge/event/entity/player/ItemEntityPickupEvent$Pre;"))
    private ItemEntityPickupEvent.Pre ae2ts$pre(ItemEntity entity, Player player, Operation<ItemEntityPickupEvent.Pre> original) {
        var before = entity.getItem();
        ItemEntityPickupEvent.Pre event;
        ae2ts$pickupPre = true;
        try {
            event = original.call(entity, player);
        } finally {
            ae2ts$pickupPre = false;
        }
        if (entity.isRemoved() || entity.getItem() != before) event.setCanPickup(TriState.FALSE);
        return event;
    }

    @Inject(method="playerTouch", at=@At("RETURN"))
    private void ae2ts$pickup(Player player, CallbackInfo ci) {
        ae2ts$refresh();
        var self = ae2ts$self();
        // A pickup listener can take the last item without vanilla ever calling Inventory.add.
        if (!self.level().isClientSide && self.isAlive() && self.getItem().isEmpty()) self.discard();
    }

    @Unique private boolean ae2ts$candidate(ItemEntity drop) {
        return drop.getClass() == ItemEntity.class && drop.isAlive() && !drop.getItem().isEmpty()
                && drop.getAge() != -32768 && drop.getAge() < drop.lifespan
                && ((LargeDrop)drop).ae2ts$pickupDelay() != 32767 && !ConveyorTransport.protectedFromMerge(drop);
    }

    // Check at vanilla's own merge cadence, including full stacks that isMergable skips.
    // At or below 256 leave all decisions (including the per-item limit) to vanilla.
    @Inject(method="tick", at=@At(value="INVOKE", target="Lnet/minecraft/world/entity/item/ItemEntity;isMergable()Z"))
    private void ae2ts$group(CallbackInfo ci) {
        var self = ae2ts$self();
        if (!ae2ts$candidate(self) || ae2ts$count() == Long.MAX_VALUE) return;
        var nearby = self.level().getEntitiesOfClass(ItemEntity.class, self.getBoundingBox().inflate(.5, 0, .5),
                other -> other != self && Objects.equals(target, other.getTarget())
                        && ItemStack.isSameItemSameComponents(self.getItem(), other.getItem())
                        && ae2ts$candidate(other) && ((LargeDrop)other).ae2ts$count() != Long.MAX_VALUE);
        if (nearby.isEmpty()) return;
        long total = ae2ts$count();
        for (var other : nearby) {
            total += Math.min(Long.MAX_VALUE - total, ((LargeDrop)other).ae2ts$count());
            if (total > VANILLA_LIMIT) break;
        }
        if (total <= VANILLA_LIMIT) return;
        long merged = ae2ts$count();
        for (var other : nearby) {
            var source = (LargeDrop)other;
            long available = source.ae2ts$count();
            long moved = Math.min(Long.MAX_VALUE - merged, available);
            if (moved == 0) break;
            merged += moved;
            age = Math.min(age, other.getAge());
            pickupDelay = Math.max(pickupDelay, source.ae2ts$pickupDelay());
            source.ae2ts$count(available - moved);
            if (available == moved) other.discard();
        }
        ae2ts$count(merged);
    }

    @Inject(method="tryToMerge", at=@At("HEAD"), cancellable=true)
    private void ae2ts$guardBelts(ItemEntity other, CallbackInfo ci) {
        if (ae2ts$reserve > 0 || ((LargeDrop)other).ae2ts$hasReserve()
                || ConveyorTransport.protectedFromMerge(ae2ts$self()) || ConveyorTransport.protectedFromMerge(other)) ci.cancel();
    }

    @Inject(method="addAdditionalSaveData", at=@At("HEAD"))
    private void ae2ts$prepareSave(CompoundTag tag, CallbackInfo ci) {
        if (ae2ts$reserve > 0 && ae2ts$self().getItem().isEmpty()) ae2ts$setTotal(ae2ts$reserve);
    }

    @Inject(method="addAdditionalSaveData", at=@At("TAIL"))
    private void ae2ts$save(CompoundTag tag, CallbackInfo ci) {
        if (ae2ts$reserve > 0) tag.putLong("Ae2tsGroundCount", ae2ts$count());
        else tag.remove("Ae2tsGroundCount");
    }

    @Inject(method="copy", at=@At("RETURN"))
    private void ae2ts$copy(CallbackInfoReturnable<ItemEntity> cir) {
        if (ae2ts$reserve > 0 && !ae2ts$internal) {
            var copy = cir.getReturnValue();
            if (copy.getItem().isEmpty()) copy.setItem(ae2ts$template.copy());
            ((LargeDrop)copy).ae2ts$count(ae2ts$count());
        }
    }

    @Inject(method="readAdditionalSaveData", at=@At("HEAD"))
    private void ae2ts$reset(CompoundTag tag, CallbackInfo ci) {
        ae2ts$fanActive = false;
        ae2ts$reserve = 0;
        ae2ts$sync();
    }

    @Inject(method="readAdditionalSaveData", at=@At("TAIL"))
    private void ae2ts$load(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("Ae2tsGroundCount") && !ae2ts$self().getItem().isEmpty()) {
            ae2ts$setTotal(Math.max(0, tag.getLong("Ae2tsGroundCount")));
        }
    }
}
