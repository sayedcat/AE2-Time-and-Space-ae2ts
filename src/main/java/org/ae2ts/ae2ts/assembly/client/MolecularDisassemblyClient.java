package org.ae2ts.ae2ts.assembly.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.assembly.MolecularDisassemblyRegistration;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class MolecularDisassemblyClient {
    @SubscribeEvent public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(MolecularDisassemblyRegistration.MENU.get(), MolecularDisassemblyScreen::new);
    }
    private MolecularDisassemblyClient() {}
}
