from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/mixin')
(p/'SpacetimeControllerValidationMixin.java').write_text('''package org.ae2ts.ae2ts.mixin;
import java.util.*;
import appeng.blockentity.networking.ControllerBlockEntity;
import appeng.api.networking.pathing.ControllerState;
import org.ae2ts.ae2ts.block.SpacetimeControllerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(appeng.me.pathfinding.ControllerValidator.class)
public abstract class SpacetimeControllerValidationMixin {
 private static final ThreadLocal<Boolean> REENTER=ThreadLocal.withInitial(()->false);
 @Inject(method="calculateState",at=@At("HEAD"),cancellable=true)
 private static void validate(Collection<ControllerBlockEntity> all,CallbackInfoReturnable<ControllerState> cir){
  if(REENTER.get()||all.stream().noneMatch(c->c instanceof SpacetimeControllerEntity))return;
  REENTER.set(true);
  try{
   all.forEach(c->{if(c instanceof SpacetimeControllerEntity s)s.fallback(false);});
   var state=appeng.me.pathfinding.ControllerValidator.calculateState(all);
   if(state==ControllerState.CONTROLLER_CONFLICT){
    all.forEach(c->{if(c instanceof SpacetimeControllerEntity s)s.fallback(true);});
    state=appeng.me.pathfinding.ControllerValidator.calculateState(all.stream().filter(c->!(c instanceof SpacetimeControllerEntity)).toList());
   }
   cir.setReturnValue(state);
  }finally{REENTER.remove();}
 }
 @Inject(method="visitNode",at=@At("HEAD"),cancellable=true)
 private void skip(appeng.api.networking.IGridNode n,CallbackInfoReturnable<Boolean> cir){if(n.getOwner() instanceof SpacetimeControllerEntity s&&s.fallback())cir.setReturnValue(false);}
}
''')
(p/'SpacetimeControllerPathMixin.java').write_text('''package org.ae2ts.ae2ts.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.ae2ts.ae2ts.block.SpacetimeControllerEntity;
@Mixin(appeng.me.pathfinding.PathingCalculation.class)
public abstract class SpacetimeControllerPathMixin {
 @ModifyExpressionValue(method={"<init>","propagateAssignments"},at=@At(value="INVOKE",target="Lappeng/api/networking/IGrid;getMachineNodes(Ljava/lang/Class;)Ljava/lang/Iterable;"))
 private Iterable<appeng.api.networking.IGridNode> controllers(Iterable<appeng.api.networking.IGridNode> nodes){
  var result=new java.util.ArrayList<appeng.api.networking.IGridNode>();for(var n:nodes)if(!(n.getOwner() instanceof SpacetimeControllerEntity s)||!s.fallback())result.add(n);return result;
 }
 @ModifyExpressionValue(method={"<init>","propagateAssignments"},at=@At(value="INSTANCEOF",target="appeng/blockentity/networking/ControllerBlockEntity"))
 private boolean owner(boolean original,@com.llamalad7.mixinextras.sugar.Local appeng.me.GridConnection gc,@com.llamalad7.mixinextras.sugar.Local appeng.api.networking.IGridNode node){return original&&(!(gc.getOtherSide(node).getOwner() instanceof SpacetimeControllerEntity s)||!s.fallback());}
}
''')
p=Path('src/main/resources/ae2ts.mixins.json');s=p.read_text().replace('"mixins": [','"mixins": [\n    "SpacetimeControllerValidationMixin",\n    "SpacetimeControllerPathMixin",');p.write_text(s)
# State properties inherited from the native controller; all visual variants use the approved texture.
p=Path('src/main/resources/assets/ae2ts/blockstates/spacetime_controller.json');p.write_text('{"multipart":[{"apply":{"model":"ae2ts:block/spacetime_controller"}}]}')
