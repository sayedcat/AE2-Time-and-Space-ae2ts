from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/BrainInterfaceManager.java');s=p.read_text(encoding='utf-8');s=s.replace('    private static void restore(ServerPlayer player) {','''    public static RuntimeCpu damageCpu(ServerPlayer player){restore(player);return LIVE.get(player.getUUID());}
    private static void restore(ServerPlayer player) {''');s=s.replace('            if (cpu != null) cpu.save();','            if (cpu != null) {cpu.tickDamage();cpu.save();}');s=s.replace('        private boolean loaded;','''        private boolean loaded;
        private long damageBytes,damageTicks;
        public long damageBytes(){return damageBytes;}
        public boolean damageBusy(){return damageTicks>0;}
        public boolean absorbDamage(float amount){
            if(!Float.isFinite(amount)||amount<=0||node==null||!node.isActive()||cluster.isBusy())return false;
            double bytes=Math.ceil((double)amount*1048576d);
            if(bytes>512L*1024*1024)return false;
            damageBytes=(long)bytes;damageTicks=(damageBytes*5+32)/33;save();return true;
        }
        private void tickDamage(){if(damageTicks>0&&node!=null&&node.isActive()){damageTicks--;if(damageTicks==0)damageBytes=0;}}
''');s=s.replace('if (record.contains("Cpu")) cluster.readFromNBT(record.getCompound("Cpu").copy(), player.registryAccess());','''if (record.contains("Cpu")) {
                    var saved=record.getCompound("Cpu");
                    damageBytes=Math.clamp(saved.getLong("BrainDamageBytes"),0,512L*1024*1024);
                    damageTicks=Math.max(0,saved.getLong("BrainDamageTicks"));
                    if(damageTicks==0)damageBytes=0;
                    cluster.readFromNBT(saved.copy(), player.registryAccess());
                }''');s=s.replace('            cluster.writeToNBT(data, player.registryAccess());','''            cluster.writeToNBT(data, player.registryAccess());
            data.putLong("BrainDamageBytes",damageBytes);data.putLong("BrainDamageTicks",damageTicks);''');p.write_text(s,encoding='utf-8')
p=Path('src/main/java/org/ae2ts/ae2ts/mixin/BrainCpuMixin.java');s=p.read_text();needle='    @Inject(method = "getNode"';i=s.index(needle);s=s[:i]+'''    @Inject(method="isBusy",at=@At("HEAD"),cancellable=true)
    private void damageBusy(CallbackInfoReturnable<Boolean> cir){if(ae2ts$host!=null&&ae2ts$host.damageBusy())cir.setReturnValue(true);}
'''+s[i:];s=s.replace('Component.translatable("cpu.ae2ts.ergonomic")','ae2ts$host.damageBusy()?Component.literal("人体工学 · 伤害转化（"+ae2ts$host.damageBytes()+" B）"):Component.translatable("cpu.ae2ts.ergonomic")');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/BrainDamageConversion.java');p.write_text('''package org.ae2ts.ae2ts;
@net.neoforged.fml.common.EventBusSubscriber(modid=Ae2ts.MOD_ID)
public final class BrainDamageConversion {
 @net.neoforged.bus.api.SubscribeEvent(priority=net.neoforged.bus.api.EventPriority.LOWEST)
 public static void damage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event){
  if(event.isCanceled()||!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)||!BrainInterfaceManager.hasImplant(player))return;
  var cpu=BrainInterfaceManager.damageCpu(player);if(cpu!=null&&cpu.absorbDamage(event.getAmount()))event.setCanceled(true);
 }
 private BrainDamageConversion(){}
}
''')
