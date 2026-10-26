package com.vomiter.scorchedbackpacks;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ServerConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue MIN_CRAFT_TICKS;
    public static final ForgeConfigSpec.BooleanValue EXOSUIT_BATTERY_SUPPLY;
    public static final ForgeConfigSpec.IntValue EXOSUIT_FE_PER_TICK;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("ammoManufacturing");
        MIN_CRAFT_TICKS = builder.comment("Minimum ticks per recipe batch. Slower recipes retain their own processingTime.")
                .defineInRange("minimumCraftTicks", 20, 1, 12000);
        builder.pop().push("exosuit");
        EXOSUIT_BATTERY_SUPPLY = builder.comment("Supply an equipped ExoSuit power core from carried Sophisticated Backpack batteries.")
                .define("batterySupply", true);
        EXOSUIT_FE_PER_TICK = builder.comment("Combined FE/t limit across all carried backpacks; each battery also retains its extraction limit.")
                .defineInRange("maxFePerTick", 1000, 1, Integer.MAX_VALUE);
        builder.pop();
        SPEC = builder.build();
    }

    private ServerConfig() {}
}
