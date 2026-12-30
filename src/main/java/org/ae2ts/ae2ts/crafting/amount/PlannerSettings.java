package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.config.Settings;
import appeng.api.crafting.IPatternDetails;
import appeng.api.ids.AEComponents;
import appeng.api.parts.IPart;
import appeng.api.stacks.*;
import appeng.api.util.IConfigManager;
import appeng.crafting.pattern.*;
import appeng.helpers.patternprovider.PatternProviderLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.mixin.PatternProviderLogicAccessor;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic;
import org.ae2ts.ae2ts.spatial.SpatialCraftingEngine;

import java.util.List;

import static org.ae2ts.ae2ts.crafting.amount.PlannerTrace.*;

/** Read only the public settings relevant to dispatch. Never serialize inventory/component data wholesale. */
final class PlannerSettings {
    private PlannerSettings() {}

    static String location(Level level, BlockPos pos, Direction face) {
        String block = level != null && level.hasChunkAt(pos)
                ? BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString() : "区块未加载";
        return block + "@" + (level == null ? "?" : level.dimension().location()) + "(" + pos.toShortString() + ")"
                + (face == null ? "" : " 接收面=" + face);
    }

    static String location(BlockEntity block, Direction face) {
        return location(block.getLevel(), block.getBlockPos(), face);
    }

    static BlockEntity advancedHost(Object provider) {
        return (BlockEntity) MachineReflection.call(MachineReflection.get(provider, "host"), "getBlockEntity");
    }

    // AE executes by pattern equality. Identical cards are interchangeable, so label matching slots as candidates.
    static String slots(Object provider, IPatternDetails pattern) {
        try {
            appeng.api.inventories.InternalInventory inventory;
            if (provider instanceof PatternProviderLogic logic) inventory = logic.getPatternInv();
            else if (provider.getClass().getName().equals("net.pedroksl.advanced_ae.common.logic.AdvPatternProviderLogic"))
                inventory = (appeng.api.inventories.InternalInventory) MachineReflection.call(provider, "getPatternInv");
            else return "";
            var card = pattern.getDefinition();
            if (card == null || inventory.size() > 128) return "";
            var matches = new java.util.StringJoiner(",", " 匹配样板槽=[", "]").setEmptyValue("");
            for (int i = 0; i < inventory.size(); i++)
                if (card.matches(inventory.getStackInSlot(i))) matches.add(Integer.toString(i + 1));
            return matches.toString();
        } catch (RuntimeException | LinkageError ignored) { return ""; }
    }

    private static void configuration(StringBuilder out, IConfigManager config) {
        out.append(" 合成锁=").append(config.getSetting(Settings.LOCK_CRAFTING_MODE))
                .append(" 样板终端可见=").append(config.getSetting(Settings.PATTERN_ACCESS_TERMINAL));
        for (var setting : config.getSettings()) {
            if (setting == Settings.BLOCKING_MODE || setting == Settings.LOCK_CRAFTING_MODE
                    || setting == Settings.PATTERN_ACCESS_TERMINAL) continue;
            out.append(' ').append(clean(setting.getName())).append('=').append(config.getSetting(setting).name());
        }
    }

    static String provider(Object provider) {
        if (provider == null) return "未公开";
        var out = new StringBuilder(provider.getClass().getSimpleName());
        try {
            if (provider instanceof SpatialCraftingEngine engine) {
                var capacity = engine.capacity();
                out.append(" 空间阵列 ").append(location(engine.host(), null)).append(" 并行=").append(capacity.parallel())
                        .append(" 装配单元=").append(capacity.assemblers()).append(" 样板容量=").append(capacity.slots());
            } else if (provider instanceof PatternProviderLogic logic) {
                var host = ((PatternProviderLogicAccessor) logic).ae2ts$getHost();
                var be = host.getBlockEntity();
                out.append(" ").append(location(be, null));
                if (host instanceof IPart part)
                    out.append(" 部件=").append(BuiltInRegistries.ITEM.getKey(part.getPartItem().asItem()));
                out.append(" 输出面=").append(host.getTargets()).append(" 优先级=").append(logic.getPriority())
                        .append(" 阻挡=").append(logic.isBlocking());
                configuration(out, logic.getConfigManager());
                optional(out, logic);
                if (logic instanceof ConjugatePatternProviderLogic conjugate) {
                    out.append(" 巨构内置=").append(conjugate.factoryMode()).append(" 网络桥=").append(conjugate.isNetworkBridge())
                            .append(" 机器标记=").append(key(AEItemKey.of(conjugate.getMachineMarker().getStackInSlot(0))));
                }
                if (be.getClass().getName().startsWith("com.moakiee.ae2lt.")) optional(out, be);
            } else if (provider.getClass().getName().equals("net.pedroksl.advanced_ae.common.logic.AdvPatternProviderLogic")) {
                var host = MachineReflection.get(provider, "host");
                out.append(" ").append(location(advancedHost(provider), null))
                        .append(" 输出面=").append(MachineReflection.call(host, "getTargets"))
                        .append(" 优先级=").append(MachineReflection.call(provider, "getPriority"))
                        .append(" 阻挡=").append(MachineReflection.call(provider, "isBlocking"));
                configuration(out, (IConfigManager) MachineReflection.call(provider, "getConfigManager"));
            } else if (provider instanceof BlockEntity be) {
                out.append(' ').append(location(be, null));
            } else out.append('#').append(Integer.toHexString(System.identityHashCode(provider))).append(" 位置与设置未公开");
        } catch (RuntimeException | LinkageError unsupported) { out.append(" 部分设置不可用"); }
        return out.toString();
    }

