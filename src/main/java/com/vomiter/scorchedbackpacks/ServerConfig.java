package com.vomiter.scorchedbackpacks;


import net.neoforged.neoforge.common.ModConfigSpec;

public final class ServerConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue EXOSUIT_BATTERY_SUPPLY;
    public static final ModConfigSpec.IntValue EXOSUIT_FE_PER_TICK;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("exosuit");
        EXOSUIT_BATTERY_SUPPLY = builder.comment("Supply an equipped ExoSuit power core from carried Sophisticated Backpack batteries.")
                .define("batterySupply", true);
        EXOSUIT_FE_PER_TICK = builder.comment("Combined FE/t limit across all carried backpacks; each battery also retains its extraction limit.")
                .defineInRange("maxFePerTick", 1000, 1, Integer.MAX_VALUE);
        builder.pop();
        SPEC = builder.build();
    }

    private ServerConfig() {}
}
