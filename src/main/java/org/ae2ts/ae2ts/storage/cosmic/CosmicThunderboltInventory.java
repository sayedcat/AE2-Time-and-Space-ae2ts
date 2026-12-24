package org.ae2ts.ae2ts.storage.cosmic;

import java.math.BigInteger;
import java.util.Map;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.storage.cells.ISaveProvider;
import net.minecraft.world.item.ItemStack;

public final class CosmicThunderboltInventory extends CosmicCellInventory implements com.moakiee.thunderbolt.api.storage.BigMEStorage {
    public CosmicThunderboltInventory(ItemStack stack,ISaveProvider host){super(stack,host);}
    @Override public BigInteger insertBig(AEKey key,BigInteger amount,Actionable action,IActionSource source){return insertExact(key,amount,action,source);}
    @Override public BigInteger extractBig(AEKey key,BigInteger amount,Actionable action,IActionSource source){return extractExact(key,amount,action,source);}
    @Override public Map<AEKey,BigInteger> snapshotBig(IActionSource source){return exactSnapshot();}
}
