package org.ae2ts.ae2ts.dimension;
import java.util.*;
import java.lang.ref.WeakReference;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.me.storage.NetworkStorage;
/** Resource energy (e.g. Applied Flux FE) must obey the same restriction as cable energy. */
public final class CollapseEnergyStorage {
 private static final Map<NetworkStorage,Set<IGridNode>> NODES=new WeakHashMap<>();
 public static void add(NetworkStorage s,IGridNode n){if(CollapseRules.inside(n.getLevel()))NODES.computeIfAbsent(s,k->Collections.newSetFromMap(new WeakHashMap<>())).add(n);}
 public static void remove(NetworkStorage s,IGridNode n){var nodes=NODES.get(s);if(nodes!=null)nodes.remove(n);}
 public static boolean blocked(NetworkStorage storage,AEKey key,IActionSource source){
  if(key==null)return false;
  String type=key.getType().getId().toString();
  if(!type.equals("appflux:flux")&&!type.equals("appflux:energy")&&!key.getClass().getName().equals("com.glodblock.github.appflux.common.me.key.FluxKey"))return false;
  var nodes=NODES.get(storage);if(nodes!=null&&!nodes.isEmpty())return true;
  return source.player().map(p->CollapseRules.inside(p.level())).orElse(false)
      ||source.machine().map(m->m.getActionableNode()).map(n->CollapseRules.inside(n.getLevel())).orElse(false);
 }
 private CollapseEnergyStorage(){}
}
