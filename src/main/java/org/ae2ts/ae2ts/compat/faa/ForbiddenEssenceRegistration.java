package org.ae2ts.ae2ts.compat.faa;

import appeng.api.behaviors.ExternalStorageStrategy;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

public final class ForbiddenEssenceRegistration {
    public static void register(IEventBus bus){bus.addListener(ForbiddenEssenceRegistration::setup);}
    private static void setup(FMLCommonSetupEvent event){event.enqueueWork(()->ExternalStorageStrategy.register(EssenceKeyType.INSTANCE,(level,pos,side)->(extractable,callback)->{
        if(!level.hasChunkAt(pos))return null;var be=level.getBlockEntity(pos);if(!ForbiddenEssenceStorage.supported(be))return null;
        var result=new ForbiddenEssenceStorage(be);result.setExtractableOnly(extractable);result.setChangeListener(callback);return result;
    }));}
}
