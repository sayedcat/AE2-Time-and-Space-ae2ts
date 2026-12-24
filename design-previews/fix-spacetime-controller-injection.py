from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/mixin/SpacetimeControllerPathMixin.java');s=p.read_text();a=s.index(' @ModifyExpressionValue(method={"<init>","propagateAssignments"},at=@At(value="INSTANCEOF"');s=s[:a]+''' @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method={"<init>","propagateAssignments"},at=@At(value="INSTANCEOF",target="appeng/blockentity/networking/ControllerBlockEntity"))
 private boolean owner(Object owner,com.llamalad7.mixinextras.injector.wrapoperation.Operation<Boolean> original){return original.call(owner)&&(!(owner instanceof SpacetimeControllerEntity s)||!s.fallback());}
}
''';# WrapOperation supports INSTANCEOF via CONSTANT? use redirect standard INSTANCEOF unsupported; MixinExtras uses INSTANCEOF via CONSTANT classValue? replace with owner getOwner wrapper instead
s=s[:s.index(' @com.llamalad7')]+''' @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method={"<init>","propagateAssignments"},at=@At(value="INVOKE",target="Lappeng/api/networking/IGridNode;getOwner()Ljava/lang/Object;"))
 private Object owner(appeng.api.networking.IGridNode node,com.llamalad7.mixinextras.injector.wrapoperation.Operation<Object> original){Object owner=original.call(node);return owner instanceof SpacetimeControllerEntity s&&s.fallback()?node:owner;}
}
''';p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/mixin/SpacetimeControllerNodeMixin.java');s=p.read_text();a=s.index(' @com.llamalad7');s=s[:a]+''' @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="setControllerRoute",at=@At(value="INVOKE",target="Lappeng/me/GridNode;getOwner()Ljava/lang/Object;"))
 private Object parent(appeng.me.GridNode node,com.llamalad7.mixinextras.injector.wrapoperation.Operation<Object> original){Object owner=original.call(node);return owner instanceof SpacetimeControllerEntity s&&s.fallback()?node:owner;}
}
''';p.write_text(s)
