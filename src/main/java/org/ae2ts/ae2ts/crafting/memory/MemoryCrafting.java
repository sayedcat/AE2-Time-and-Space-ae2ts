package org.ae2ts.ae2ts.crafting.memory;

import appeng.api.config.Actionable;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.api.storage.StorageHelper;
import appeng.core.network.serverbound.FillCraftingGridFromRecipePacket;
import appeng.helpers.ICraftingGridMenu;
import appeng.items.storage.ViewCellItem;
import appeng.menu.AEBaseMenu;
import appeng.menu.me.crafting.CraftAmountMenu;
import appeng.menu.me.items.CraftingTermMenu;
import appeng.menu.slot.AppEngCraftingSlot;
import appeng.menu.slot.CraftingTermSlot;
import appeng.util.CraftingRecipeUtil;
import java.util.*;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.ae2ts.ae2ts.crafting.amount.PlannerDebug;

@EventBusSubscriber(modid = "ae2ts")
public final class MemoryCrafting {
    private static final int BATCH_SIZE = 64;
    private static final int BATCHES_PER_TICK = 20;
    private static final Map<ServerPlayer, Job> JOBS = new WeakHashMap<>();

    private static final class Job {
        final CraftingTermMenu menu;
        final Map<AEItemKey, RecipeMemory.Route> recipes;
        final Deque<Map.Entry<AEItemKey, Long>> goals = new ArrayDeque<>();
        final Runnable done;
        AEItemKey output;
        long remaining;

        Job(CraftingTermMenu menu, Map<AEItemKey, RecipeMemory.Route> recipes, Runnable done) {
            this.menu = menu;
            this.recipes = recipes;
            this.done = done;
        }

        boolean advance() {
            while (remaining == 0 && !goals.isEmpty()) {
                var next = goals.removeFirst();
                output = next.getKey();
                remaining = Math.max(0, next.getValue() - stored(menu, output));
            }
            return remaining > 0;
        }
    }

    public static boolean supported(Object value) {
        return value instanceof CraftingTermMenu menu && menu.getCraftingMatrix().size() == 9
                && menu.slots.stream().anyMatch(s -> s instanceof CraftingTermSlot && s.isActive());
    }

    private static MEStorage storage(ICraftingGridMenu menu) {
        var node = menu.getGridNode();
        if (node == null || !node.isActive() || !menu.getLinkStatus().connected())
            throw new IllegalStateException("终端连接不可用");
        return node.getGrid().getStorageService().getInventory();
    }

    private static long stored(CraftingTermMenu menu, AEItemKey key) {
        return storage(menu).extract(key, Long.MAX_VALUE, Actionable.SIMULATE, menu.getActionSource());
    }

    public static void assist(ServerPlayer player, AEBaseMenu menu, Map<AEItemKey, Long> needs, Runnable done) {
        if (!(menu instanceof CraftingTermMenu terminal) || !supported(menu) || player.containerMenu != menu
                || !menu.getCarried().isEmpty()) {
            PlannerDebug.assistanceStopped(player, null);
            return;
        }
        var job = new Job(terminal, RecipeMemory.recipes(player), done);
        needs.forEach((key, n) -> {
            if (n > 0) job.goals.add(Map.entry(key, Math.addExact(stored(terminal, key), n)));
        });
        clear(player, terminal);
        if (job.advance()) JOBS.put(player, job);
        else {
            MemoryNetwork.flushMotion(player);
            done.run();
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) MemoryNetwork.send(player);
    }

    @SubscribeEvent
    public static void clonePlayer(PlayerEvent.Clone event) {
        var original = event.getOriginal().getPersistentData();
        if (original.contains(RecipeMemory.TAG))
            event.getEntity().getPersistentData().put(RecipeMemory.TAG, original.get(RecipeMemory.TAG).copy());
    }

