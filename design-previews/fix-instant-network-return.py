from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/crafting/InternalCpuSettlement.java');s=p.read_text(encoding='utf-8');needle='        ImmediateExecution.recallChambers(cpu);';s=s.replace(needle,needle+'''
        // A completed external machine can return through ordinary ME storage rather than
        // the crafting insertion route. Reconcile only by transferring real network stock.
        for(var entry:new ArrayList<>(job.waiting.entrySet())){
            var key=entry.getKey();
            if(key.equals(job.output))continue;
            long offered=entry.getValue().transferAmount(Long.MAX_VALUE);
            var storage=cpu.grid().getStorageService().getInventory();
            long extracted=storage.extract(key,offered,Actionable.MODULATE,ExactCpuJob.source(cpu.logic));
            if(extracted<=0)continue;
            long accepted=job.insertOwned(cpu.logic,key,extracted,Actionable.MODULATE);
            if(accepted<extracted){
                long rest=extracted-accepted;
                long returned=storage.insert(key,rest,Actionable.MODULATE,ExactCpuJob.source(cpu.logic));
                if(returned<rest)ExactCpuJob.add(job.inventory,key,ExactCount.of(rest-returned));
            }
        }
''');s=s.replace('job.tasks.size(),job.waiting,job.inventory','job.tasks.size(),job.waiting.entrySet().stream().map(e->e.getKey()+"="+e.getValue().display()).toList(),job.inventory');p.write_text(s,encoding='utf-8')
