package org.ae2ts.ae2ts.terminal;
import appeng.api.networking.IGridNode;
import appeng.api.storage.MEStorage;
import java.util.*;
public interface TerminalStorageView {
 record Provider(IGridNode node,List<MEStorage> inventories){}
 List<Provider> ae2ts$storageProviders();
 interface Mounts {List<MEStorage> ae2ts$mounted();}
}
