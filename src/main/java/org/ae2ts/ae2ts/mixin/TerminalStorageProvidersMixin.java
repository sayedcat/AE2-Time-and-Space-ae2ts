package org.ae2ts.ae2ts.mixin;
import appeng.api.networking.IGridNode;
import appeng.me.service.StorageService;
import java.util.*;
import org.ae2ts.ae2ts.terminal.TerminalStorageView;
import org.spongepowered.asm.mixin.*;
@Mixin(StorageService.class)
public abstract class TerminalStorageProvidersMixin implements TerminalStorageView {
 @Shadow @Final private Map<IGridNode,?> nodeProviders;
 public List<Provider> ae2ts$storageProviders(){var result=new ArrayList<Provider>();
  for(var entry:nodeProviders.entrySet())if(entry.getValue() instanceof TerminalStorageView.Mounts mounts){var inventories=mounts.ae2ts$mounted();if(!inventories.isEmpty())result.add(new Provider(entry.getKey(),inventories));}
  return result;
 }
}
