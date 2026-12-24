from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/mixin/BrainDamageAdmissionMixin.java');p.write_text('''package org.ae2ts.ae2ts.mixin;
@org.spongepowered.asm.mixin.Mixin(value=appeng.crafting.execution.CraftingCpuLogic.class,remap=false)
public abstract class BrainDamageAdmissionMixin {
 @org.spongepowered.asm.mixin.injection.Inject(method="trySubmitJob",at=@org.spongepowered.asm.mixin.injection.At("HEAD"),cancellable=true)
 private void reject(appeng.api.networking.IGrid grid,appeng.api.networking.crafting.ICraftingPlan plan,appeng.api.networking.security.IActionSource source,appeng.api.networking.crafting.ICraftingRequester requester,org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<appeng.api.networking.crafting.ICraftingSubmitResult> cir){
  var cpu=((CraftingCpuLogicAccessor)this).ae2ts$getCluster();
  if(cpu instanceof org.ae2ts.ae2ts.BrainCpuBridge bridge&&bridge.ae2ts$getHost()!=null&&bridge.ae2ts$getHost().damageBusy())cir.setReturnValue(appeng.crafting.execution.CraftingSubmitResult.CPU_BUSY);
 }
}
''')
p=Path('src/main/resources/ae2ts.mixins.json');s=p.read_text().replace('"mixins": [','"mixins": [\n    "BrainDamageAdmissionMixin",');p.write_text(s)
p=Path('src/test/java/org/ae2ts/ae2ts/BrainInterfaceGameTests.java');s=p.read_text(encoding='utf-8');needle='            h.assertTrue(BrainInterfaceManager.hasImplant(player), "Install must succeed before restart");';s=s.replace(needle,needle+'''
            var damageCpu=BrainInterfaceManager.damageCpu(player);
            h.assertFalse(damageCpu.absorbDamage(513),"Over-capacity damage cannot be converted");
            h.assertTrue(damageCpu.absorbDamage(1)&&damageCpu.damageBytes()==1048576&&damageCpu.cluster.isBusy(),"One damage reserves one MiB and blocks CPU");
            h.assertFalse(damageCpu.absorbDamage(1),"Busy damage task cannot absorb another hit");
            // Restore the existing idle restart fixture after checking the persistent damage record.
            var damageSave=player.getPersistentData().getCompound("Ae2tsBrainImplant").getCompound("Cpu");
            h.assertTrue(damageSave.getLong("BrainDamageTicks")==158876,"Damage duration follows ceil(bytes*5/33) ticks");
            org.ae2ts.ae2ts.crafting.MachineReflection.set(damageCpu,"damageTicks",0L);
            org.ae2ts.ae2ts.crafting.MachineReflection.set(damageCpu,"damageBytes",0L);damageCpu.save();
''');p.write_text(s,encoding='utf-8')
