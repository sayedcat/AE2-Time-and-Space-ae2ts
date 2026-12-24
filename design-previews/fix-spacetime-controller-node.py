from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/block/SpacetimeControllerEntity.java');s=p.read_text();a=s.index(' public void fallback(boolean value)');b=s.index(' private final IEnergyStorage',a);s=s[:a]+''' public void fallback(boolean value){fallback=value;}
'''+s[b:];s=s.replace('if(rejected==0){fe-=count;setChanged();}else if(rejected>0){throw new IllegalStateException("Unexpected partial local energy insertion");}','fe-=count;setChanged();');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/mixin/SpacetimeControllerNodeMixin.java');p.write_text('''package org.ae2ts.ae2ts.mixin;
import appeng.api.networking.GridFlags;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.ae2ts.ae2ts.block.SpacetimeControllerEntity;
@Mixin(appeng.me.GridNode.class)
public abstract class SpacetimeControllerNodeMixin {
 @Shadow @Final private java.util.EnumSet<GridFlags> flags;
 @Shadow public abstract Object getOwner();
 @Inject(method="getMaxChannels",at=@At("HEAD"))
 private void capacity(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Integer> cir){
  if(getOwner() instanceof SpacetimeControllerEntity s){if(s.fallback())flags.remove(GridFlags.CANNOT_CARRY);else flags.add(GridFlags.CANNOT_CARRY);}
 }
 @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method="setControllerRoute",at=@At(value="INSTANCEOF",target="appeng/blockentity/networking/ControllerBlockEntity"))
 private boolean parent(boolean original,@com.llamalad7.mixinextras.sugar.Local appeng.me.GridNode nodeParent){return original&&(!(nodeParent.getOwner() instanceof SpacetimeControllerEntity s)||!s.fallback());}
}
''')
p=Path('src/main/java/org/ae2ts/ae2ts/mixin/SpacetimeControllerGridMixin.java');p.write_text('''package org.ae2ts.ae2ts.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(appeng.me.Grid.class)
public abstract class SpacetimeControllerGridMixin {
 @Shadow @Final private com.google.common.collect.SetMultimap<Class<?>,appeng.api.networking.IGridNode> machines;
 @Inject(method="getMachineNodes",at=@At("HEAD"),cancellable=true)
 private void controllers(Class<?> type,CallbackInfoReturnable<Iterable<appeng.api.networking.IGridNode>> cir){
  if(type==appeng.blockentity.networking.ControllerBlockEntity.class){var nodes=new java.util.ArrayList<>(machines.get(type));nodes.addAll(machines.get(org.ae2ts.ae2ts.block.SpacetimeControllerEntity.class));cir.setReturnValue(nodes);}
 }
}
''')
p=Path('src/main/resources/ae2ts.mixins.json');s=p.read_text().replace('"SpacetimeControllerValidationMixin",','"SpacetimeControllerValidationMixin",\n    "SpacetimeControllerNodeMixin",\n    "SpacetimeControllerGridMixin",');p.write_text(s)
