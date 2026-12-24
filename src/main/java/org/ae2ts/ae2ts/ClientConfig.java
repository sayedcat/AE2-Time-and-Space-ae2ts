package org.ae2ts.ae2ts;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue SHOW_DROPPED_ITEM_INFO = BUILDER
            .comment("是否显示本模组添加的掉落物头顶信息与数量。关闭仅隐藏文字，不影响实际数量、合并或拾取。",
                    "Show dropped-item overhead information and counts added by AE2TS.")
            .define("showDroppedItemInfo", true);
    public static final ModConfigSpec.BooleanValue TIME_BLACK_HOLE = BUILDER
            .comment("时间黑洞：是否显示主世界天空中的时间黑洞。true开启，false关闭。",
                    "Show the orbiting time black hole in the Overworld sky.")
            .define("timeBlackHole", false);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private ClientConfig() {}
}