    public static boolean start(ServerPlayer player, CraftAmountMenu amount, long requested) {
        if (amount.getWhatToCraft() == null || !(amount.getWhatToCraft().what() instanceof AEItemKey key)) return false;
        if (!(amount.getTarget() instanceof appeng.api.networking.security.IActionHost host)
                || host.getActionableNode() == null) return false;
        var service = host.getActionableNode().getGrid().getCraftingService();
        var recipes = RecipeMemory.prune(player, service);
        if (!recipes.containsKey(key)) return false;
        amount.getHost().returnToMainMenu(player, amount);
        if (!(player.containerMenu instanceof CraftingTermMenu menu) || !supported(menu)) {
            player.sendSystemMessage(Component.literal("记忆合成需要带3×3合成网格的终端"));
            return true;
        }
        if (requested <= 0 || !menu.getCarried().isEmpty()) {
            player.sendSystemMessage(Component.literal("请先清空鼠标手持物品"));
            return true;
        }
        clear(player, menu);
        var job = new Job(menu, recipes, null);
        job.output = key;
        job.remaining = requested;
        JOBS.put(player, job);
        return true;
    }

    private static boolean valid(ServerPlayer player, CraftingTermMenu menu) {
        return !player.hasDisconnected() && player.containerMenu == menu && menu.isValidMenu()
                && menu.stillValid(player) && menu.getCarried().isEmpty();
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        for (var player : List.copyOf(JOBS.keySet())) {
            var job = JOBS.get(player);
            if (job == null) continue;
            boolean crafted = false;
            try {
                for (int batch = 0; batch < BATCHES_PER_TICK; batch++) {
                    if (!valid(player, job.menu)) {
                        JOBS.remove(player);
                        PlannerDebug.assistanceStopped(player, null);
                        clear(player, job.menu);
                        break;
                    }
                    // One shared budget, including intermediates and consecutive assistance goals.
                    var step = prepare(player, job);
                    int made = execute(player, job.menu, step);
                    if (made <= 0) throw new IllegalStateException("配方未产出");
                    crafted = true;
                    if (step.key.equals(job.output)) job.remaining = Math.max(0, job.remaining - made);
                    if (!job.advance()) {
                        JOBS.remove(player);
                        if (job.done != null) job.done.run();
                        break;
                    }
                }
            } catch (RuntimeException failure) {
                JOBS.remove(player);
                PlannerDebug.assistanceStopped(player, failure);
                clear(player, job.menu);
                org.slf4j.LoggerFactory.getLogger("ae2ts.recipe_memory").warn("Memory crafting stopped: {}", failure.toString());
                player.sendSystemMessage(Component.literal("记忆合成已停止：" + failure.getMessage()));
            } finally {
                if (player.containerMenu == job.menu) job.menu.broadcastChanges();
                MemoryNetwork.flushMotion(player);
                if (crafted && !player.hasDisconnected()) {
                    var random = java.util.concurrent.ThreadLocalRandom.current();
                    player.playNotifySound(SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .2F,
                            (random.nextFloat() - random.nextFloat()) * 1.4F + 2.0F);
                }
            }
        }
    }

    private record Step(AEItemKey key, RecipeMemory.Route route, List<Ingredient> ingredients, int crafts) {
        boolean required(int i) {
            return route.exact() ? !route.grid().get(i).isEmpty() : !ingredients.get(i).isEmpty();
        }

        boolean accepts(int i, ItemStack stack) {
            return route.exact() ? ItemStack.isSameItemSameComponents(route.grid().get(i), stack)
                    : ingredients.get(i).test(stack);
        }
    }

    // Descend only as far as the next executable batch. Never reserve a parent's
    // partially filled matrix while crafting its inputs on the same terminal.
    private static Step prepare(ServerPlayer player, Job job) {
        var menu = job.menu;
        var matrix = menu.getCraftingMatrix();
        var key = job.output;
        long demand = job.remaining;
        var path = new HashSet<AEItemKey>();
        if (!matrix.isEmpty()) clear(player, menu);
        for (int depth = 0; depth < 32 && path.add(key); depth++) {
            storage(menu);
            var service = menu.getGridNode().getGrid().getCraftingService();
            if (!service.getCraftingFor(key).isEmpty()) {
                RecipeMemory.prune(player, service);
                throw new IllegalStateException("此物品已有真实样板，请重新规划订单");
            }
            var route = job.recipes.get(key);
            if (route == null) throw new IllegalStateException("未找到记忆配方");
            int unit = route.output().getCount();
            if (unit <= 0 || unit > BATCH_SIZE) throw new IllegalStateException("单份配方产量超出64个");
            int limit = Math.min(BATCH_SIZE, route.output().getMaxStackSize());
            int crafts = (int)Math.min(Math.max(1, limit / unit), Math.ceilDiv(demand, unit));
            var step = new Step(key, route, CraftingRecipeUtil.ensure3by3CraftingMatrix(route.holder().value()), crafts);
            int missing = fill(player, menu, step);
            if (missing == -1) return step;
            AEItemKey child = null;
            for (var candidate : job.recipes.keySet()) {
                if (!path.contains(candidate) && step.accepts(missing, candidate.toStack())) {
                    child = candidate;
                    break;
                }
            }
            if (child == null) throw new IllegalStateException("缺少原料或记忆路径循环：" + route.holder().id());
            int need = 0;
            for (int i = 0; i < 9; i++) {
                if (step.required(i) && step.accepts(i, child.toStack()))
                    need += crafts - matrix.getStackInSlot(i).getCount();
            }
            clear(player, menu);
            key = child;
            demand = need;
        }
        throw new IllegalStateException("记忆路径循环或过深");
    }

