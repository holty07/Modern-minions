package com.holty07.modernminions.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class ModConfig {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue MAX_MINIONS = BUILDER
            .comment("Maximum number of minions a player can have active at once")
            .defineInRange("maxMinions", 6, 1, 100);

    public static final ModConfigSpec SPEC = BUILDER.build();
}
