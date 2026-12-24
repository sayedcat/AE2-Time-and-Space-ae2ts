package org.ae2ts.ae2ts.mixin;
import appeng.api.storage.MEStorage;
import java.util.*;
import org.ae2ts.ae2ts.terminal.TerminalStorageView;
import org.spongepowered.asm.mixin.*;
@Mixin(targets="appeng.me.service.StorageService$ProviderState")
public abstract class TerminalStorageMountsMixin implements TerminalStorageView.Mounts {
 @Shadow @Final private Set<MEStorage> inventories;
 @Shadow private boolean mounted;
 public List<MEStorage> ae2ts$mounted(){return mounted?List.copyOf(inventories):List.of();}
}