    // Use AE's regular recipe transfer for tag-based recipes. Its fuzzy matching
    // must never choose a different component variant for an exact route.
    private static int fill(ServerPlayer player, CraftingTermMenu menu, Step step) {
        var matrix = menu.getCraftingMatrix();
        var inventory = storage(menu);
        var filter = ViewCellItem.createItemFilter(menu.getViewCells());
        var backpack = player.getInventory().items.stream().map(ItemStack::copy).toList();
        if (!step.route.exact()) {
            new FillCraftingGridFromRecipePacket(step.route.holder().id(),
                    NonNullList.withSize(9, ItemStack.EMPTY), false).handleOnServer(player);
        }
        KeyCounter live = null;
        int missing = -1;
        for (int i = 0; i < 9; i++) {
            if (!step.required(i)) continue;
            if (matrix.getStackInSlot(i).isEmpty()) {
                if (step.route.exact()) {
                    var key = AEItemKey.of(step.route.grid().get(i));
                    int taken = take(player, menu, key, 1);
                    if (taken == 1) matrix.setItemDirect(i, key.toStack());
                } else {
                    // A previous batch can have inserted ingredients since the last cache refresh.
                    if (live == null) live = inventory.getAvailableStacks();
                    for (var entry : live) {
                        if (entry.getKey() instanceof AEItemKey key && (filter == null || filter.isListed(key))
                                && step.accepts(i, key.toStack()) && StorageHelper.poweredExtraction(
                                menu.getEnergySource(), inventory, key, 1, menu.getActionSource()) == 1) {
                            matrix.setItemDirect(i, key.toStack());
                            break;
                        }
                    }
                }
            }
            var stack = matrix.getStackInSlot(i);
            if (stack.isEmpty()) {
                if (missing == -1) missing = i;
                continue;
            }
            if (!step.accepts(i, stack)) throw new IllegalStateException("合成材料发生改变");
            int source = -1;
            for (int j = 0; j < backpack.size(); j++) {
                var previous = backpack.get(j);
                if (ItemStack.isSameItemSameComponents(previous, stack)
                        && previous.getCount() > player.getInventory().getItem(j).getCount()) {
                    source = j;
                    previous.shrink(1);
                    break;
                }
            }
            MemoryNetwork.motion(player, menu, stack, source, i);
        }
        menu.slotsChanged(matrix.toContainer());
        return missing;
    }

    private static int take(ServerPlayer player, CraftingTermMenu menu, AEItemKey key, int count) {
        var inventory = storage(menu);
        var filter = ViewCellItem.createItemFilter(menu.getViewCells());
        int taken = 0;
        if (filter == null || filter.isListed(key))
            taken = (int)StorageHelper.poweredExtraction(menu.getEnergySource(), inventory, key, count, menu.getActionSource());
        var bag = player.getInventory();
        for (int i = 0; i < bag.items.size() && taken < count; i++) {
            if (!menu.isPlayerInventorySlotLocked(i) && key.matches(bag.getItem(i)))
                taken += bag.removeItem(i, count - taken).getCount();
        }
        return taken;
    }

