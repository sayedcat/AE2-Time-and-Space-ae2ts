package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.me.common.Repo;
import appeng.client.gui.me.search.RepoSearch;
import appeng.client.gui.widgets.ISortSource;
import appeng.menu.me.common.GridInventoryEntry;
import appeng.util.prioritylist.IPartitionList;
import com.google.common.collect.BiMap;
import org.ae2ts.ae2ts.terminal.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.ArrayList;

@Mixin(value=Repo.class,remap=false)
public abstract class TerminalRepoMixin implements GroupedTerminalRepo {
    @Shadow @Final private BiMap<Long,GridInventoryEntry> entries;
    @Shadow @Final private ArrayList<GridInventoryEntry> view;
    @Shadow @Final private ArrayList<GridInventoryEntry> pinnedRow;
    @Shadow @Final private ISortSource sortSrc;
    @Shadow @Final private RepoSearch search;
    @Shadow private IPartitionList partitionList;
    @Shadow private int rowSize;
    @Shadow private boolean paused;
    @Shadow private Runnable updateViewListener;
    @Unique private final TerminalGroups ae2ts$groups=new TerminalGroups();
    @Unique private long ae2ts$partitionRevision=-1;
    @Unique private long ae2ts$viewRevision;
    @Unique private int ae2ts$previousRowSize=-1;

    @Inject(method="updateView",at=@At("HEAD"),cancellable=true)
    private void ae2ts$groupBeforeSorting(CallbackInfo ci) {
        boolean changed=ae2ts$partitionRevision!=ae2ts$partitions().revision()||ae2ts$previousRowSize!=rowSize;
        ae2ts$previousRowSize=rowSize;
        ae2ts$viewRevision++;
        ae2ts$partitionRevision=ae2ts$partitions().revision();
        ae2ts$groups.rebuild(entries.values(),view,pinnedRow,sortSrc,search,partitionList,rowSize,paused&&!changed);
        if(updateViewListener!=null)updateViewListener.run();
        ci.cancel();
    }

    @Override public boolean ae2ts$toggleGroup(GridInventoryEntry entry) {
        if(!ae2ts$groups.toggle(entry))return false;
        // Explicit expansion is allowed to rearrange rows even while Shift freezes normal updates.
        ae2ts$groups.rebuild(entries.values(),view,pinnedRow,sortSrc,search,partitionList,rowSize,false);
        if(updateViewListener!=null)updateViewListener.run();
        return true;
    }

    @Override public void ae2ts$refreshPartitions(){((Repo)(Object)this).updateView();}
    @Override public long ae2ts$viewRevision(){return ae2ts$viewRevision;}
    @Override public TerminalPartitions ae2ts$partitions(){return ae2ts$groups.preferences();}
    @Override public void ae2ts$setPartitions(TerminalPartitions value){ae2ts$groups.preferences(value);ae2ts$partitionRevision=-1;ae2ts$refreshPartitions();}
}
