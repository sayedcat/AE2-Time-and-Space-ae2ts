package org.ae2ts.ae2ts.vector.work;

import java.lang.reflect.*;
import java.math.BigInteger;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.lang.ref.WeakReference;
import java.util.*;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/** Cross-mod fallback for timed recipes with observable, real processing progress. */
final class GenericRecipeWorkObserver implements WorkProgressObservers.Observer {
    static final GenericRecipeWorkObserver INSTANCE = new GenericRecipeWorkObserver();
    private static final BigInteger RATE = BigInteger.valueOf(500);
    private static final int OUTPUT_SCAN_LIMIT = 64;
    private GenericRecipeWorkObserver() {}

    @FunctionalInterface
    private interface Read { Object get(Object owner) throws ReflectiveOperationException; }
    private record Shape(Read recipe, Read progress, boolean countdown, Read total, Read base,
                         Read completed, Read active) {}
    private record Job(Object recipe, long progress, long total, long base) {}
    private record Sample(Channel channel, Object owner, Job job, Long completed, Output output, Budget budget) {}
    private interface Output { boolean increased(); }
    private static final Map<BlockEntity, Budget> BUDGETS = new WeakHashMap<>();
    private static final Map<BlockEntity, Channel> CHANNELS = new WeakHashMap<>();
    private record Node(Object owner, List<Read> path, int parent) {}
    private record Channel(Read owner, Class<?> type, Shape shape) {}
    private static final class Budget {
        final Object recipe;
        final Long completed;
        final WeakReference<Object> owner;
        final BigInteger scale;
        BigInteger watermark = BigInteger.ZERO;
        Budget(Job job, Long completed, Object owner) {
            this.recipe = job.recipe();
            this.completed = completed;
            this.owner = new WeakReference<>(owner);
            this.scale = BigInteger.valueOf(job.base()).multiply(RATE);
        }
        BigInteger fraction(Job job) {
            return scale.multiply(BigInteger.valueOf(job.progress())).divide(BigInteger.valueOf(job.total()));
        }
        void skipTo(Job job) { watermark = watermark.max(fraction(job)); }
        long advance(Job job) {
            var end = fraction(job);
            var earned = end.subtract(watermark);
            watermark = watermark.max(end);
            return bounded(earned);
        }
        long finish() {
            var remainder = scale.subtract(watermark);
            watermark = scale;
            return bounded(remainder);
        }
    }

