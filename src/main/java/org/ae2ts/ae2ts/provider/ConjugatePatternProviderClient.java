package org.ae2ts.ae2ts.provider;

import appeng.init.client.InitScreens;
import appeng.menu.implementations.PatternProviderMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class ConjugatePatternProviderClient {
    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        InitScreens.<org.ae2ts.ae2ts.compat.magic.TimeMagicMenu,org.ae2ts.ae2ts.compat.magic.TimeMagicScreen>register(event,
                org.ae2ts.ae2ts.compat.magic.TimeMagicRegistration.MENU.get(),org.ae2ts.ae2ts.compat.magic.TimeMagicScreen::new,
                "/screens/ae2ts/time_magic.json");
        InitScreens.<org.ae2ts.ae2ts.compat.mystical.TimeAltarMenu,org.ae2ts.ae2ts.compat.mystical.TimeAltarScreen>register(event,
                org.ae2ts.ae2ts.compat.mystical.TimeAltarRegistration.MENU.get(),org.ae2ts.ae2ts.compat.mystical.TimeAltarScreen::new,
                "/screens/ae2ts/time_altar.json");
        InitScreens.<org.ae2ts.ae2ts.compat.draconic.TimeFusionMenu,org.ae2ts.ae2ts.compat.draconic.TimeFusionScreen>register(event,
                org.ae2ts.ae2ts.compat.draconic.TimeFusionRegistration.MENU.get(),org.ae2ts.ae2ts.compat.draconic.TimeFusionScreen::new,
                "/screens/ae2ts/time_fusion_core.json");
        InitScreens.<org.ae2ts.ae2ts.compat.faa.TimeForgePatternMenu,org.ae2ts.ae2ts.compat.faa.TimeForgePatternScreen>register(event,
                org.ae2ts.ae2ts.compat.faa.TimeForgeRegistration.MENU.get(),org.ae2ts.ae2ts.compat.faa.TimeForgePatternScreen::new,
                "/screens/ae2ts/time_forge_patterns.json");
        InitScreens.<org.ae2ts.ae2ts.compat.create.TimeCrafterMenu,org.ae2ts.ae2ts.compat.create.TimeCrafterScreen>register(event,
                org.ae2ts.ae2ts.compat.create.TimeCrafterRegistration.MENU.get(),org.ae2ts.ae2ts.compat.create.TimeCrafterScreen::new,
                "/screens/ae2ts/time_mechanical_crafter.json");
        InitScreens.<ConjugatePatternProviderMenu, ConjugatePatternProviderScreen>register(event,
                ConjugatePatternProviderRegistration.MENU.get(),
                ConjugatePatternProviderScreen::new, "/screens/ae2ts/conjugate_pattern_provider.json");
        InitScreens.<ExtendedConjugatePatternProviderMenu, ExtendedConjugatePatternProviderScreen>register(event,
                ConjugatePatternProviderRegistration.EXTENDED_MENU.get(),
                ExtendedConjugatePatternProviderScreen::new, "/screens/ae2ts/extended_conjugate_pattern_provider.json");
    }

    private ConjugatePatternProviderClient() {}
}
