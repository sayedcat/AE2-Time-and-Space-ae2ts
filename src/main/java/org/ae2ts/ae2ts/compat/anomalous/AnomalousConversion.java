package org.ae2ts.ae2ts.compat.anomalous;

import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.api.networking.security.IActionSource;
import net.neoforged.fml.ModList;

public final class AnomalousConversion {
 public static boolean cropEnabled(){return ModList.get().isLoaded("appflux")&&ModList.get().isLoaded("mysticalagriculture");}
 public static boolean matches(AEKey key){return ModList.get().isLoaded("appflux")&&key instanceof AEItemKey item&&item.getItem()==Item.ModItem.ANOMALOUS_ESSENCE.get();}
 public static long insert(MEStorage network,long amount,Actionable mode,IActionSource source){
  long consumed=Math.min(amount,Long.MAX_VALUE/16384L);
  if(consumed>0&&mode==Actionable.MODULATE)network.insert(Flux.KEY,consumed*16384L,mode,source);
  return consumed;
 }
 private static final class Flux {static final AEKey KEY=com.glodblock.github.appflux.common.me.key.FluxKey.of(com.glodblock.github.appflux.common.me.key.type.EnergyType.FE);}
 private AnomalousConversion(){}
}
