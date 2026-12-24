package org.ae2ts.ae2ts;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ServerConfig {
    private static final ModConfigSpec.Builder BUILDER=new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue TIME_COMPONENT_SUBSTITUTION=BUILDER
            .comment("Allow time storage components to replace supported storage/crafting components in recipes and CPU embedding.",
                    "允许时间存储组件替代适配范围内的存储/合成组件（配方及右键嵌入CPU）。",
                    "Restart the server/world after changing this value. Existing components retain their dismantling refunds.")
            .translation("ae2ts.configuration.allowTimeComponentSubstitution")
            .worldRestart().define("allowTimeComponentSubstitution",true);
    public static final ModConfigSpec SPEC=BUILDER.build();
    public static boolean timeComponentSubstitution(){
        return !SPEC.isLoaded()||TIME_COMPONENT_SUBSTITUTION.get();
    }
    private ServerConfig(){}
}