    // Each occupied slot already has one real ingredient. Split any further
    // stock evenly between equal slots, including material from unlocked player slots.
    private static int topUp(ServerPlayer player, CraftingTermMenu menu, int crafts) {
        var matrix = menu.getCraftingMatrix();
        var slots = new LinkedHashMap<AEItemKey, List<Integer>>();
        for (int i = 0; i < 9; i++) {
            var stack = matrix.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            crafts = Math.min(crafts, Math.min(stack.getMaxStackSize(), matrix.getSlotLimit(i)));
            slots.computeIfAbsent(AEItemKey.of(stack), k -> new ArrayList<>()).add(i);
        }
        for (var entry : slots.entrySet()) {
            if (crafts <= 1) break;
            var key = entry.getKey();
            var positions = entry.getValue();
            int extra = take(player, menu, key, (crafts - 1) * positions.size());
            int each = extra / positions.size();
            int spare = extra % positions.size();
            for (int i = 0; i < positions.size(); i++) {
                int count = each + (i < spare ? 1 : 0);
                if (count == 0) continue;
                int slot = positions.get(i);
                matrix.setItemDirect(slot, key.toStack(1 + count));
                MemoryNetwork.motion(player, menu, key.toStack(count), -1, slot);
            }
            crafts = 1 + each;
        }
        return crafts;
    }

    private static int execute(ServerPlayer player, CraftingTermMenu menu, Step step) {
        var matrix = menu.getCraftingMatrix();
        var expected = step.route.output();
        var holder = step.route.holder();
        int crafts = topUp(player, menu, step.crafts);
        menu.slotsChanged(matrix.toContainer());
        var active = menu.getCurrentRecipe();
        if (active == null || !active.id().equals(holder.id()) || menu.slots.stream().noneMatch(
                s -> s instanceof CraftingTermSlot result && result.isActive() && result.isSlotEnabled()
                        && ItemStack.matches(s.getItem(), expected)))
            throw new IllegalStateException("合成网格未匹配记忆配方：" + holder.id());

        // Use the same AE result-slot consumption, events, unlocks and remainders as
        // CraftingTermSlot, without its automatic fuzzy refill and storage scan per item.
        var slot = new AppEngCraftingSlot(player, matrix) {
            @Override
            protected NonNullList<ItemStack> getRemainingItems(CraftingInput input, Level level) {
                return active.value().getRemainingItems(input);
            }
        };
        ItemStack batch = ItemStack.EMPTY;
        try {
            for (int n = 0; n < crafts; n++) {
                if (!valid(player, menu)) break;
                var items = new ArrayList<ItemStack>(9);
                for (int i = 0; i < 9; i++) items.add(matrix.getStackInSlot(i).copy());
                var input = CraftingInput.of(3, 3, items);
                if (!active.value().matches(input, player.level())) break;
                var output = active.value().assemble(input, player.registryAccess()).copy();
                if (!ItemStack.matches(output, expected)) break;
                slot.setRecipeUsed(active);
                slot.onTake(player, output);
                // A crafting hook can alter the actual output. Never recreate it from the memory.
                if (!ItemStack.matches(output, expected)) {
                    if (!output.isEmpty()) returnStack(player, menu, output, -2);
                    throw new IllegalStateException("合成事件改变了产物");
                }
                if (batch.isEmpty()) batch = output.copy();
                else batch.grow(output.getCount());
            }
            return batch.getCount();
        } finally {
            if (!batch.isEmpty()) returnStack(player, menu, batch, -2);
            clear(player, menu);
        }
    }

    private static void returnStack(ServerPlayer player, CraftingTermMenu menu, ItemStack stack, int from) {
        var node = menu.getGridNode();
        if (node != null && node.isActive() && menu.getLinkStatus().connected()) {
            int inserted = (int)StorageHelper.poweredInsert(menu.getEnergySource(), node.getGrid().getStorageService().getInventory(),
                    AEItemKey.of(stack), stack.getCount(), menu.getActionSource());
            if (inserted > 0) MemoryNetwork.motion(player, menu, stack.copyWithCount(inserted), from, -1);
            stack.shrink(inserted);
        }
        if (!stack.isEmpty() && !player.getInventory().add(stack)) player.drop(stack.copy(), false);
    }

    private static void clear(ServerPlayer player, CraftingTermMenu menu) {
        var matrix = menu.getCraftingMatrix();
        for (int i = 0; i < matrix.size(); i++) {
            var stack = matrix.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            matrix.setItemDirect(i, ItemStack.EMPTY);
            returnStack(player, menu, stack, -3 - i);
        }
        menu.slotsChanged(matrix.toContainer());
    }

    private MemoryCrafting() {}
}