    // Resolve optional public, read-only switches once per runtime class, including mixin-added settings.
    private static final ClassValue<List<java.lang.reflect.Method>> GETTERS = new ClassValue<>() {
        @Override protected List<java.lang.reflect.Method> computeValue(Class<?> type) {
            var getters = new java.util.ArrayList<java.lang.reflect.Method>();
            for (String name : List.of("eap$getProviderSmartDoublingLimit", "eap$allowScaling", "eap$getMultiplierLimit",
                    "getProviderMode", "getReturnMode", "getBlockingMode", "getWirelessDispatchMode", "getWirelessSpeedMode",
                    "getMachineParallelism", "isAutoReturn", "isMachineAdaptationEnabled", "isFilteredImport", "isAdaptiveBatchEnabled")) {
                try { getters.add(type.getMethod(name)); } catch (NoSuchMethodException ignored) {}
            }
            return getters;
        }
    };

    private static void optional(StringBuilder out, Object target) {
        for (var method : GETTERS.get(target.getClass())) {
            try {
                var label = switch (method.getName()) {
                    case "eap$getProviderSmartDoublingLimit" -> "供应器倍增上限";
                    case "eap$allowScaling" -> "样板允许倍增";
                    case "eap$getMultiplierLimit" -> "样板倍增上限";
                    default -> method.getName();
                };
                out.append(' ').append(label).append('=').append(clean(String.valueOf(method.invoke(target))));
            } catch (ReflectiveOperationException ignored) {}
        }
    }

    @SuppressWarnings("unchecked")
    static String pattern(IPatternDetails pattern) {
        var out = new StringBuilder(pattern.getClass().getSimpleName());
        try {
            var definition = pattern.getDefinition();
            out.append(" 编码=").append(key(definition)).append(" 样板=").append(Integer.toHexString(pattern.hashCode()));
            optional(out, pattern);
            if (pattern instanceof AEProcessingPattern processing) {
                stacks(out, "输入", processing.getSparseInputs());
                stacks(out, "输出", processing.getSparseOutputs());
            } else if (pattern.getClass().getName().equals("net.pedroksl.advanced_ae.common.patterns.AdvProcessingPattern")) {
                stacks(out, "输入", (List<GenericStack>) MachineReflection.call(pattern, "getSparseInputs"));
                stacks(out, "输出", (List<GenericStack>) MachineReflection.call(pattern, "getSparseOutputs"));
                var faces = (java.util.Map<AEKey, Direction>) MachineReflection.call(pattern, "getDirectionMap");
                if (faces != null) for (var e : faces.entrySet()) {
                    if (out.length() > 7900) { out.append(" …定向截断"); break; }
                    out.append(" 定向输入=").append(key(e.getKey())).append("→").append(e.getValue());
                }
            } else if (pattern instanceof AECraftingPattern crafting) {
                var encoded = definition.get(AEComponents.ENCODED_CRAFTING_PATTERN);
                if (encoded != null) out.append(" 配方=").append(encoded.recipeId());
                out.append(" 允许替代=").append(crafting.canSubstitute()).append(" 流体替代=").append(crafting.canSubstituteFluids());
                stacks(out, "输入", crafting.getSparseInputs());
                stacks(out, "输出", crafting.getSparseOutputs());
            } else {
                if (pattern instanceof AESmithingTablePattern smith)
                    out.append(" 配方=").append(smith.getRecipeId()).append(" 允许替代=").append(smith.canSubstitute());
                if (pattern instanceof AEStonecuttingPattern stone)
                    out.append(" 配方=").append(stone.getRecipeId()).append(" 允许替代=").append(stone.canSubstitute());
                int slot = 0;
                for (var input : pattern.getInputs()) {
                    if (out.length() > 7000 || slot >= 128) { out.append(" …输入截断"); break; }
                    out.append(" 输入").append(++slot).append(" 倍率=").append(input.getMultiplier());
                    stacks(out, "候选", java.util.Arrays.asList(input.getPossibleInputs()));
                }
                stacks(out, "输出", pattern.getOutputs());
                if (pattern.getClass().getName().startsWith("com.moakiee.ae2lt.overload.")) {
                    var view = pattern.getClass().getMethod("overloadPatternDetailsView").invoke(pattern);
                    for (String group : List.of("inputs", "outputs")) {
                        for (var entry : (List<?>) view.getClass().getMethod(group).invoke(view)) {
                            if (out.length() > 7900) { out.append(" …匹配设置截断"); break; }
                            out.append(' ').append(group).append('[').append(1 + (int) entry.getClass().getMethod("slotIndex").invoke(entry))
                                    .append("]匹配=").append(entry.getClass().getMethod("matchMode").invoke(entry));
                            if (group.equals("outputs")) out.append(" 主产物=").append(entry.getClass().getMethod("primaryOutput").invoke(entry));
                        }
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unsupported) { out.append(" 部分设置不可用"); }
        return out.toString();
    }

    private static void stacks(StringBuilder out, String label, List<GenericStack> stacks) {
        out.append(' ').append(label).append("=[");
        int slot = 0;
        for (var stack : stacks) {
            if (slot >= 128 || out.length() > 7900) { out.append("…截断"); break; }
            slot++;
            if (stack != null) out.append(slot).append('=').append(key(stack.what())).append('×').append(stack.amount()).append(' ');
        }
        out.append(']');
    }
}
