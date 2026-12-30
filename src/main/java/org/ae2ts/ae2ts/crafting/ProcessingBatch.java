package org.ae2ts.ae2ts.crafting;

import appeng.api.config.Actionable;
import appeng.api.config.LockCraftingMode;
import appeng.api.config.Settings;
import appeng.api.crafting.IPatternDetails;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.*;
import appeng.crafting.pattern.AEProcessingPattern;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderTarget;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.ae2ts.ae2ts.mixin.PatternProviderLogicAccessor;

/** Only ordinary AE2 inventory pushes. Keep the original card, target selection and send buffer. */
final class ProcessingBatch {
    private ProcessingBatch() {}

    static boolean supports(ICraftingProvider provider, IPatternDetails pattern) {
        if (provider.getClass() != PatternProviderLogic.class || pattern.getClass() != AEProcessingPattern.class)
            return false;
        var host = ((PatternProviderLogicAccessor) provider).ae2ts$getHost();
        return switch (host.getClass().getName()) {
            case "appeng.blockentity.crafting.PatternProviderBlockEntity",
                 "appeng.parts.crafting.PatternProviderPart",
                 "com.glodblock.github.extendedae.common.tileentities.TileExPatternProvider",
                 "com.glodblock.github.extendedae.common.parts.PartExPatternProvider" -> true;
            default -> false;
        };
    }

    // Negative means retain the original single operation. Zero means no free target.
    static long capacity(PatternProviderLogic provider, AEProcessingPattern pattern, long maximum) {
        try {
            return simulate(provider, pattern, maximum);
        } catch (RuntimeException unsupported) {
            // Some external handlers reject oversized simulation stacks. Never retry a real push.
            return -1;
        }
    }

    private static long simulate(PatternProviderLogic provider, AEProcessingPattern pattern, long maximum) {
        if (maximum < 2 || provider.isBlocking()
                || provider.getConfigManager().getSetting(Settings.LOCK_CRAFTING_MODE) != LockCraftingMode.NONE)
            return -1;
        if (provider.isBusy() || !provider.getAvailablePatterns().contains(pattern)) return 0;
        var inputs = pattern.getSparseInputs();
        // AE2 replays compressed/sparse cards in their original slot order and fixed amounts.
        if (inputs.size() != pattern.getInputs().length || inputs.isEmpty()) return -1;
        int items = 0, fluids = 0;
        for (var in : inputs) {
            if (in == null || in.amount() < 1 || in.amount() > Integer.MAX_VALUE) return -1;
            if (org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching.injector(in.what())) return -1;
            if (in.what() instanceof AEItemKey) items++;
            else if (!(in.what() instanceof AEFluidKey) || ++fluids > 1) return -1;
            maximum = Math.min(maximum, Integer.MAX_VALUE / in.amount());
        }
        var access = (PatternProviderLogicAccessor) provider;
        var block = access.ae2ts$getHost().getBlockEntity();
        var level = block.getLevel();
        if (level == null) return 0;
        boolean found = false;
        long safe = maximum;
        // AE chooses the side by round-robin. Every side accepting the first unit must fit.
        for (var side : access.ae2ts$getActiveSides()) {
            var pos = block.getBlockPos().relative(side);
            if (!level.hasChunkAt(pos)) return -1;
            var face = side.getOpposite();
            var machine = ICraftingMachine.of(level, pos, face);
            if (machine != null && machine.acceptsPlans()) return -1;
            PatternProviderTarget target = access.ae2ts$findAdapter(side);
            if (target == null) continue;
            long room = maximum;
            boolean viable = true;
            for (var in : inputs) {
                long inserted = target.insert(in.what(), in.amount() * maximum, Actionable.SIMULATE);
                if (inserted <= 0) { viable = false; break; }
                room = Math.min(room, inserted / in.amount());
            }
            if (!viable) continue;
            if (room < 2) return -1;
            if (items > 1) {
                var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, face);
                if (handler == null || handler.getSlots() > 512) return -1;
                room = sharedSlots(pattern, handler, room);
                if (room < 2) return -1;
            }
            found = true;
            safe = Math.min(safe, room);
        }
        return found ? safe : 0;
    }

    // A slot that would accept either input cannot simultaneously hold both.
    private static long sharedSlots(AEProcessingPattern pattern, IItemHandler handler, long limit) {
        long low = 0, high = limit;
        var reserved = new boolean[handler.getSlots()];
        while (low < high) {
            long mid = low + (high - low + 1) / 2;
            java.util.Arrays.fill(reserved, false);
            boolean fits = true;
            for (var in : pattern.getSparseInputs()) {
                if (!(in.what() instanceof AEItemKey item)) continue;
                int need = Math.toIntExact(in.amount() * mid);
                for (int i = 0; i < reserved.length && need > 0; i++) {
                    if (reserved[i]) continue;
                    int left = handler.insertItem(i, item.toStack(need), true).getCount();
                    if (left < 0 || left > need) return 0;
                    if (left < need) reserved[i] = true;
                    need = left;
                }
                if (need != 0) { fits = false; break; }
            }
            if (fits) low = mid; else high = mid - 1;
        }
        return low;
    }

    static long push(ICraftingProvider provider, IPatternDetails pattern, KeyCounter[] unit, long copies) {
        if (copies < 1 || unit.length != pattern.getInputs().length) return copies;
        var scaled = new KeyCounter[unit.length];
        for (int i = 0; i < unit.length; i++) {
            var input = pattern.getInputs()[i];
            var key = input.getPossibleInputs()[0].what();
            if (unit[i].size() != 1 || unit[i].get(key) != input.getMultiplier()) return copies;
            scaled[i] = new KeyCounter();
            scaled[i].set(key, Math.multiplyExact(input.getMultiplier(), copies));
        }
        // A true result transfers ownership of all inputs, including AE's persistent send list.
        return provider.pushPattern(pattern, scaled) ? 0 : copies;
    }
}
