from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/crafting/amount/ExactJobStatus.java');s=p.read_text().replace('job.pending(key),true)','job.pending(key),false)');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/crafting/amount/ExactStatusEntry.java');s=p.read_text();s=s.replace('''        int group=Integer.compare(statusGroup(this),statusGroup(e));
        if(group!=0)return group;
        if(fixedOrder&&e.fixedOrder)return Long.compare(getSerial(),e.getSerial());''','''        if(fixedOrder&&e.fixedOrder){
            int group=Integer.compare(statusGroup(this),statusGroup(e));
            return group!=0?group:Long.compare(getSerial(),e.getSerial());
        }
        // Native comparator: active + pending descending, then stored descending.
        // Exact arithmetic preserves the same rule for quantities beyond long.''');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/mixin/ExactStatusTableMixin.java');s=p.read_text().replace('if (entry.getActiveAmount() > 0) {','if (entry instanceof ExactStatusEntry e && e.fixedOrder && entry.getActiveAmount() > 0) {');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/mixin/ExactStatusMenuMixin.java');s=p.read_text().replace('if(job==ae2ts$lastExact&&suspended==ae2ts$lastSuspended&&tick>=ae2ts$lastStatusTick&&tick-ae2ts$lastStatusTick<5)return;','if(job.internalSettlement&&job==ae2ts$lastExact&&suspended==ae2ts$lastSuspended&&tick>=ae2ts$lastStatusTick&&tick-ae2ts$lastStatusTick<5)return;');p.write_text(s)