    // Only known accessor conventions are considered, never arbitrary numeric fields or NBT.
    // Reflection discovery happens once per class, including unsupported classes.
    private static final ClassValue<Map<String, Read>> MEMBERS = new ClassValue<>() {
        @Override protected Map<String, Read> computeValue(Class<?> type) {
            var members = new HashMap<String, Read>();
            for (var c = type; c != null && c != BlockEntity.class && c != Object.class; c = c.getSuperclass()) {
                try {
                    for (var f : c.getDeclaredFields()) {
                        // Explicit base-time constants are useful; generic static counters are not.
                        if ((!Modifier.isStatic(f.getModifiers()) || Set.of("baseprocessingticks", "baseticksrequired",
                                "baseprocessingtime", "baserecipetime").contains(normalize(f.getName()))) && f.trySetAccessible())
                            members.putIfAbsent(normalize(f.getName()), f::get);
                    }
                    for (var m : c.getDeclaredMethods()) {
                        if (!Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 0
                                && m.getReturnType() != void.class && !m.isSynthetic() && m.trySetAccessible())
                            members.putIfAbsent(normalize(m.getName()) + "()", owner -> m.invoke(owner));
                    }
                } catch (RuntimeException | LinkageError ignored) {
                    // Missing optional/client-only signatures do not interrupt a server machine.
                }
            }
            // Default interface accessors are common in third-party recipe APIs.
            try {
                for (var m : type.getMethods()) {
                    if (!Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 0
                            && m.getReturnType() != void.class && !m.isSynthetic() && m.trySetAccessible())
                        members.putIfAbsent(normalize(m.getName()) + "()", owner -> m.invoke(owner));
                }
            } catch (RuntimeException | LinkageError ignored) { }
            return Map.copyOf(members);
        }
    };
    private static final ClassValue<Shape> SHAPES = new ClassValue<>() {
        @Override protected Shape computeValue(Class<?> type) {
            var recipe = find(type, "getCurrentRecipe()", "getActiveRecipe()", "getRecipe()",
                    "currentRecipe", "activeRecipe", "workingRecipe", "processingRecipe", "cachedRecipe", "recipe",
                    "getRecipeId()", "currentRecipeId", "activeRecipeId", "recipeId");
            var progress = find(type, "getProcessingProgress()", "getProgress()", "getOperatingTicks()",
                    "getProcessProgress()", "getRecipeProgress()", "getProgressTime()", "getProcessingTime()",
                    "processingProgress", "progress", "operatingTicks", "processProgress", "progressTime",
                    "recipeProgress", "cookingProgress", "processTime", "processingTime", "craftingTicks");
            boolean countdown = progress == null;
            if (countdown) progress = find(type, "getRemainingTicks()", "getRemainingTime()",
                    "remainingTicks", "remainingTime", "workTicksRemaining", "craftTicksRemaining");
            return new Shape(recipe, progress, countdown,
                    find(type, "getMaxProgress()", "getMaxProgressTime()", "getTotalTime()",
                            "getTicksRequired()", "getMaxProcessingTime()", "getProcessingTimeTotal()",
                            "maxProgress", "maxProgressTime", "totalTime", "ticksRequired", "requiredTicks",
                            "processingTimeTotal", "processTimeTotal", "cookingTotalTime"),
                    find(type, "getBaseProcessingTicks()", "getBaseTicksRequired()", "getBaseProcessingTime()", "getBaseRecipeTime()",
                            "baseProcessingTicks", "baseTicksRequired", "baseProcessingTime", "baseRecipeTime"),
                    find(type, "getCompletedRecipes()", "getCompletedOperations()", "getCompletedCrafts()",
                            "completedRecipes", "completedOperations", "completedCrafts", "successfulCompletions"),
                    find(type, "isProcessing()", "isWorking()", "isRunning()", "isActive()",
                            "processing", "working", "running", "active"));
        }
    };
    private record TimedRead(Read read, String name) {}
    private static final ClassValue<Optional<TimedRead>> DURATIONS = new ClassValue<>() {
        @Override protected Optional<TimedRead> computeValue(Class<?> type) {
            String[] names = {"getBaseProcessingTicks()", "getBaseDurationTicks()", "getBaseProcessingTime()",
                    "baseProcessingTicks", "baseDurationTicks", "baseProcessingTime", "baseDurationTicks()", "getProcessingTicks()", "getDurationTicks()", "getWorkTicks()",
                    "getCookingTime()", "getProcessingTime()", "getCraftingTime()", "getRecipeTime()", "getDuration()", "duration()",
                    "getBaseProcessingSeconds()", "getProcessingSeconds()", "getDurationSeconds()", "getWorkSeconds()",
                    "getBaseProcessingMillis()", "getProcessingMillis()", "getDurationMillis()", "getWorkMillis()",
                    "processingTicks()", "durationTicks()", "workTicks()", "processingSeconds()", "durationSeconds()", "workSeconds()",
                    "processingMillis()", "durationMillis()", "workMillis()",
                    "processingTicks", "durationTicks", "workTicks", "cookingTime", "processingTime", "craftingTime", "recipeTime", "duration",
                    "processingSeconds", "durationSeconds", "workSeconds", "processingMillis", "durationMillis", "workMillis"};
            for (String name : names) {
                Read read = find(type, name);
                if (read != null) return Optional.of(new TimedRead(read, normalize(name)));
            }
            return Optional.empty();
        }
    };
    private static String normalize(String name) { return name.replace("_", "").toLowerCase(Locale.ROOT); }
    private static Read find(Class<?> type, String... names) {
        var members = MEMBERS.get(type);
        for (String name : names) {
            var member = members.get(normalize(name));
            if (member != null) return member;
        }
        return null;
    }
    private static final String[] WRAPPERS = {"ctx", "context", "recipeContext", "recipeLogic",
            "processing", "processor", "executor", "exec", "cache", "recipeCache", "recipeProcessor"};
    private static final ClassValue<List<Read>> CHILDREN = new ClassValue<>() {
        @Override protected List<Read> computeValue(Class<?> type) {
            var result = new ArrayList<Read>();
            for (String name : WRAPPERS) {
                String getter = "get" + Character.toUpperCase(name.charAt(0)) + name.substring(1) + "()";
                Read member = find(type, getter, name);
                if (member != null) result.add(member);
            }
            return List.copyOf(result);
        }
    };
    private static Read path(List<Read> steps, Read member) {
        return root -> {
            Object owner = root;
            for (Read step : steps) {
                if (owner == null) return null;
                owner = step.get(owner);
            }
            return owner == null ? null : member.get(owner);
        };
    }
    /** Inspect at most sixteen known context objects, depth three. Never mix
     * two independent progress streams or traverse collections/world/NBT. */
    private static Channel discover(BlockEntity machine) throws ReflectiveOperationException {
        var nodes = new ArrayList<Node>();
        var seen = new IdentityHashMap<Object, Boolean>();
        nodes.add(new Node(machine, List.of(), -1));
        seen.put(machine, Boolean.TRUE);
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            if (node.path().size() == 3) continue;
            for (Read child : CHILDREN.get(node.owner().getClass())) {
                Object owner = child.get(node.owner());
                if (owner == null || owner instanceof BlockEntity || seen.put(owner, Boolean.TRUE) != null) continue;
                if (nodes.size() == 16) return null;
                var steps = new ArrayList<>(node.path()); steps.add(child);
                nodes.add(new Node(owner, List.copyOf(steps), i));
            }
        }
        int selected = -1;
        for (int i = 0; i < nodes.size(); i++) if (SHAPES.get(nodes.get(i).owner().getClass()).progress() != null) {
            if (selected != -1) return null; // Parallel jobs need an explicit per-job contract.
            selected = i;
        }
        if (selected == -1) return null;
        Node node = nodes.get(selected);
        Shape shape = SHAPES.get(node.owner().getClass());
        Read recipe = bound(node, shape.recipe());
        // A root progress bar can hold its recipe in ctx/cache; a nested
        // processor can use its parent's recipe, but never a sibling's.
        if (recipe == null) for (int i = selected - 1; i >= 0; i--) {
            if (!ancestor(nodes, i, selected)) continue;
            Node parent = nodes.get(i);
            recipe = bound(parent, SHAPES.get(parent.owner().getClass()).recipe());
            if (recipe != null) break;
        }
        if (recipe == null) for (int i = selected + 1; i < nodes.size(); i++) {
            if (!ancestor(nodes, selected, i)) continue;
            Node child = nodes.get(i);
            Read candidate = bound(child, SHAPES.get(child.owner().getClass()).recipe());
            if (candidate == null) continue;
            if (recipe != null) return null; // More than one recipe context is ambiguous.
            recipe = candidate;
        }
        if (recipe == null) return null;
        Shape resolved = new Shape(recipe, bound(node, shape.progress()), shape.countdown(),
                inherited(nodes, selected, Shape::total), inherited(nodes, selected, Shape::base),
                inherited(nodes, selected, Shape::completed), inherited(nodes, selected, Shape::active));
        return new Channel(path(node.path(), owner -> owner), node.owner().getClass(), resolved);
    }
    private static boolean ancestor(List<Node> nodes, int parent, int child) {
        for (int i = child; i >= 0; i = nodes.get(i).parent()) if (i == parent) return true;
        return false;
    }
    private static Read bound(Node node, Read member) { return member == null ? null : path(node.path(), member); }
    private static Read inherited(List<Node> nodes, int selected, java.util.function.Function<Shape,Read> member) {
        for (int i = selected; i >= 0; i = nodes.get(i).parent()) {
            Node node = nodes.get(i);
            Read found = bound(node, member.apply(SHAPES.get(node.owner().getClass())));
            if (found != null) return found;
        }
        return null;
    }
    private static Object read(Read accessor, Object owner) throws ReflectiveOperationException {
        return accessor == null ? null : accessor.get(owner);
    }
    private static Long integer(Object value) {
        if (value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long)
            return ((Number) value).longValue();
        return null;
    }
    private static Long counter(Read accessor, Object owner) throws ReflectiveOperationException {
        var n = integer(read(accessor, owner));
        return n == null || n < 0 ? null : n;
    }
    private static Object recipe(Object value, BlockEntity machine) throws ReflectiveOperationException {
        for (int i = 0; i < 8 && value != null; i++) {
            if (value instanceof Optional<?> optional) { value = optional.orElse(null); continue; }
            if (value instanceof RecipeHolder<?> holder) { value = holder.value(); continue; }
            if (value instanceof net.minecraft.resources.ResourceLocation id) {
                value = machine.getLevel().getRecipeManager().byKey(id).orElse(null); continue;
            }
            if (value instanceof Recipe<?>) return value;
            Read unwrap = find(value.getClass(), "getCurrentRecipe()", "getRecipe()", "currentRecipe", "recipe", "value()", "value");
            if (unwrap == null) return DURATIONS.get(value.getClass()).isPresent() ? value : null;
            value = unwrap.get(value);
        }
        return null;
    }
    private static Long duration(Object owner) throws ReflectiveOperationException {
        var timed = DURATIONS.get(owner.getClass());
        if (timed.isEmpty()) return null;
        Object value = timed.get().read().get(owner);
        if (value instanceof java.time.Duration d) {
            if (d.isNegative() || d.isZero()) return null;
            var nanos = BigInteger.valueOf(d.getSeconds()).multiply(BigInteger.valueOf(1_000_000_000L)).add(BigInteger.valueOf(d.getNano()));
            var ticks = nanos.add(BigInteger.valueOf(49_999_999)).divide(BigInteger.valueOf(50_000_000));
            return ticks.bitLength() > 63 ? null : ticks.longValue();
        }
        if (!(value instanceof Number n)) return null;
        String name = timed.get().name();
        if (!name.contains("millis") && !name.contains("seconds")) return integer(value);
        if (!Double.isFinite(n.doubleValue())) return null;
        var number = new BigDecimal(n.toString());
        if (number.signum() <= 0) return null;
        var ticks = name.contains("millis") ? number.divide(BigDecimal.valueOf(50), 0, RoundingMode.CEILING)
                : number.multiply(BigDecimal.valueOf(20)).setScale(0, RoundingMode.CEILING);
        return ticks.compareTo(BigDecimal.valueOf(Long.MAX_VALUE)) > 0 ? null : ticks.longValueExact();
    }
    private static Job job(BlockEntity machine, Shape shape) throws ReflectiveOperationException {
        var recipe = recipe(read(shape.recipe(), machine), machine);
        if (recipe == null) return null;
        // A machine may cache an upgrade-adjusted recipe. Its explicit unmodified base takes precedence.
        var recipeDuration = duration(recipe);
        var base = counter(shape.base(), machine);
        if (base == null || base == 0) base = recipeDuration;
        if (base == null || base == 0) return null;
        var total = counter(shape.total(), machine);
        if (shape.total() == null) total = recipeDuration != null && recipeDuration > 0 ? recipeDuration : base;
        var progress = counter(shape.progress(), machine);
        if (total == null || total == 0 || progress == null || progress > total) return null;
        return new Job(recipe, shape.countdown() ? total - progress : progress, total, base);
    }
    @Override public Object before(BlockEntity machine) throws ReflectiveOperationException {
        try { return snapshot(machine); }
        catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            // Components/recipe contexts can change implementation at runtime.
            // Drop the stale path so the next tick discovers the new structure.
            CHANNELS.remove(machine); BUDGETS.remove(machine); throw error;
        }
    }
    private static Object snapshot(BlockEntity machine) throws ReflectiveOperationException {
        var channel = CHANNELS.get(machine);
        Object owner = channel == null ? null : channel.owner().get(machine);
        if (owner == null || owner.getClass() != channel.type()) {
            channel = discover(machine);
            if (channel == null) { CHANNELS.remove(machine); BUDGETS.remove(machine); return null; }
            CHANNELS.put(machine, channel);
            owner = channel.owner().get(machine);
        }
        var shape = channel.shape();
        var job = job(machine, shape);
        if (job == null) {
            BUDGETS.remove(machine);
            // A recipe acquired by this tick can be counted only from an observed idle zero.
            return recipe(read(shape.recipe(), machine), machine) == null && Long.valueOf(0).equals(counter(shape.progress(), machine))
                    ? new Sample(channel, owner, null, counter(shape.completed(), machine), null, null) : null;
        }
        if (Boolean.FALSE.equals(read(shape.active(), machine)) || job.progress() == job.total()) return null;
        var completed = counter(shape.completed(), machine);
        var budget = BUDGETS.get(machine);
        if (budget == null || budget.owner.get() != owner || budget.recipe != job.recipe() || !Objects.equals(budget.completed, completed)) {
            budget = new Budget(job, completed, owner);
            BUDGETS.put(machine, budget);
        }
        // Connecting/reconnecting halfway skips all unobserved work. A rescaled or rolled-back progress
        // bar cannot pay for the same fraction of this job twice.
        budget.skipTo(job);
        return new Sample(channel, owner, job, completed, completed == null ? output(machine, job.recipe()) : null, budget);
    }
    @Override public long advanced(BlockEntity machine, Object before) { return 0; }
    @Override public long advancedMilliBuckets(BlockEntity machine, Object before) throws ReflectiveOperationException {
        try { return advancedSample(machine, (Sample)before); }
        catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            CHANNELS.remove(machine); BUDGETS.remove(machine); throw error;
        }
    }
    private static long advancedSample(BlockEntity machine, Sample old) throws ReflectiveOperationException {
        if (old.channel().owner().get(machine) != old.owner()) { BUDGETS.remove(machine); return 0; }
        var shape = old.channel().shape();
        var now = job(machine, shape);
        if (old.job() == null) {
            if (now == null || now.progress() == now.total()) return 0;
            var budget = new Budget(now, counter(shape.completed(), machine), old.owner());
            BUDGETS.put(machine, budget);
            return budget.advance(now);
        }
        var previous = old.job();
        var completed = counter(shape.completed(), machine);
        boolean sameRecipe = now != null && now.recipe() == previous.recipe();
        boolean sameProgressScale = sameRecipe && now.total() == previous.total();
        if (old.completed() != null && completed != null) {
            if (completed < old.completed() || completed - old.completed() > 1) return 0;
            if (completed > old.completed()) {
                return completed(machine, old, now, completed, sameRecipe);
            }
        }
        boolean resultIncreased = old.output() != null && old.output().increased();
        if (sameProgressScale && now.progress() >= previous.progress()) {
            // A countdown cleared to zero can mean abort, even while a cached recipe remains.
            if (now.progress() == now.total() && !resultIncreased) return 0;
            if (now.progress() == now.total()) return completed(machine, old, now, completed, false);
            return old.budget().advance(now);
        }
        // Reset/recipe clearing alone could mean cancellation. A real result increase proves completion.
        if (old.completed() == null && resultIncreased
                && (now == null || sameProgressScale && now.progress() < previous.progress())) {
            return completed(machine, old, now, completed, sameRecipe);
        }
        if (!sameRecipe) BUDGETS.remove(machine);
        else if (!sameProgressScale) old.budget().skipTo(now); // Cannot separate same-tick rescaling from work.
        return 0;
    }
    private static long completed(BlockEntity machine, Sample old, Job now, Long completed, boolean sameRecipe) {
        long earned = old.budget().finish();
        BUDGETS.remove(machine);
        if (sameRecipe && now.progress() < now.total()) {
            var next = new Budget(now, completed, old.owner());
            BUDGETS.put(machine, next);
            earned = bounded(BigInteger.valueOf(earned).add(BigInteger.valueOf(next.advance(now))));
        }
        return earned;
    }
    private static long bounded(BigInteger n) { return n.signum() <= 0 ? 0 : n.min(BigInteger.valueOf(Long.MAX_VALUE)).longValue(); }

    private static Output output(BlockEntity machine, Object recipe) {
        ItemStack result;
        if (recipe instanceof Recipe<?> vanillaRecipe) result = vanillaRecipe.getResultItem(machine.getLevel().registryAccess());
        else {
            try {
                Object value = read(find(recipe.getClass(), "getResultItem()", "getResult()", "result()", "result", "output"), recipe);
                if (!(value instanceof ItemStack stack)) return null;
                result = stack;
            } catch (ReflectiveOperationException | RuntimeException ignored) { return null; }
        }
        if (result.isEmpty()) return null;
        var expected = result.copy();
        if (machine instanceof Container container && container.getContainerSize() <= OUTPUT_SCAN_LIMIT) {
            long before = count(container, expected);
            return () -> count(container, expected) >= before + expected.getCount();
        }
        IItemHandler inventory = machine.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, machine.getBlockPos(), null);
        if (inventory != null && inventory.getSlots() <= OUTPUT_SCAN_LIMIT) {
            long before = count(inventory, expected);
            return () -> count(inventory, expected) >= before + expected.getCount();
        }
        return null;
    }
    private static long count(Container inventory, ItemStack expected) {
        long total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, expected)) total += stack.getCount();
        }
        return total;
    }
    private static long count(IItemHandler inventory, ItemStack expected) {
        long total = 0;
        for (int i = 0; i < inventory.getSlots(); i++) {
            var stack = inventory.getStackInSlot(i);
            if (ItemStack.isSameItemSameComponents(stack, expected)) total += stack.getCount();
        }
        return total;
    }
}
