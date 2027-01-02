package org.ae2ts.ae2ts;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlWriter;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.ModConfigSpec;

final class BrainInterfaceConfig {
    static final String FILE_NAME = "ae2ts-brain-interface-server.toml";
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    static final ModConfigSpec.BooleanValue STARTER_GIFT = BUILDER
            .comment("开局赠送 1 个 AE 脑机接口。设为 false 可关闭，重新开启只给尚未领取的玩家补发。",
                    "Give each player one AE Brain-Computer Interface. Re-enabling only grants unclaimed gifts.")
            .translation("ae2ts.configuration.BrainInterfaceBringGive")
            .define("BrainInterfaceBringGive", true);
    static final ModConfigSpec SPEC = BUILDER.build();

    static boolean starterGiftEnabled() {
        return SPEC.isLoaded() && STARTER_GIFT.getAsBoolean();
    }

    // NeoForge first loads SERVER configs when a world starts, just before the first gift.
    // Make the file editable at the title screen without loading a server config on the client.
    static void prepareForFirstWorld() {
        var file = FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
        if (Files.exists(file)) return;
        var template = FMLPaths.GAMEDIR.get().resolve(FMLConfig.defaultConfigPath()).resolve(FILE_NAME);
        try {
            if (Files.exists(template)) {
                Files.copy(template, file);
            } else {
                var defaults = CommentedConfig.inMemory();
                SPEC.correct(defaults);
                Files.writeString(file, new TomlWriter().writeToString(defaults), StandardOpenOption.CREATE_NEW);
            }
        } catch (IOException e) {
            LogUtils.getLogger().warn("Could not prepare {} before world startup", file, e);
        }
    }

    private BrainInterfaceConfig() {}
}
