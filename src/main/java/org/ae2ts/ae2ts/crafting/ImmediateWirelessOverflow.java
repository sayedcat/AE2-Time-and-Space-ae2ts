package org.ae2ts.ae2ts.crafting;

import java.util.ArrayList;
import java.util.List;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.helpers.patternprovider.PatternProviderLogic;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.mixin.PatternProviderLogicAccessor;

final class ImmediateWirelessOverflow {
    final PatternProviderLogic provider;
    private final BlockEntity target;

    ImmediateWirelessOverflow(PatternProviderLogic provider, BlockEntity target) {
        this.provider = provider;
        this.target = target;
    }

    static ImmediateWirelessOverflow find(PatternProviderLogic provider, BlockEntity target) {
        return new ImmediateWirelessOverflow(provider,target);
    }

    private boolean wireless() {
        return provider.getClass().getName().equals("com.moakiee.ae2lt.logic.OverloadedPatternProviderLogic")
                && MachineReflection.call(host(),"getProviderMode").toString().equals("WIRELESS");
    }

    private boolean adjacentDestination() {
        var direction=((PatternProviderLogicAccessor)provider).ae2ts$getSendDirection();
        return direction!=null && host().getLevel()==target.getLevel()
                && host().getBlockPos().relative(direction).equals(target.getBlockPos());
    }

    BlockEntity host() { return ((PatternProviderLogicAccessor)provider).ae2ts$getHost().getBlockEntity(); }

    private Object queue() { return MachineReflection.get(provider,"wirelessOverflow"); }

    private List<Object> connections() {
        var result = new ArrayList<Object>();
        for (var connection : (java.util.Set<?>)MachineReflection.call(queue(),"connections")) {
            if (target.getLevel().dimension().equals(MachineReflection.call(connection,"dimension"))
                    && target.getBlockPos().equals(MachineReflection.call(connection,"pos"))) result.add(connection);
        }
        return result;
    }

    KeyCounter contents() {
        var result = new KeyCounter();
        if (provider instanceof org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic conjugate)
            result.addAll(conjugate.pendingFor(target));
        if (!wireless()) {
            if (adjacentDestination()) for (var stack : ((PatternProviderLogicAccessor)provider).ae2ts$getSendList())
                result.add(stack.what(),stack.amount());
            return result;
        }
        var queue = queue();
        for (var connection : connections()) {
            var bucket = MachineReflection.call(queue,"get",connection);
            if (!(boolean)MachineReflection.get(bucket,"compactMode")) {
                var fallback = MachineReflection.get(bucket,"fallback");
                for (var entry : (List<?>)MachineReflection.call(fallback,"snapshot")) {
                    var stack = (GenericStack)MachineReflection.call(entry,"stack");
                    if (stack.amount() <= 0) throw new IllegalStateException("Invalid wireless overflow amount");
                    result.add(stack.what(),stack.amount());
                }
            } else {
                int patternId = Short.toUnsignedInt(((Number)MachineReflection.get(bucket,"patternId")).shortValue());
                var pattern = (IPatternDetails)MachineReflection.call(queue,"pattern",patternId);
                if (pattern == null) throw new IllegalStateException("Missing wireless overflow pattern");
                int first = ((Number)MachineReflection.get(bucket,"stuckIndex")).intValue();
                if (first < 0 || first >= pattern.getInputs().length) throw new IllegalStateException("Invalid wireless overflow index");
                for (int i = first; i < pattern.getInputs().length; i++) {
                    var input = pattern.getInputs()[i];
                    var possible = input.getPossibleInputs();
                    if (possible.length != 1) throw new IllegalStateException("Ambiguous wireless overflow ingredient");
                    long amount = i == first ? ((Number)MachineReflection.get(bucket,"remaining")).longValue()
                            : Math.multiplyExact(possible[0].amount(),input.getMultiplier());
                    if (amount <= 0) throw new IllegalStateException("Invalid compact overflow amount");
                    result.add(possible[0].what(),amount);
                }
            }
        }
        return result;
    }

    void clear() {
        if (provider instanceof org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic conjugate) {
            conjugate.clearPendingFor(target);
        }
        if (!wireless()) {
            if (adjacentDestination()) {
                var accessor=(PatternProviderLogicAccessor)provider;
                accessor.ae2ts$getSendList().clear();accessor.ae2ts$setSendDirection(null);
                host().setChanged();
            }
            return;
        }
        var queue = queue();
        for (var connection : connections()) MachineReflection.call(queue,"remove",connection);
        MachineReflection.call(provider,"onPersistentStateChanged");
    }
}
