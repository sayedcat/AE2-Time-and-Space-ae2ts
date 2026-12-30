package org.ae2ts.ae2ts.mixin;

import java.util.Set;
import net.minecraft.core.Direction;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.api.crafting.IPatternDetails;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = PatternProviderLogic.class, remap = false)
public interface PatternProviderLogicAccessor {
    @Accessor("host") PatternProviderLogicHost ae2ts$getHost();
    @Invoker("getActiveSides") Set<Direction> ae2ts$getActiveSides();
    @Invoker("findAdapter") appeng.helpers.patternprovider.PatternProviderTarget ae2ts$findAdapter(Direction side);
    @Invoker("onPushPatternSuccess") void ae2ts$onPushPatternSuccess(IPatternDetails pattern);
    @Invoker("onStackReturnedToNetwork") void ae2ts$returned(appeng.api.stacks.GenericStack stack);
    @Invoker("hasWorkToDo") boolean ae2ts$hasWorkToDo();
    @Invoker("doWork") boolean ae2ts$doWork();
    @Accessor("sendList") java.util.List<appeng.api.stacks.GenericStack> ae2ts$getSendList();
    @Accessor("sendDirection") Direction ae2ts$getSendDirection();
    @Accessor("sendDirection") void ae2ts$setSendDirection(Direction direction);
}
