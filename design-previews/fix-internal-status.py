from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/crafting/InternalCpuSettlement.java');s=p.read_text(encoding="utf-8");a=s.index('        for(int i=0;i<s.order.size();i++){',s.index('public static appeng.menu'));b=s.index('        return new appeng.menu',a);s=s[:a]+'''        for(int i=0;i<s.order.size();i++){
            var key=s.order.get(i);
            var stored=job.inventory.getOrDefault(key,ExactCount.ZERO);
            var active=job.waiting.getOrDefault(key,ExactCount.ZERO);
            var pending=job.pending(key);
            if(!stored.isZero()||!active.isZero()||!pending.isZero())
                entries.add(new ExactStatusEntry(i,key,stored,active,pending,true));
        }
'''+s[b:];s=s.replace('if(state.shown<state.order.size()){','if(false&&state.shown<state.order.size()){');# no cosmetic delay to actual delivery
s=s.replace('if(!reason.isEmpty())org.slf4j.LoggerFactory.getLogger(InternalCpuSettlement.class).info("Internal instant order {}: {}",owner,reason);','if(!reason.isEmpty())org.slf4j.LoggerFactory.getLogger(InternalCpuSettlement.class).info("Internal instant order {}: {}; remaining={}, tasks={}, waiting={}, heldOutput={}",owner,reason,job.remaining.display(),job.tasks.size(),job.waiting,job.inventory.getOrDefault(job.output,ExactCount.ZERO).display());');p.write_text(s,encoding="utf-8")
# Remove dead presentation-only completion branch, keep one completion sound.
s=p.read_text(encoding="utf-8");a=s.index('        if(done){');b=s.index('        job.revision++;',a);s=s[:a]+'''        if(done){
            if(cpu.level() instanceof net.minecraft.server.level.ServerLevel level)
                for(var player:level.players())if(player.containerMenu instanceof appeng.menu.me.crafting.CraftingCPUMenu menu
                        &&((SelectedCraftingCpu)menu).ae2ts$getSelectedCraftingCpu()==cpu.cpu)
                    player.playNotifySound(net.minecraft.sounds.SoundEvents.UI_TOAST_IN,net.minecraft.sounds.SoundSource.PLAYERS,.5f,1.0f);
            job.finishInternal(cpu.logic);return;
        }
'''+s[b:];p.write_text(s,encoding="utf-8")
