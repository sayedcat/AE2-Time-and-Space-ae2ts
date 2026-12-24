from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/crafting/amount/ExactCpuJob.java');s=p.read_text(encoding='utf-8');needle='    public long revision;';s=s.replace(needle,needle+'''
    private final Map<AEKey,Long> statusSerials=new LinkedHashMap<>();
    /** Stable for the lifetime of this order, even when a key temporarily leaves the inventory. */
    public long statusSerial(AEKey key){return statusSerials.computeIfAbsent(key,k->(long)statusSerials.size());}
''');p.write_text(s,encoding='utf-8')
p=Path('src/main/java/org/ae2ts/ae2ts/crafting/amount/ExactJobStatus.java');s=p.read_text();s=s.replace('var entries=new ArrayList<CraftingStatusEntry>();long serial=0;','var entries=new ArrayList<CraftingStatusEntry>();').replace('new ExactStatusEntry(serial++,key,','new ExactStatusEntry(job.statusSerial(key),key,').replace('job.pending(key)));','job.pending(key),true));');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/mixin/ExactStatusMenuMixin.java');s=p.read_text();s=s.replace('&&tick>=ae2ts$lastStatusTick&&tick-ae2ts$lastStatusTick<20)return;','&&tick>=ae2ts$lastStatusTick&&tick-ae2ts$lastStatusTick<20)return;\n        if(job==ae2ts$lastExact&&suspended==ae2ts$lastSuspended&&tick>=ae2ts$lastStatusTick&&tick-ae2ts$lastStatusTick<5)return;');p.write_text(s)
